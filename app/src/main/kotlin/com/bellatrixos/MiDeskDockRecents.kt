package com.bellatrixos

import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.bellatrixos.windows.icons.IconEngine
import com.bellatrixos.windows.installed_apps.AppsDatabase
import java.lang.ref.WeakReference
import kotlin.math.abs

/**
 * The Dock's recent-apps section: a vertical divider and, to its right, the last
 * apps MiDesk opened. Lives in `taskbar.xml` beside the Dock's icon list so it
 * scrolls and magnifies with the same bar.
 */
object MiDeskDockRecents {
    private const val SHOW = 4

    private var activityRef: WeakReference<MainActivity>? = null

    fun attach(activity: MainActivity) {
        activityRef = WeakReference(activity)
        MiDeskRecents.listener = { refresh() }
        refresh()
    }

    /** Rebuilds the icons; safe to call from any launcher refresh (and after an activity recreation). */
    fun refresh() {
        val activity = activityRef?.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        val divider = activity.findViewById<View>(R.id.midesk_dock_divider) ?: return
        val container = activity.findViewById<LinearLayout>(R.id.midesk_dock_recent) ?: return
        val keys = MiDeskRecents.keys(activity).take(SHOW)
        container.removeAllViews()
        if (keys.isEmpty()) {
            divider.visibility = View.GONE
            container.visibility = View.GONE
            fitList(activity, 0)
            return
        }
        divider.visibility = View.VISIBLE
        container.visibility = View.VISIBLE
        // Let a magnified recent icon grow above the row and past the pill, like the pinned icons.
        container.clipChildren = false
        container.clipToPadding = false
        val density = activity.resources.displayMetrics.density
        val size = (34 * density).toInt()
        val pad = (4 * density).toInt()
        val iconPad = (3 * density).toInt()
        // The row's wrap_content measurement came back as zero width on HyperOS; pin the exact
        // width the icons need so the pill always reserves room for them.
        (container.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            val wanted = keys.size * (size + 2 * iconPad)
            if (lp.width != wanted) {
                lp.width = wanted
                container.layoutParams = lp
            }
        }
        for (key in keys) {
            val icon =
                ImageView(activity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setPadding(pad, pad, pad, pad)
                    contentDescription = labelOf(activity, key)
                    setOnClickListener {
                        activity.M(key, null, "")
                    }
                    setOnLongClickListener {
                        MiDeskRecents.remove(activity, key)
                        true
                    }
                    // The same macOS Dock magnification as the pinned icons: hover (mouse/trackpad)
                    // or a finger press swells the icon and its neighbours; name bubble above.
                    setOnHoverListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                                magnify(container, v)
                                true
                            }
                            MotionEvent.ACTION_HOVER_EXIT -> {
                                settle(container)
                                true
                            }
                            else -> false
                        }
                    }
                    setOnTouchListener { v, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> magnify(container, v)
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> settle(container)
                        }
                        false
                    }
                }
            IconEngine.b(activity).c(
                key,
                object : IconEngine.Callback {
                    override fun i(bitmap: Bitmap?) {
                        if (bitmap != null) icon.setImageBitmap(bitmap)
                    }
                },
            )
            container.addView(
                icon,
                LinearLayout.LayoutParams(size, size).apply {
                    marginStart = (3 * density).toInt()
                    marginEnd = (3 * density).toInt()
                },
            )
        }
        fitList(activity, keys.size)
    }

    /**
     * Caps the pinned-app list so the divider and the recent apps always fit inside the
     * pill. The list is a RecyclerView whose wrap_content measures its whole row at once;
     * with many pins it ate all the room and squeezed the recents section to zero width.
     */
    private fun fitList(activity: MainActivity, recentCount: Int) {
        val appList = activity.findViewById<View>(R.id.taskBarAppList) ?: return
        val lp = appList.layoutParams as? LinearLayout.LayoutParams ?: return
        val density = activity.resources.displayMetrics.density
        val dp = { v: Float -> (v * density).toInt() }
        val pill = activity.resources.displayMetrics.widthPixels - dp(24f)
        val start = activity.findViewById<View>(R.id.btnStartMenu)
        val startW = (start?.width?.takeIf { it > 0 } ?: dp(58f)) + dp(6f)
        val dividerW = dp(1f) + dp(12f)
        val recentW = if (recentCount > 0) recentCount * dp(40f) + dp(10f) else 0
        val budget = (pill - dp(16f) - startW - dividerW - recentW - dp(12f)).coerceAtLeast(0)
        val list = appList as? androidx.recyclerview.widget.RecyclerView
        val count = list?.adapter?.itemCount ?: 0
        val first = list?.getChildAt(0)
        val step = (first?.width?.takeIf { it > 0 } ?: dp(53f)) + dp(6f)
        val needed = count * step + dp(6f)
        val width = if (count == 0) 0 else minOf(needed, budget)
        if (lp.width != width) {
            lp.width = width
            appList.layoutParams = lp
        }
    }

    private var tip: PopupWindow? = null
    private var tipText: TextView? = null

    /** Swells [focus] and its neighbours within a macOS-like falloff radius; shows its name bubble. */
    private fun magnify(container: LinearLayout, focus: View) {
        val radius = 110f * container.resources.displayMetrics.density
        val focusCenter = (focus.left + focus.right) / 2f
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            val center = (child.left + child.right) / 2f
            val distance = abs(center - focusCenter)
            val scale = if (distance < radius) 1f + 0.55f * (1f - distance / radius) else 1f
            child.pivotX = child.width / 2f
            child.pivotY = child.height.toFloat()
            child.animate().scaleX(scale).scaleY(scale).setDuration(120L).start()
        }
        showTip(container, focus)
    }

    private fun settle(container: LinearLayout) {
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.scaleX != 1f || child.scaleY != 1f) {
                child.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
            }
        }
        hideTip()
    }

    private fun showTip(container: LinearLayout, icon: View) {
        val text = icon.contentDescription?.toString()?.takeIf { it.isNotBlank() } ?: return
        val context = container.context
        val dm = context.resources.displayMetrics
        val label =
            tipText ?: TextView(context).apply {
                setTextColor(0xFF1D1D1F.toInt())
                textSize = 12f
                typeface = Typeface.DEFAULT
                gravity = Gravity.CENTER
                val pad = (10 * dm.density).toInt()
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
        label.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val pw = label.measuredWidth.coerceAtLeast(1)
        val ph = label.measuredHeight.coerceAtLeast(1)
        val loc = IntArray(2)
        icon.getLocationOnScreen(loc)
        val x = loc[0] + (icon.width - pw) / 2
        val y = loc[1] - ph - (14 * dm.density).toInt()
        runCatching {
            if (popup.isShowing) popup.update(x, y, pw, ph) else popup.showAtLocation(icon, Gravity.NO_GRAVITY, x, y)
        }
    }

    private fun hideTip() {
        tip?.let { runCatching { if (it.isShowing) it.dismiss() } }
    }

    private fun labelOf(
        activity: MainActivity,
        key: String,
    ): String {
        if (key.contains('.')) {
            runCatching {
                val pm = activity.packageManager
                return pm.getApplicationLabel(pm.getApplicationInfo(key, 0)).toString()
            }
        }
        return runCatching { AppsDatabase.a(activity, key) }.getOrNull() ?: key
    }
}
