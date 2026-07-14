package cz.mareksmid.glassy

import android.app.AlertDialog
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import androidx.pdf.PdfDocument
import androidx.pdf.SandboxedPdfLoader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    val TAG = "Glassy"

    private lateinit var displayManager: DisplayManager
    private val presentations = HashMap<Int, GlassesPresentation>()
    private var adjust by mutableFloatStateOf(1.0f)
    private var eyeContent: (@Composable (Boolean, Float) -> Unit)? = null
    private var pdfDocument by mutableStateOf<PdfDocument?>(null)
    private val pdfStateLeft = PdfViewerState()
    private val pdfStateRight = PdfViewerState()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = updatePresentations()
        override fun onDisplayRemoved(displayId: Int) = updatePresentations()
        override fun onDisplayChanged(displayId: Int) = updatePresentations()
    }

    fun changeAdjustBy(by: Float) {
        adjust *= by
    }

    fun scrollPdfBy(dy: Float) {
        lifecycleScope.launch {
            pdfStateLeft.zoomScroll { scrollBy(Offset(0f, dy)) }
            pdfStateRight.zoomScroll { scrollBy(Offset(0f, dy)) }
        }
    }

    private fun openPdf(uri: Uri) {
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
            eyeContent = pdfDocument?.let { d -> { left, _ -> PdfComponent(d, if (left) pdfStateLeft else pdfStateRight) } }
            updatePresentations()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        setContent { LoadingComponent(
            main = this,
            onFileSelected = { uri -> openPdf(uri); },
            onCalibration =  { eyeContent = { left, adj -> CalibrationComponent(adj, if (left) "left" else "right") }; updatePresentations() }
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
            val p = GlassesPresentation(this, display, content, { adjust })
            p.show()
            presentations[display.displayId] = p
        }
    }

}
