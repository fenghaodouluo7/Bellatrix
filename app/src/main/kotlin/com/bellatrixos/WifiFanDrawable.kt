package com.bellatrixos

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** The Wi-Fi fan glyph (three arcs over a dot), drawn white so the control centre icon is a real Wi-Fi mark. */
class WifiFanDrawable(private val color: Int = 0xFFFFFFFF.toInt()) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = h * 0.11f
        paint.strokeCap = Paint.Cap.ROUND
        val cx = b.left + w / 2f
        val cy = b.top + h * 1.02f
        for (i in 0..2) {
            val r = h * (0.86f - i * 0.26f)
            canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 225f, 90f, false, paint)
        }
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, b.top + h * 0.86f, h * 0.10f, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
