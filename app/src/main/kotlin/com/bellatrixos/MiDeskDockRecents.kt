package com.bellatrixos

import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bellatrixos.taskbar.MagnifyRecyclerView
import com.bellatrixos.windows.icons.IconEngine
import com.bellatrixos.windows.installed_apps.AppsDatabase
import java.lang.ref.WeakReference

/**
 * The Dock's recent-apps section: a vertical divider and, to its right, the last
 * three apps MiDesk opened — inside the same [MagnifyRecyclerView] the pinned icons
 * use, so hover/press magnification, the name bubble and the settle-on-exit are
 * exactly the Dock's own behaviour.
 */
object MiDeskDockRecents {
    private const val SHOW = 3
    private const val ICON_DP = 36
    /** Each side; a 52 dp step keeps a 1.55x icon and its scaled neighbour from overlapping. */
    private const val GAP_DP = 8

    private var activityRef: WeakReference<MainActivity>? = null
    private var adapterRef: RecentsAdapter? = null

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
        val row = activity.findViewById<RecyclerView>(R.id.midesk_dock_recent) ?: return
        val keys = MiDeskRecents.keys(activity).take(SHOW)
        val adapter =
            adapterRef?.takeIf { it.activity === activity }
                ?: RecentsAdapter(activity).also {
                    adapterRef = it
                    row.layoutManager = LinearLayoutManager(activity, RecyclerView.HORIZONTAL, false)
                    row.itemAnimator = null
                    row.adapter = it
                }
        adapter.keys = keys
        adapter.notifyDataSetChanged()
        if (keys.isEmpty()) {
            divider.visibility = View.GONE
            row.visibility = View.GONE
            fitList(activity, 0)
            return
        }
        divider.visibility = View.VISIBLE
        row.visibility = View.VISIBLE
        val density = activity.resources.displayMetrics.density
        val size = (ICON_DP * density).toInt()
        val gap = (GAP_DP * density).toInt()
        // The row's wrap_content measurement came back as zero width on HyperOS; pin the exact
        // width the icons need so the pill always reserves room for them.
        (row.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            val wanted = keys.size * (size + 2 * gap)
            if (lp.width != wanted) {
                lp.width = wanted
                row.layoutParams = lp
            }
        }
        fitList(activity, keys.size)
    }

    /** The same idea as a pinned Dock icon: an app icon that magnifies and carries a name bubble. */
    private class RecentsAdapter(val activity: MainActivity) : RecyclerView.Adapter<RecentsAdapter.VH>() {
        class VH(val view: ImageView) : RecyclerView.ViewHolder(view)

        var keys: List<String> = emptyList()

        override fun getItemCount(): Int = keys.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val density = activity.resources.displayMetrics.density
            val size = (ICON_DP * density).toInt()
            val gap = (GAP_DP * density).toInt()
            val icon =
                ImageView(activity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams =
                        RecyclerView.LayoutParams(size, size).apply {
                            marginStart = gap
                            marginEnd = gap
                        }
                }
            return VH(icon)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val key = keys.getOrNull(position) ?: return
            val icon = holder.view
            icon.contentDescription = labelOf(activity, key)
            icon.setOnClickListener { activity.M(key, null, "") }
            icon.setOnLongClickListener {
                MiDeskRecents.remove(activity, key)
                true
            }
            IconEngine.b(activity).c(
                key,
                object : IconEngine.Callback {
                    override fun i(bitmap: Bitmap?) {
                        if (bitmap != null) icon.setImageBitmap(bitmap)
                    }
                },
            )
        }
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
        val list = appList as? RecyclerView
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

    private fun labelOf(activity: MainActivity, key: String): String {
        MiDeskNames.label(activity, key)?.let { return it }
        if (key.contains('.')) {
            runCatching {
                val pm = activity.packageManager
                return pm.getApplicationLabel(pm.getApplicationInfo(key, 0)).toString()
            }
        }
        return runCatching { AppsDatabase.a(activity, key) }.getOrNull() ?: key
    }
}
