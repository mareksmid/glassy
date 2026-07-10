package cz.mareksmid.glassy

import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var view: DisplayInfoView
    private lateinit var displayManager: DisplayManager
    private val presentations = HashMap<Int, GlassesPresentation>()
    private var offset = 0

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refresh()
        override fun onDisplayRemoved(displayId: Int) = refresh()
        override fun onDisplayChanged(displayId: Int) = refresh()
    }

    fun changeOffsetBy(by: Int) {
        offset += by
        presentations.values.forEach { p -> p.setOffset(offset) }

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        view = DisplayInfoView(this)
        setContentView(view)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        displayManager.registerDisplayListener(displayListener, null)
        refresh()
    }

    override fun onPause() {
        super.onPause()
        displayManager.unregisterDisplayListener(displayListener)
    }

    private fun refresh() {
        val displays = displayManager.displays.map { d -> describe(d) }
        updatePresentations()
        view.setDisplays(displays)
    }

    private fun describe(d: Display): DisplayInfoView.DisplayEntry {
        val metrics = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        d.getRealMetrics(metrics)
        val stateName = when (d.state) {
            Display.STATE_ON -> "ON"
            Display.STATE_OFF -> "OFF"
            Display.STATE_DOZE -> "DOZE"
            Display.STATE_DOZE_SUSPEND -> "DOZE_SUSPEND"
            Display.STATE_VR -> "VR"
            Display.STATE_ON_SUSPEND -> "ON_SUSPEND"
            else -> "UNKNOWN"
        }
        return DisplayInfoView.DisplayEntry(
            id = d.displayId,
            name = d.name,
            widthPx = metrics.widthPixels,
            heightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            refreshRateHz = d.refreshRate,
            state = stateName,
        )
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

        for (display in external) {
            if (presentations.containsKey(display.displayId)) continue
            val p = GlassesPresentation(this, display)
            p.show()
            presentations[display.displayId] = p
        }
    }

}
