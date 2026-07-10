package cz.mareksmid.glassy

import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.pdf.PdfDocument
import androidx.pdf.SandboxedPdfLoader
import android.util.Log
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    val TAG = "Glassy"

    private lateinit var displayManager: DisplayManager
    private val presentations = HashMap<Int, GlassesPresentation>()
    private var offset by mutableIntStateOf(0)
    private var eyeContent: (@Composable (Boolean, Int) -> Unit)? = null
    private var pdfDocument by mutableStateOf<PdfDocument?>(null)

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = updatePresentations()
        override fun onDisplayRemoved(displayId: Int) = updatePresentations()
        override fun onDisplayChanged(displayId: Int) = updatePresentations()
    }

    fun changeOffsetBy(by: Int) {
        offset += by
    }

    private fun openPdf(uri: Uri) {
        val loader = SandboxedPdfLoader(this)
        lifecycleScope.launch {
            pdfDocument?.close()
            pdfDocument = try {
                loader.openDocument(uri)
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to open document $uri", ex)
                null
            }
            eyeContent = pdfDocument?.let { d -> { _, _ -> PdfComponent(d) } };
            updatePresentations()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        setContent { LoadingComponent(
            main = this,
            onFileSelected = { uri -> openPdf(uri); },
            onCalibration =  { eyeContent = { left, off -> CalibrationComponent(off, if (left) "left" else "right") }; updatePresentations() }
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
        val content = eyeContent
        if (content == null) {
            external.forEach { presentations.remove(it.displayId)?.dismiss() }
            return
        }

        for (display in external) {
            presentations.remove(display.displayId)?.dismiss()   // drop stale content
            val p = GlassesPresentation(this, display, content, { offset })
            p.show()
            presentations[display.displayId] = p
        }
    }

}
