package com.bellatrixos

import android.content.Context
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.bellatrixos.ui.showStatusBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A macOS-like menu bar for MiDesk's side-by-side shell.
 *
 * It is overlaid above Bellatrix's native window layer. The app layer is moved
 * down by the bar height, the Android status bar is hidden, and the bar shows a
 * few placeholder menus with a live clock and battery percentage.
 */
object MiDeskTopBar {
    private const val TAG = "midesk_top_bar"
    private const val BAR_HEIGHT_DP = 24

    fun attach(activity: AppCompatActivity) {
        val root = activity.findViewById<ConstraintLayout>(R.id.window_main) ?: return
        val density = activity.resources.displayMetrics.density
        val height = (BAR_HEIGHT_DP * density).toInt().coerceAtLeast(1)

        if (root.findViewWithTag<View>(TAG) == null) {
            val bar = build(activity, density)
            root.addView(bar)
            root.findViewById<View>(R.id.apps_window)?.let { appLayer ->
                val lp = appLayer.layoutParams
                if (lp is ConstraintLayout.LayoutParams) {
                    lp.topMargin = height
                    appLayer.layoutParams = lp
                }
            }
        }
        showStatusBar(activity, false)
    }

    private fun build(activity: AppCompatActivity, density: Float): LinearLayout {
        val px = { dp: Int -> (dp * density).toInt() }
        val ink = 0xFF1D1D1F.toInt()
        val bar =
            LinearLayout(activity).apply {
                tag = TAG
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(0xD9F2F2F7.toInt())
                setPadding(px(12), 0, px(12), 0)
                layoutParams =
                    ConstraintLayout.LayoutParams(
                        ConstraintLayout.LayoutParams.MATCH_PARENT,
                        px(BAR_HEIGHT_DP),
                    ).apply {
                        topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                        startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                        endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                }
                translationZ = 10000f
                elevation = 2f
                isClickable = true
            }

        fun label(
            text: String,
            bold: Boolean = false,
            size: Float = 13f,
        ): TextView =
            TextView(activity).apply {
                this.text = text
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
            }

        fun addWithMargin(
            target: LinearLayout,
            child: View,
            start: Int = 0,
        ) {
            target.addView(
                child,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginStart = px(start) },
            )
        }

        val brand = label(activity.getString(R.string.midesk_brand), bold = true)
        addWithMargin(bar, brand, 0)
        val menus =
            listOf(
                R.string.midesk_menu_file,
                R.string.midesk_menu_edit,
                R.string.midesk_menu_view,
                R.string.midesk_menu_window,
                R.string.midesk_menu_help,
            )
        for (menu in menus) {
            addWithMargin(bar, label(activity.getString(menu)), 12)
        }

        bar.addView(
            View(activity),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )

        val net = label(activity.getString(R.string.midesk_status_wifi))
        val battery = label("")
        val clock = label("")
        addWithMargin(bar, net, 0)
        addWithMargin(bar, battery, 12)
        addWithMargin(bar, clock, 12)

        val batteryManager = activity.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val handler = Handler(Looper.getMainLooper())
        val update =
            object : Runnable {
                override fun run() {
                    val percent =
                        batteryManager
                            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                            ?.takeIf { it in 0..100 }
                    battery.text = percent?.let { activity.getString(R.string.midesk_status_battery, it) }.orEmpty()
                    clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    handler.postDelayed(this, 30_000L)
                }
            }
        bar.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    update.run()
                }

                override fun onViewDetachedFromWindow(v: View) {
                    handler.removeCallbacks(update)
                }
            },
        )
        return bar
    }
}
