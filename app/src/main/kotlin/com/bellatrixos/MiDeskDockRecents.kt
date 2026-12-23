package com.bellatrixos

import android.graphics.Bitmap
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.bellatrixos.windows.icons.IconEngine
import com.bellatrixos.windows.installed_apps.AppsDatabase
import java.lang.ref.WeakReference

/**
 * The Dock's recent-apps section: a vertical divider and, to its right, the last
 * apps MiDesk opened. Lives in `taskbar.xml` beside the Dock's icon list so it
 * scrolls and magnifies with the same bar.
 */
object MiDeskDockRecents {
    private const val SHOW = 3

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
        // Same 36 dp icon as the pinned Dock icons (taskbar_app_size in landscape), no inner padding.
        val size = (36 * density).toInt()
        // 8 dp each side: a 52 dp step keeps a 1.55x icon and its scaled neighbour from overlapping.
        val iconPad = (8 * density).toInt()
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
                    contentDescription = labelOf(activity, key)
                    setOnClickListener {
                        activity.M(key, null, "")
                    }
                    setOnLongClickListener {
                        MiDeskRecents.remove(activity, key)
                        true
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
        val recentW = if (recentCount > 0) recentCount * dp(52f) + dp(10f) else 0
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
