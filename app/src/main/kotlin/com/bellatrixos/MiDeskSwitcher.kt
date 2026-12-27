package com.bellatrixos

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.bellatrixos.windows.Windows
import java.lang.ref.WeakReference

/**
 * MiDesk window switcher: hold Ctrl (or Meta) and tap Tab to walk the open windows,
 * release to switch to the highlighted one — the macOS Cmd+Tab switcher.
 */
object MiDeskSwitcher {
    private var overlay: View? = null
    private var windows: List<UIFragment> = emptyList()
    private var index = 0
    private var activityRef: WeakReference<MainActivity>? = null

    fun handleKey(activity: MainActivity, event: KeyEvent): Boolean {
        if (overlay != null) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> when (event.keyCode) {
                    KeyEvent.KEYCODE_TAB -> {
                        cycle(if (event.isShiftPressed) -1 else 1)
                        return true
                    }
                    KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        commit()
                        return true
                    }
                    KeyEvent.KEYCODE_ESCAPE -> {
                        close()
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    if (event.keyCode == KeyEvent.KEYCODE_CTRL_LEFT || event.keyCode == KeyEvent.KEYCODE_CTRL_RIGHT ||
                        event.keyCode == KeyEvent.KEYCODE_META_LEFT || event.keyCode == KeyEvent.KEYCODE_META_RIGHT) {
                        commit()
                        return true
                    }
                }
            }
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_TAB &&
            (event.isCtrlPressed || event.isMetaPressed)) {
            open(activity, if (event.isShiftPressed) -1 else 1)
            return true
        }
        return false
    }

    private fun open(activity: MainActivity, step: Int) {
        val manager = Windows.f4881d ?: return
        val list = manager.fragments.filterIsInstance<UIFragment>()
            .filter { it.isAdded && !it.isRemoving && it.contentView != null }
        if (list.size < 2) return
        windows = list
        activityRef = WeakReference(activity)
        val current = list.indexOfFirst { it === Windows.f4882e }.coerceAtLeast(0)
        index = ((current + step) % list.size + list.size) % list.size
        render(activity)
    }

    private fun cycle(step: Int) {
        if (windows.isEmpty()) return
        index = ((index + step) % windows.size + windows.size) % windows.size
        activityRef?.get()?.let { render(it) }
    }

    private fun render(activity: MainActivity) {
        val root = activity.findViewById<ViewGroup>(R.id.window_main) ?: return
        overlay?.let { (it.parent as? ViewGroup)?.removeView(it) }
        val density = activity.resources.displayMetrics.density
        val px = { dp: Int -> (dp * density).toInt() }

        val sheet = FrameLayout(activity).apply {
            setBackgroundColor(0x33000000)
            isClickable = true
            setOnClickListener { close() }
        }
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), px(12), px(14), px(12))
            background = rounded(0xE61E1E22.toInt(), px(18)).apply { setStroke(px(1), 0x33FFFFFF) }
        }
        for ((i, fragment) in windows.withIndex()) {
            val selected = i == index
            val label = TextView(activity).apply {
                text = titleOf(fragment)
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(px(22), px(16), px(22), px(16))
                background =
                    if (selected) rounded(0x40FFFFFF, px(12)).apply { setStroke(px(2), 0xFF0A84FF.toInt()) }
                    else null
            }
            panel.addView(label, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = if (i == 0) 0 else px(8)
            })
        }
        val hint = TextView(activity).apply {
            text = activity.getString(R.string.midesk_switcher_hint)
            setTextColor(0xCCFFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            setPadding(0, px(10), 0, 0)
        }
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(panel, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(hint, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        sheet.addView(column, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val lp: ViewGroup.LayoutParams =
            if (root is ConstraintLayout) {
                ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                    startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                    endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                    bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                }
            } else {
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        sheet.translationZ = 31000f
        root.addView(sheet, lp)
        overlay = sheet
    }

    private fun close() {
        overlay?.let { (it.parent as? ViewGroup)?.removeView(it) }
        overlay = null
        windows = emptyList()
        index = 0
    }

    private fun commit() {
        val target = windows.getOrNull(index)
        close()
        if (target != null) focus(target)
    }

    private fun focus(fragment: UIFragment) {
        val manager = Windows.f4881d
        if (manager != null && fragment.isHidden) {
            Windows.genieNoAnim = true
            try {
                Windows.e(manager, fragment)
            } finally {
                Windows.genieNoAnim = false
            }
        }
        fragment.contentView?.bringToFront()
        val prev = Windows.f4882e
        if (prev != null && prev !== fragment) prev.setWindowFocused(false)
        fragment.setWindowFocused(true)
        Windows.f4882e = fragment
    }

    private fun titleOf(fragment: UIFragment): String {
        val title = fragment.contentView?.findViewById<TextView>(R.id.title)?.text?.toString()
        if (!title.isNullOrBlank()) return title
        val tag = fragment.tag ?: return "Window"
        return tag.substringBefore("::::")
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
}
