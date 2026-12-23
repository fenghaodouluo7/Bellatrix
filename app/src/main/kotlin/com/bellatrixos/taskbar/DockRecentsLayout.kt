package com.bellatrixos.taskbar

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import kotlin.math.abs

/**
 * The Dock's recent-apps row: a LinearLayout that magnifies its children under the
 * pointer / finger like the pinned icons (MagnifyRecyclerView) and shows the hovered
 * app's name in a bubble above. The gesture is handled in dispatchHoverEvent /
 * dispatchTouchEvent so a clickable child consuming the event cannot hide it.
 *
 * The exit events always collapse everything: when the pointer leaves the row the
 * parent sends ACTION_HOVER_EXIT here, and a finger lift sends ACTION_UP.
 */
class DockRecentsLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private var tip: PopupWindow? = null
    private var tipText: TextView? = null
    private var focus: View? = null

    init {
        clipChildren = false
        clipToPadding = false
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        runCatching {
            when (event.action) {
                MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> magnify(event.x)
                MotionEvent.ACTION_HOVER_EXIT -> settle()
            }
        }
        return super.dispatchHoverEvent(event)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        runCatching {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> magnify(ev.x)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> settle()
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun magnify(x: Float) {
        val radius = 110f * resources.displayMetrics.density
        var peak: View? = null
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val center = (child.left + child.right) / 2f
            val distance = abs(x - center)
            val scale = if (distance < radius) 1f + 0.55f * (1f - distance / radius) else 1f
            child.pivotX = child.width / 2f
            child.pivotY = child.height.toFloat()
            child.animate().scaleX(scale).scaleY(scale).setDuration(120L).start()
            if (distance < child.width / 2f) peak = child
        }
        if (peak != null) showTip(peak) else hideTip()
    }

    private fun settle() {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.scaleX != 1f || child.scaleY != 1f) {
                child.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
            }
        }
        hideTip()
    }

    private fun showTip(icon: View) {
        val text = icon.contentDescription?.toString()?.takeIf { it.isNotBlank() } ?: return
        val dm = resources.displayMetrics
        val pad = (10 * dm.density).toInt()
        val label =
            tipText ?: TextView(context).apply {
                setTextColor(0xFF1D1D1F.toInt())
                textSize = 12f
                typeface = Typeface.DEFAULT
                gravity = Gravity.CENTER
                setPadding(pad, pad / 2, pad, pad / 2)
                background =
                    GradientDrawable().apply {
                        setColor(0xF2FFFFFF.toInt())
                        cornerRadius = 8f * dm.density
                    }
                tipText = this
            }
        label.text = text
        val popup =
            tip ?: PopupWindow(label, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
                .apply {
                    isTouchable = false
                    isOutsideTouchable = false
                    setBackgroundDrawable(null)
                }
                .also { tip = it }
        focus = icon
        val loc = IntArray(2)
        icon.getLocationOnScreen(loc)
        label.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val pw = label.measuredWidth.coerceAtLeast(1)
        val ph = label.measuredHeight.coerceAtLeast(1)
        val x = loc[0] + (icon.width - pw) / 2
        val y = loc[1] - ph - (14 * dm.density).toInt()
        runCatching {
            if (popup.isShowing) popup.update(x, y, pw, ph) else popup.showAtLocation(icon, Gravity.NO_GRAVITY, x, y)
        }
    }

    private fun hideTip() {
        focus = null
        tip?.let { runCatching { if (it.isShowing) it.dismiss() } }
    }
}
