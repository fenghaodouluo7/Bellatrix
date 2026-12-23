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
    private const val SHOW = 4

    private var activityRef: WeakReference<MainActivity>? = null
    private var dividerRef: WeakReference<View>? = null
    private var containerRef: WeakReference<LinearLayout>? = null

    fun attach(activity: MainActivity) {
        val divider = activity.findViewById<View>(R.id.midesk_dock_divider) ?: return
        val container = activity.findViewById<LinearLayout>(R.id.midesk_dock_recent) ?: return
        activityRef = WeakReference(activity)
        dividerRef = WeakReference(divider)
        containerRef = WeakReference(container)
        MiDeskRecents.listener = { refresh() }
        refresh()
    }

    /** Rebuilds the icons; safe to call from any launcher refresh. */
    fun refresh() {
        val activity = activityRef?.get() ?: return
        val divider = dividerRef?.get() ?: return
        val container = containerRef?.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        val keys = MiDeskRecents.keys(activity).take(SHOW)
        container.removeAllViews()
        if (keys.isEmpty()) {
            divider.visibility = View.GONE
            container.visibility = View.GONE
            return
        }
        divider.visibility = View.VISIBLE
        container.visibility = View.VISIBLE
        val density = activity.resources.displayMetrics.density
        val size = (34 * density).toInt()
        val pad = (4 * density).toInt()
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
    }

    private fun labelOf(
        activity: MainActivity,
        key: String,
    ): String = runCatching { AppsDatabase.a(activity, key) }.getOrNull() ?: key
}
