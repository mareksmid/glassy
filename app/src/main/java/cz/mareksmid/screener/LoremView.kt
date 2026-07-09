package cz.mareksmid.glassy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View

class LoremView(context: Context) : View(context) {

    private var offset: Int = 0

    private val bgPaint = Paint().apply { color = Color.rgb(20, 22, 30) }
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

    fun setOffset(offset: Int) {
        this.offset = offset
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        drawme(canvas, 0, 0, "left")
        drawme(canvas, width / 2, width / 2 + offset, "right")
    }
    fun drawme(canvas: Canvas, xOffset1: Int, xOffset: Int, label: String) {
        canvas.drawRect(xOffset1.toFloat(), 0f, xOffset1.toFloat() + width.toFloat()/2, height.toFloat(), bgPaint)

        val padding = dpToPx(96f)
        val cardPad = dpToPx(12f)
        val lineGap = dpToPx(6f)

        var y = padding + dpToPx(16f)

        val lines = listOf(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad",
            "minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit",
            "in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia",
            "deserunt mollit anim id est laborum."
        )

        val lineHeight = valuePaint.textSize + lineGap
        val cardHeight = cardPad * 2 + (lines.size + 2) * lineHeight

        val cardLeft = xOffset + padding
        val cardTop = y
        val cardRight = xOffset + width/2 - padding
        val cardBottom = y + cardHeight

        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val radius = dpToPx(8f)
        canvas.drawRoundRect(cardRect, radius, radius, cardPaint)
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        var lineY = cardTop + cardPad + valuePaint.textSize
        for (line in lines) {
            canvas.drawText(line, cardLeft + cardPad, lineY, valuePaint)
            lineY += lineHeight
        }
        canvas.drawText("offset: $offset", cardLeft + cardPad, lineY, valuePaint)
        lineY += lineHeight
        canvas.drawText(label, cardLeft + cardPad, lineY, valuePaint)
    }

    private fun dpToPx(dp: Float): Float =
        dp * resources.displayMetrics.density * 3

    private fun spToPx(sp: Float): Float =
        sp * resources.displayMetrics.scaledDensity * 3
}
