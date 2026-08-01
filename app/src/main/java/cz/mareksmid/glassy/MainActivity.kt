package cz.mareksmid.glassy

import android.app.AlertDialog
import android.content.Context
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.pdf.PdfDocument
import androidx.pdf.SandboxedPdfLoader
import androidx.pdf.compose.PdfViewerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class Mode {
    PDF,
    VIDEO,
    CALIBRATION
}

@Composable
fun Background() = Row(Modifier.fillMaxSize().background(Color(0.0f, 0.2f, 0.4f, 1.0f))) { }

@UnstableApi
class MainActivity : ComponentActivity() {

    companion object {
        const val TAG = "Glassy"
    }

    private lateinit var displayManager: DisplayManager
    private val presentations = HashMap<Int, GlassesPresentation>()

    private val VIDEO_SEEK_MULTIPLIER_MS = 100L

    private val ADJUST_KEY = floatPreferencesKey("adjust")
    private var adjust by mutableFloatStateOf(1.0f)
    private var zoom by mutableFloatStateOf(1.0f)

    private var glassesContent by mutableStateOf<@Composable () -> Unit>({ Background() })
    private var pdfDocument by mutableStateOf<PdfDocument?>(null)
    private var videoPlayer by mutableStateOf<ExoPlayer?>(null)
    private var videoPlaying by mutableStateOf(false)
    private var videoSbsMode by mutableStateOf(false)
    private var videoSeekToken by mutableIntStateOf(0)
    private var mode by mutableStateOf<Mode?>(null)

    private val pdfStateLeft = PdfViewerState()
    private val pdfStateRight = PdfViewerState()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = updatePresentations()
        override fun onDisplayRemoved(displayId: Int) = updatePresentations()
        override fun onDisplayChanged(displayId: Int) = updatePresentations()
    }

    private fun changeAdjust(f: (Float) -> Float) {
        adjust = f(adjust)
        lifecycleScope.launch {
            dataStore.edit { prefs -> prefs[ADJUST_KEY] = adjust }
        }
    }

    private fun scrollBy(dy: Float) {
        lifecycleScope.launch {
            pdfStateLeft.zoomScroll { scrollBy(Offset(0f, dy)) }
            pdfStateRight.zoomScroll { scrollBy(Offset(0f, dy)) }
        }
        videoPlayer?.let { p ->
            val target = p.currentPosition + (VIDEO_SEEK_MULTIPLIER_MS * dy).toLong()
            val duration = p.duration
            p.seekTo(
                if (duration == C.TIME_UNSET) target.coerceAtLeast(0L)
                else target.coerceIn(0L, duration)
            )
        }
        videoSeekToken++
    }

    private fun openPdf(uri: Uri) {
        videoPlayer?.pause()
        val loader = SandboxedPdfLoader(this)
        lifecycleScope.launch {
            pdfDocument?.close()
            pdfDocument = try {
                loader.openDocument(uri)
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to open document $uri", ex)

                val alertDialog = AlertDialog.Builder(this@MainActivity).create()
                alertDialog.setTitle("Loading failed")
                alertDialog.setMessage("Failed to load the document $uri: ${ex.message}")
                alertDialog.setButton(
                    AlertDialog.BUTTON_NEUTRAL, "OK",
                    { dialog, which -> dialog.dismiss() }
                )
                alertDialog.show()
                null
            }
            glassesContent = pdfDocument?.let { d ->
                { GlassesComponent(adjust, zoom) { left, _ -> PdfComponent(d, if (left) pdfStateLeft else pdfStateRight) } }
            }
            if (pdfDocument != null) {
                mode = Mode.PDF
            }
        }
    }

    private fun openVideo(uri: Uri) {
        videoPlayer?.release()
        val player = ExoPlayer.Builder(this).build().apply {
            val mediaItem = MediaItem.fromUri(uri)
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
        videoPlayer = player
        glassesContent = {
            VideoComponent(player, adjust, zoom, videoSeekToken, videoSbsMode, onVideoPlaying = { videoPlaying = it })
        }
        mode = Mode.VIDEO
    }

    private fun showCalibration() {
        videoPlayer?.pause()
        lifecycleScope.launch {
            glassesContent = {
                GlassesComponent(adjust, zoom) { left, adj ->
                    CalibrationComponent(
                        adj,
                        if (left) "left" else "right"
                    )
                }
            }
        }
        mode = Mode.CALIBRATION
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        lifecycleScope.launch {
            adjust = dataStore.data.map { prefs -> prefs[ADJUST_KEY] ?: 1.0f }.first()
        }
        setContent { LoadingComponent(
            mode = mode,
            videoPlaying = videoPlaying,
            videoSbsMode = videoSbsMode,
            onVideoSbsMode = { videoSbsMode = it },
            onChangeAdjust = ::changeAdjust,
            onChangeZoom = {f -> zoom = f(zoom) },
            onScrollBy = ::scrollBy,
            onPdfSelected = { uri -> openPdf(uri) },
            onVideoSelected = { uri -> openVideo(uri) },
            onVideoStartStop = { if (videoPlaying) videoPlayer?.pause() else videoPlayer?.play() },
            onCalibration = ::showCalibration
        ) }

        updatePresentations()
    }

    override fun onResume() {
        super.onResume()
        displayManager.registerDisplayListener(displayListener, null)
        updatePresentations()
    }

    override fun onDestroy() {
        super.onDestroy()
        pdfDocument?.close()
        pdfDocument = null
        videoPlayer?.release()
        videoPlayer = null
    }

    override fun onPause() {
        super.onPause()
        displayManager.unregisterDisplayListener(displayListener)
    }

    private fun updatePresentations() {
        val external = displayManager.getDisplays(
            DisplayManager.DISPLAY_CATEGORY_PRESENTATION
        )
        val liveIds = external.map { it.displayId }.toSet()

        // Remove presentations whose display went away
        presentations.keys.filter { it !in liveIds }.forEach { id ->
            presentations.remove(id)?.dismiss()
        }

        external.filter { !presentations.containsKey(it.displayId) }.forEach { display ->
            val p = GlassesPresentation(this, display, { glassesContent })
            try {
                p.show()
                presentations[display.displayId] = p
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to show presentation on display ${display.displayId}", ex)
                p.dismiss()
            }
        }
    }

}
