package cz.mareksmid.glassy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View

class DisplayInfoView(val main: MainActivity) : View(main) {
    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (event != null) {
            if (event.getX() < width / 2) {
                main.changeOffsetBy(-5)
            } else {
                main.changeOffsetBy(+5)
            }
        }
        return super.onTouchEvent(event)
    }

//    override fun performClick(): Boolean {
//        return super.performClick()
//    }

    data class DisplayEntry(
        val id: Int,
        val name: String,
        val widthPx: Int,
        val heightPx: Int,
        val densityDpi: Int,
        val refreshRateHz: Float,
        val state: String,
    )

    private var entries: List<DisplayEntry> = emptyList()

    private val bgPaint = Paint().apply { color = Color.rgb(20, 22, 30) }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = spToPx(22f)
        isFakeBoldText = true
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(180, 200, 230)
        textSize = spToPx(16f)
        isFakeBoldText = true
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = spToPx(14f)
    }
    private val cardPaint = Paint().apply { color = Color.rgb(35, 40, 55) }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 130, 200)
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(1.5f)
    }

    fun setDisplays(list: List<DisplayEntry>) {
        entries = list
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val padding = dpToPx(16f)
        val cardPad = dpToPx(12f)
        val lineGap = dpToPx(6f)
        val cardGap = dpToPx(12f)

        val title = "Detected displays: ${entries.size}"
        val titleY = padding + titlePaint.textSize
        canvas.drawText(title, padding, titleY, titlePaint)

        var y = titleY + dpToPx(16f)

        for (entry in entries) {
            val lines = listOf(
                "ID" to entry.id.toString(),
                "Name" to entry.name,
                "Resolution" to "${entry.widthPx} × ${entry.heightPx} px",
                "Density" to "${entry.densityDpi} dpi",
                "Refresh rate" to "%.2f Hz".format(entry.refreshRateHz),
                "State" to entry.state,
            )

            val labelColWidth = measureMaxLabelWidth(lines) + dpToPx(12f)
            val lineHeight = valuePaint.textSize + lineGap
            val cardHeight = cardPad * 2 + lines.size * lineHeight

            val cardLeft = padding
            val cardTop = y
            val cardRight = width - padding
            val cardBottom = y + cardHeight

            val cardRect = android.graphics.RectF(cardLeft, cardTop, cardRight, cardBottom)
            val radius = dpToPx(8f)
            canvas.drawRoundRect(cardRect, radius, radius, cardPaint)
            canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

            var lineY = cardTop + cardPad + valuePaint.textSize
            for ((label, value) in lines) {
                canvas.drawText("$label:", cardLeft + cardPad, lineY, labelPaint)
                canvas.drawText(value, cardLeft + cardPad + labelColWidth, lineY, valuePaint)
                lineY += lineHeight
            }

            y = cardBottom + cardGap
        }
    }

    private fun measureMaxLabelWidth(lines: List<Pair<String, String>>): Float {
        val bounds = Rect()
        var max = 0f
        for ((label, _) in lines) {
            val text = "$label:"
            labelPaint.getTextBounds(text, 0, text.length, bounds)
            if (bounds.width() > max) max = bounds.width().toFloat()
        }
        return max
    }

    private fun dpToPx(dp: Float): Float =
        dp * resources.displayMetrics.density

    private fun spToPx(sp: Float): Float =
        sp * resources.displayMetrics.scaledDensity
}
