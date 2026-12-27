package com.bellatrixos.taskbar

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.PopupWindow
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bellatrixos.R

/**
 * The MiDesk Dock list. Icons swell under a pressed finger or a mouse cursor and
 * settle back on release — the macOS Dock behaviour, with the app's name in a
 * small bubble above the peak icon.
 *
 * This lives in `dispatchTouchEvent`/`dispatchHoverEvent` on purpose: an
 * `OnTouchListener` never sees moves that the clickable items consume, which is
 * why a plain touch listener produced no magnification at all.
 */
class MagnifyRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : RecyclerView(context, attrs) {

    private val labels = HashMap<String, String>()
    private var tip: PopupWindow? = null
    private var tipText: TextView? = null
    private var cleared: View? = null
    private var clearedBackground: Drawable? = null

    init {
        // Icons swell above the Dock's floor; nothing may clip them at the pill's edge.
        clipChildren = false
        clipToPadding = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Walk the whole ancestor chain: an enlarged icon must be able to draw above
        // the Dock pill, so no parent may clip its children.
        var node: ViewParent? = parent
        while (node != null) {
            if (node is ViewGroup) {
                node.clipChildren = false
                node.clipToPadding = false
            }
            node = node.parent
        }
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

    /** Mice and trackpads hover without pressing; that is the classic Dock gesture. */
    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        runCatching {
            when (event.action) {
                MotionEvent.ACTION_HOVER_MOVE -> magnify(event.x)
                MotionEvent.ACTION_HOVER_EXIT -> settle()
            }
        }
        return super.dispatchHoverEvent(event)
    }

    /**
     * The macOS Dock's swell curve (macos-web DockItem.svelte / real Dock): points at
     * distance 0, ½·limit, 0.8·limit and limit map to ×2.0, ×1.414, ×1.1 and ×1.0,
     * linearly between them; limit = six icon widths.
     */
    private fun magnifyScale(distance: Float, limit: Float): Float {
        val t = distance / limit
        return when {
            t >= 1f -> 1f
            t >= 0.8f -> 1.1f - 0.1f * (t - 0.8f) / 0.2f
            t >= 0.5f -> 1.414f - 0.314f * (t - 0.5f) / 0.3f
            else -> 2.0f - 0.586f * t / 0.5f
        }
    }

    private fun magnify(x: Float) {
        val iconSize = resources.getDimension(R.dimen.taskbar_app_size)
        val limit = iconSize * 6f
        var peak: View? = null
        var peakX = 0f
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val center = (child.left + child.right) / 2f
            val distance = kotlin.math.abs(x - center)
            val scale = magnifyScale(distance, limit)
            child.pivotX = child.width / 2f
            child.pivotY = child.height.toFloat() // grow upward from the Dock's floor
            child.scaleX = scale // track the pointer directly while it moves
            child.scaleY = scale
            if (x >= child.left && x < child.right) {
                peak = child
                peakX = center
            }
        }
        // The Start button is a sibling of this list in the Dock row: it magnifies too.
        val parent = parent as? ViewGroup
        if (parent != null) {
            for (i in 0 until parent.childCount) {
                val sibling = parent.getChildAt(i)
                if (sibling === this) continue
                val siblingLeft = sibling.left - left
                val siblingRight = sibling.right - left
                val center = siblingLeft + sibling.width / 2f
                val distance = kotlin.math.abs(x - center)
                val scale = magnifyScale(distance, limit)
                sibling.pivotX = sibling.width / 2f
                sibling.pivotY = sibling.height.toFloat()
                sibling.scaleX = scale
                sibling.scaleY = scale
                if (x >= siblingLeft && x < siblingRight) {
                    peak = sibling
                    peakX = center
                }
            }
        }
        if (peak != null) showTip(peak, peakX) else hideTip()
        clearHighlight(peak)
    }

    /**
     * The Dock icons carry a pressed/hovered selector square from the stock taskbar. While one
     * is magnified that square looks like a grey tile behind the icon; drop it for the peak so
     * only the icon itself swells (the recents row already behaves that way).
     */
    private fun clearHighlight(peak: View?) {
        val target =
            when {
                peak == null -> null
                peak.parent === this -> peak
                else -> (peak as? ViewGroup)?.getChildAt(0)
            }
        if (target === cleared) return
        cleared?.let { it.background = clearedBackground }
        cleared = null
        clearedBackground = null
        val bg = target?.background ?: return
        cleared = target
        clearedBackground = bg
        target.background = null
    }

    private fun settle() {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.scaleX != 1f) {
                child.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
            }
        }
        (parent as? ViewGroup)?.let { parent ->
            for (i in 0 until parent.childCount) {
                val sibling = parent.getChildAt(i)
                if (sibling !== this && sibling.scaleX != 1f) {
                    sibling.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
                }
            }
        }
        clearHighlight(null)
        hideTip()
    }

    private fun labelOf(tag: String): String {
        labels[tag]?.let { return it }
        val pretty =
            com.bellatrixos.MiDeskNames.label(context, tag)
                ?: runCatching {
                val info = context.packageManager.getApplicationInfo(tag, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrNull()
                ?: when {
                    tag.startsWith("UI") -> tag.removePrefix("UI")
                    tag.startsWith("linux:") -> tag.removePrefix("linux:")
                    else -> tag
                }
        labels[tag] = pretty
        return pretty
    }

    private fun showTip(child: View, anchorX: Float) {
        // The peak may be an app icon (one of our adapter's rows) or the Start button,
        // which is a sibling LayoutParams — only adapter rows have a child adapter position.
        val text =
            if (child.parent === this) {
                val position = getChildAdapterPosition(child)
                if (position == NO_POSITION) return
                val item = (adapter as? TaskBarAdapter)?.D?.getOrNull(position)
                item?.let { labelOf(it.packageName) }
                    ?: (child.contentDescription?.toString()?.takeIf { it.isNotBlank() } ?: return)
            } else {
                val inner = (child as? ViewGroup)?.getChildAt(0)
                (inner?.tooltipText ?: child.tooltipText ?: child.contentDescription)?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.app_start)
            }
        val popup =
            tip ?: run {
                val label = TextView(context).apply {
                    setTextColor(0xFF1D1D1F.toInt())
                    textSize = 12f
                    typeface = Typeface.DEFAULT
                    gravity = Gravity.CENTER
                    val pad = (10 * resources.displayMetrics.density).toInt()
                    setPadding(pad, pad / 2, pad, pad / 2)
                    background =
                        GradientDrawable().apply {
                            setColor(0xF2FFFFFF.toInt())
                            cornerRadius = 8f * resources.displayMetrics.density
                        }
                }
                tipText = label
                PopupWindow(label, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
                    .apply {
                        isTouchable = false
                        isOutsideTouchable = false
                        setBackgroundDrawable(null)
                    }
                    .also { tip = it }
            }
        tipText?.text = text
        if (popup.isShowing) return
        val y = -(height + 60)
        popup.showAsDropDown(this, anchorX.toInt(), y)
        popup.update(this, anchorX.toInt() - popup.width / 2, y, -1, -1)
    }

    private fun hideTip() {
        tip?.let { runCatching { if (it.isShowing) it.dismiss() } }
    }
}
