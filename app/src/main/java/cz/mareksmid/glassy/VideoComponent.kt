package cz.mareksmid.glassy

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10


@Composable
fun VideoComponent(
    player: ExoPlayer,
    adjust: Float,
    zoom: Float,
    seekToken: Int,
    sbsMode: Boolean,
    onVideoPlaying: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val POSITION_VIEW_TIME_MS = 1000L

    val renderer = remember(player) { StereoVideoRenderer(player, onVideoPlaying) }
    var positionMs by remember(player) { mutableLongStateOf(-1L) }

    LaunchedEffect(player, seekToken) {
        if (seekToken > 0) {
            positionMs = player.currentPosition
            delay(POSITION_VIEW_TIME_MS)
            positionMs = -1L
        }
    }

    Box(modifier.fillMaxSize()) {
        key(player) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    GLSurfaceView(context).apply {
                        setEGLContextClientVersion(2)
                        setRenderer(renderer)
                        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                        renderer.attachView(this)
                    }
                },
                update = { view ->
                    renderer.setAdjust(adjust)
                    renderer.setZoom(zoom)
                    renderer.setSbsMode(sbsMode)
                    view.requestRender()
                },
                onRelease = { renderer.release() },
            )
        }

        if (positionMs >= 0) {
            Row(Modifier.fillMaxSize()) {
                val label = formatTime(positionMs)
                EyePositionText(label, adjust, left = true)
                EyePositionText(label, adjust, left = false)
            }
        }
    }
}

@Composable
private fun RowScope.EyePositionText(text: String, adjust: Float, left: Boolean) {
    BoxWithConstraints(
        modifier = Modifier.weight(1f).fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 32.sp,
            modifier = Modifier
                .offset(x = maxWidth / 2 * (1f - adjust) * (if (left) 1f else -1f))
                .padding(bottom = 24.dp),
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private class StereoVideoRenderer(private val player: ExoPlayer, onVideoPlaying: (Boolean) -> Unit) :
    GLSurfaceView.Renderer, SurfaceTexture.OnFrameAvailableListener {

    private val mainHandler = Handler(Looper.getMainLooper())

    private var glView: GLSurfaceView? = null
    private var textureId = 0
    private var surfaceTexture: SurfaceTexture? = null
    private var surface: Surface? = null

    private var program = 0
    private var aPositionLoc = 0
    private var aTexCoordLoc = 0
    private var uMvpLoc = 0
    private var uStMatrixLoc = 0
    private var uTextureLoc = 0
    private var uUvScaleLoc = 0
    private var uUvOffsetLoc = 0

    private val stMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    @Volatile private var adjust = 1.0f
    @Volatile private var zoom = 1.0f
    @Volatile private var sbsMode = false
    @Volatile private var videoAspect = 16f / 9f
    private var viewWidth = 1
    private var viewHeight = 1

    private val frameLock = Any()
    private var frameAvailable = false
    private var released = false

    // x, y, u, v per vertex (triangle strip)
    private val vertexData: FloatBuffer = floatBufferOf(
        -1f, -1f, 0f, 0f,
        1f, -1f, 1f, 0f,
        -1f, 1f, 0f, 1f,
        1f, 1f, 1f, 1f,
    )

    private val videoSizeListener = object : Player.Listener {
        override fun onVideoSizeChanged(videoSize: VideoSize) = applyVideoSize(videoSize)
        override fun onIsPlayingChanged(isPlaying: Boolean) = onVideoPlaying(isPlaying)
    }

    fun attachView(view: GLSurfaceView) {
        glView = view
        mainHandler.post {
            if (released) return@post
            player.addListener(videoSizeListener)
            applyVideoSize(player.videoSize)
        }
    }

    fun setAdjust(value: Float) {
        adjust = value
    }

    fun setZoom(value: Float) {
        zoom = value
    }

    fun setSbsMode(value: Boolean) {
        sbsMode = value
    }

    private fun applyVideoSize(videoSize: VideoSize) {
        if (videoSize.width > 0 && videoSize.height > 0) {
            val par = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
            videoAspect = videoSize.width * par / videoSize.height
            glView?.requestRender()
        }
    }

    fun release() {
        released = true
        mainHandler.post {
            try {
                player.removeListener(videoSizeListener)
                player.setVideoSurface(null)
            } catch (_: Exception) {
                // player may already be released when switching content
            }
        }
        val st = surfaceTexture
        val s = surface
        surfaceTexture = null
        surface = null
        glView?.queueEvent {
            s?.release()
            st?.release()
            if (textureId != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
                textureId = 0
            }
        }
        glView = null
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(program, "aTexCoord")
        uMvpLoc = GLES20.glGetUniformLocation(program, "uMvp")
        uStMatrixLoc = GLES20.glGetUniformLocation(program, "uStMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(program, "sTexture")
        uUvScaleLoc = GLES20.glGetUniformLocation(program, "uUvScale")
        uUvOffsetLoc = GLES20.glGetUniformLocation(program, "uUvOffset")

        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        textureId = tex[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        val st = SurfaceTexture(textureId)
        st.setOnFrameAvailableListener(this)
        surfaceTexture = st
        val s = Surface(st)
        surface = s

        // BgColor (0xFF14161E) matching GlassesComponent
        GLES20.glClearColor(0.078f, 0.086f, 0.117f, 1f)

        mainHandler.post {
            if (released || surface !== s) return@post
            try {
                player.setVideoSurface(s)
            } catch (_: Exception) {
            }
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width
        viewHeight = height
    }

    override fun onFrameAvailable(st: SurfaceTexture?) {
        synchronized(frameLock) { frameAvailable = true }
        glView?.requestRender()
    }

    override fun onDrawFrame(gl: GL10?) {
        val st = surfaceTexture ?: return
        synchronized(frameLock) {
            if (frameAvailable) {
                st.updateTexImage()
                st.getTransformMatrix(stMatrix)
                frameAvailable = false
            }
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUniform1i(uTextureLoc, 0)

        vertexData.position(0)
        GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, STRIDE, vertexData)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        vertexData.position(2)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, STRIDE, vertexData)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)

        GLES20.glUniformMatrix4fv(uStMatrixLoc, 1, false, stMatrix, 0)

        val sbs = sbsMode
        val halfW = viewWidth / 2
        // In SBS each eye shows half the frame width, so its aspect is half the frame's.
        val eyeAspect = if (sbs) videoAspect else videoAspect
        // Fit video width to a half; keep aspect. NDC half-height of the quad within the viewport.
        val yHalf = if (eyeAspect > 0f) (halfW.toFloat() / eyeAspect) / viewHeight else 0.5f
        // A frame taller than the viewport would overflow, so shrink it back to fit inside.
        val fit = if (yHalf > 1f) 1f / yHalf else 1f
        val s = (if (adjust > 1f) 1f / adjust else adjust) * zoom * fit

        drawEye(vpX = 0, vpW = halfW, left = true, s = s, yHalf = yHalf, sbs = sbs)
        drawEye(vpX = halfW, vpW = viewWidth - halfW, left = false, s = s, yHalf = yHalf, sbs = sbs)
    }

    private fun drawEye(vpX: Int, vpW: Int, left: Boolean, s: Float, yHalf: Float, sbs: Boolean) {
        GLES20.glViewport(vpX, 0, vpW, viewHeight)

        // In SBS the eye samples its own half of the frame; otherwise the whole frame.
        // Applied before uStMatrix, which maps these normalized coords onto the texture.
        GLES20.glUniform2f(uUvScaleLoc, if (sbs) 0.5f else 1f, 1f)
        GLES20.glUniform2f(uUvOffsetLoc, if (sbs && !left) 0.5f else 0f, 0f)

        // Same horizontal convergence shift GlassesComponent applies, expressed in the half's NDC.
        val tx = (if (left) 1f else -1f) * (1f - adjust)
        Matrix.setIdentityM(mvpMatrix, 0)
        Matrix.translateM(mvpMatrix, 0, tx, 0f, 0f)
        Matrix.scaleM(mvpMatrix, 0, s, yHalf * s, 1f)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    companion object {
        private const val STRIDE = 4 * 4 // 4 floats per vertex

        private const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uMvp;
            uniform mat4 uStMatrix;
            uniform vec2 uUvScale;
            uniform vec2 uUvOffset;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = uMvp * vec4(aPosition, 0.0, 1.0);
                vec2 uv = aTexCoord * uUvScale + uUvOffset;
                vTexCoord = (uStMatrix * vec4(uv, 0.0, 1.0)).xy;
            }
        """

        private const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTexCoord;
            uniform samplerExternalOES sTexture;
            void main() {
                gl_FragColor = texture2D(sTexture, vTexCoord);
            }
        """

        private fun floatBufferOf(vararg values: Float): FloatBuffer =
            ByteBuffer.allocateDirect(values.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(values)
                    position(0)
                }

        @UnstableApi
        private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
            val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
            val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
            val program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vertexShader)
            GLES20.glAttachShader(program, fragmentShader)
            GLES20.glLinkProgram(program)

            val status = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(program)
                GLES20.glDeleteProgram(program)
                Log.e(MainActivity.TAG, "Failed to link program: $log")
                throw IllegalStateException("Failed to link program: $log")
            }

            GLES20.glDeleteShader(vertexShader)
            GLES20.glDeleteShader(fragmentShader)
            return program
        }

        @UnstableApi
        private fun compileShader(type: Int, src: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)

            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(shader)
                GLES20.glDeleteShader(shader)
                Log.e(MainActivity.TAG, "Failed to compile shader: $log")
                throw IllegalStateException("Failed to compile shader: $log")
            }
            return shader
        }
    }
}
