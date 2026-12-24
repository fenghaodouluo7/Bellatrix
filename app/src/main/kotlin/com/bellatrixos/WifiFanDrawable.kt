package com.bellatrixos

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** The Wi-Fi fan glyph (three arcs over a dot), fitted inside the view's shorter side. */
class WifiFanDrawable(private val color: Int = 0xFFFFFFFF.toInt()) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = h * 0.105f
        paint.strokeCap = Paint.Cap.ROUND
        val cx = b.left + w / 2f
        val cy = b.top + h * 0.98f
        // Two arcs and a dot; keep the widest arc inside the bounds (radius ≤ min(w/2, h·0.86)).
        val rMax = minOf(w * 0.5f, h * 0.86f) * 0.94f
        for (i in 0..1) {
            val r = rMax * (1f - i * 0.40f)
            canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 225f, 90f, false, paint)
        }
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy - h * 0.10f, h * 0.10f, paint)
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
