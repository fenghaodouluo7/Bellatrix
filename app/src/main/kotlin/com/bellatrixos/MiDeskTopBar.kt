package com.bellatrixos

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.bellatrixos.ui.showStatusBar
import com.bellatrixos.ui.nativeui.GlobalKeys
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A macOS-like menu bar for MiDesk's side-by-side shell.
 *
 * It is overlaid above Bellatrix's native window layer. The app layer is moved
 * down by the bar height, the Android status bar is hidden, and each menu opens
 * a dropdown below the bar; the items that map to a launcher action run it and
 * the rest are shown disabled, as an unavailable macOS item would be. A live
 * clock and battery percentage sit at the right.
 */
object MiDeskTopBar {
    private const val TAG = "midesk_top_bar"
    private const val BAR_HEIGHT_DP = 24

    /** Set once the bar is on screen; the launcher's own code shows the status bar again on resume and focus. */
    @Volatile
    var isAttached: Boolean = false
        private set

    /** Menu label -> items; an item's action is one of Runtime's global actions, or null when unavailable. */
    private val MENUS: List<Pair<Int, List<Pair<Int, String?>>>> =
        listOf(
            R.string.midesk_brand to
                listOf(
                    R.string.midesk_item_settings to "settings",
                    R.string.midesk_item_linux to "linux-settings",
                    R.string.midesk_item_coding_agents to "coding-agents",
                ),
            R.string.midesk_menu_file to
                listOf(
                    R.string.midesk_item_terminal to "terminal",
                    R.string.midesk_item_files to "files",
                ),
            R.string.midesk_menu_edit to
                listOf(
                    R.string.midesk_item_cut to null,
                    R.string.midesk_item_copy to null,
                    R.string.midesk_item_paste to null,
                ),
            R.string.midesk_menu_view to
                listOf(
                    R.string.midesk_item_fullscreen to null,
                    R.string.midesk_item_show_desktop to null,
                ),
            R.string.midesk_menu_window to
                listOf(
                    R.string.midesk_item_minimize to null,
                    R.string.midesk_item_zoom to null,
                    R.string.midesk_item_close to "close",
                ),
            R.string.midesk_menu_help to
                listOf(
                    R.string.midesk_item_about to "settings",
                ),
        )

    private var openPopup: PopupWindow? = null

    fun attach(activity: AppCompatActivity) {
        openPopup?.dismiss()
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
        isAttached = true
        showStatusBar(activity, false)
    }

    /** Shows the dropdown for one menu label, dismissing any other. */
    private fun showMenu(
        activity: AppCompatActivity,
        anchor: TextView,
        items: List<Pair<Int, String?>>,
        px: (Int) -> Int,
    ) {
        openPopup?.dismiss()
        val column =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(6), px(6), px(6), px(6))
            }
        val ink = 0xFF1D1D1F.toInt()
        val muted = 0xB36E6E73.toInt()
        for ((labelRes, action) in items) {
            val row =
                TextView(activity).apply {
                    text = activity.getString(labelRes)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(if (action == null) muted else ink)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(px(16), px(9), px(24), px(9))
                    if (action != null) {
                        setOnClickListener {
                            openPopup?.dismiss()
                            GlobalKeys.handler(action)
                        }
                    }
                }
            column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        val popup =
            PopupWindow(column, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true)
                .apply {
                    setBackgroundDrawable(
                        GradientDrawable().apply {
                            setColor(0xF2FFFFFF.toInt())
                            cornerRadius = px(12).toFloat()
                            setStroke(px(1), 0x33000000)
                        },
                    )
                    elevation = px(8).toFloat()
                    isOutsideTouchable = true
                    setOnDismissListener {
                        openPopup = null
                        anchor.background = null
                    }
                }
        anchor.background =
            GradientDrawable().apply {
                setColor(0x33000000)
                cornerRadius = px(5).toFloat()
            }
        popup.showAsDropDown(anchor, 0, px(3))
        openPopup = popup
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

        var first = true
        for ((labelRes, items) in MENUS) {
            val anchor = label(activity.getString(labelRes), bold = labelRes == R.string.midesk_brand)
            anchor.setOnClickListener { showMenu(activity, anchor, items, px) }
            addWithMargin(bar, anchor, if (first) 0 else 12)
            first = false
        }

        bar.addView(
            View(activity),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )

        val net = label(activity.getString(R.string.midesk_status_wifi))
        val battery = label("")
        val clock = label("")
        // The Windows-style tray is hidden in MiDesk; its actions open from these status items.
        val openActionCenter =
            View.OnClickListener {
                activity.findViewById<View>(R.id.btn_action_center)?.performClick()
            }
        net.setOnClickListener(openActionCenter)
        battery.setOnClickListener(openActionCenter)
        clock.setOnClickListener { activity.findViewById<View>(R.id.btn_calendar)?.performClick() }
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
