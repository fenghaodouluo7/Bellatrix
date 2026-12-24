package com.bellatrixos

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import com.bellatrixos.adb.AdbBridge
import com.bellatrixos.widgets.FloatingLayout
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
 * a dropdown below the bar. The MiDesk (brand) menu mirrors the macOS Apple
 * menu — about, settings, recent items, force quit and the power items — and
 * the status cluster at the right opens MiDesk's control centre. A live clock
 * and battery percentage sit at the right.
 */
object MiDeskTopBar {
    private const val TAG = "midesk_top_bar"
    private const val BAR_HEIGHT_DP = 24

    /** Set once the bar is on screen; the launcher's own code shows the status bar again on resume and focus. */
    @Volatile
    var isAttached: Boolean = false
        private set

    /** One dropdown row: label + action, with an optional glyph and shortcut hint, or a separator. */
    private class MenuEntry(
        val label: Int = 0,
        val action: String? = null,
        val glyph: String? = null,
        val shortcut: String? = null,
        val separator: Boolean = false,
    ) {
        companion object {
            fun separator() = MenuEntry(separator = true)
        }
    }

    /** Recently opened third-party apps, for the Apple-style Recent Items submenu. */
    private val recents = ArrayList<ComponentName>()

    fun recordRecent(component: ComponentName) {
        recents.remove(component)
        recents.add(0, component)
        while (recents.size > 8) recents.removeAt(recents.size - 1)
    }

    /** Menu label -> items; an item's action is a menu-bar action, a Runtime global action, or null when unavailable. */
    private val MENUS: List<Pair<Int, List<MenuEntry>>> =
        listOf(
            R.string.midesk_brand to
                listOf(
                    MenuEntry(R.string.midesk_item_about_mac, "about-mac", "◉"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_settings, "settings", "⚙", "⌘,"),
                    MenuEntry(R.string.midesk_item_location, "location", "⌖"),
                    MenuEntry(R.string.midesk_item_app_store, "appstore", "Ⓐ"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_recent, "recent", "◷"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_force_quit, "force-quit", "⊗", "⌥⌘⎋"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_sleep, "sleep", "⏾"),
                    MenuEntry(R.string.midesk_item_restart, "restart", "↻"),
                    MenuEntry(R.string.midesk_item_shutdown, "shutdown", "⏻"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_lock_screen, "lock", "⚿", "⌃⌘Q"),
                    MenuEntry(R.string.midesk_item_logout, "logout", "⇥", "⇧⌘Q"),
                    MenuEntry.separator(),
                    MenuEntry(R.string.midesk_item_linux, "linux-settings", ">_"),
                    MenuEntry(R.string.midesk_item_coding_agents, "coding-agents", "⌘"),
                ),
            R.string.midesk_menu_file to
                listOf(
                    MenuEntry(R.string.midesk_item_terminal, "terminal", ">_", "⌘T"),
                    MenuEntry(R.string.midesk_item_files, "files", "▤", "⌘N"),
                ),
            R.string.midesk_menu_edit to
                listOf(
                    MenuEntry(R.string.midesk_item_cut, "menu-cut", "✂", "⌘X"),
                    MenuEntry(R.string.midesk_item_copy, "menu-copy", "❐", "⌘C"),
                    MenuEntry(R.string.midesk_item_paste, null, "📋", "⌘V"),
                ),
            R.string.midesk_menu_view to
                listOf(
                    MenuEntry(R.string.midesk_item_fullscreen, "menu-fullscreen", "⛶", "⌃⌘F"),
                    MenuEntry(R.string.midesk_item_show_desktop, "menu-show-desktop", "▣", "F11"),
                ),
            R.string.midesk_menu_window to
                listOf(
                    MenuEntry(R.string.midesk_item_minimize, "menu-minimize", "▔", "⌘M"),
                    MenuEntry(R.string.midesk_item_zoom, "menu-zoom", "↗", "⌘Z"),
                    MenuEntry(R.string.midesk_item_close, "menu-close", "✕", "⌘W"),
                ),
            R.string.midesk_menu_help to
                listOf(
                    MenuEntry(R.string.midesk_item_about, "settings", "?", ""),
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
        items: List<MenuEntry>,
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
        for (entry in items) {
            if (entry.separator) {
                column.addView(
                    View(activity),
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                        topMargin = px(5)
                        bottomMargin = px(5)
                        marginStart = px(28)
                        marginEnd = px(10)
                    },
                )
                continue
            }
            val row =
                LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(px(10), px(8), px(12), px(8))
                }
            val glyph =
                TextView(activity).apply {
                    text = entry.glyph.orEmpty()
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(if (entry.action == null) muted else ink)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    layoutParams =
                        LinearLayout.LayoutParams(px(22), LinearLayout.LayoutParams.WRAP_CONTENT)
                }
            val label =
                TextView(activity).apply {
                    text = activity.getString(entry.label)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(if (entry.action == null) muted else ink)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(px(6), 0, px(18), 0)
                    layoutParams =
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            val hint =
                TextView(activity).apply {
                    text = entry.shortcut.orEmpty()
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    setTextColor(muted)
                    gravity = Gravity.CENTER_VERTICAL or Gravity.END
                    includeFontPadding = false
                }
            row.addView(glyph)
            row.addView(label)
            row.addView(hint)
            val action = entry.action
            if (action != null) {
                row.setOnClickListener {
                    openPopup?.dismiss()
                    handleAction(activity, action, row)
                }
            }
            column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        val popup =
            PopupWindow(column, px(280), LinearLayout.LayoutParams.WRAP_CONTENT, true)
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

    /**
     * The menu bar's own actions: window management drives the focused window's title-bar
     * buttons — exactly what clicking them does — power items run as the shell through
     * Shizuku, and the edit items act on the focused field's selection. Everything else
     * goes to Runtime's global actions.
     */
    private fun handleAction(activity: AppCompatActivity, action: String, row: View): Boolean =
        when (action) {
            "menu-minimize" -> clickFocused(activity, R.id.btn_minimize)
            "menu-zoom", "menu-fullscreen" -> clickFocused(activity, R.id.btn_resize)
            "menu-close" -> clickFocused(activity, R.id.btn_close) || GlobalKeys.handler("close")
            "menu-show-desktop" -> {
                val windows = windows(activity)
                windows.forEach { it.findViewById<View>(R.id.btn_minimize)?.performClick() }
                windows.isNotEmpty()
            }
            "menu-copy" -> copySelection(activity, cut = false)
            "menu-cut" -> copySelection(activity, cut = true)
            "about-mac" -> {
                showAbout(activity)
                true
            }
            "location" -> {
                runCatching { activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                true
            }
            "appstore" -> {
                openStore(activity)
                true
            }
            "recent" -> {
                showRecent(activity, row)
                true
            }
            "force-quit" -> clickFocused(activity, R.id.btn_close) || GlobalKeys.handler("close")
            "sleep", "lock" -> {
                shell(activity, "input keyevent KEYCODE_SLEEP")
                true
            }
            "restart" -> confirmPower(activity, R.string.midesk_item_restart, "svc power reboot")
            "shutdown" -> confirmPower(activity, R.string.midesk_item_shutdown, "svc power shutdown")
            "logout" -> {
                shell(activity, "input keyevent KEYCODE_HOME")
                true
            }
            else -> GlobalKeys.handler(action)
        }

    /** The Apple-menu "About This Mac" panel, as a small dialog. */
    private fun showAbout(activity: AppCompatActivity) {
        val version =
            runCatching {
                activity.packageManager.getPackageInfo(activity.packageName, 0).versionName
            }.getOrNull() ?: "3.4.27"
        val message = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nAndroid ${android.os.Build.VERSION.RELEASE}\nMiDesk $version"
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.midesk_item_about_mac))
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun openStore(activity: AppCompatActivity) {
        for (pkg in listOf("com.xiaomi.market", "com.android.vending")) {
            val intent = activity.packageManager.getLaunchIntentForPackage(pkg) ?: continue
            runCatching { activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
    }

    /** The Recent Items submenu: the last third-party apps MiDesk opened. */
    private fun showRecent(activity: AppCompatActivity, anchor: View) {
        if (recents.isEmpty()) return
        val px = { dp: Int -> (dp * activity.resources.displayMetrics.density).toInt() }
        val column =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(6), px(6), px(6), px(6))
            }
        val ink = 0xFF1D1D1F.toInt()
        for (component in recents.toList()) {
            val label =
                runCatching {
                    val info = activity.packageManager.getApplicationInfo(component.packageName, 0)
                    activity.packageManager.getApplicationLabel(info).toString()
                }.getOrNull() ?: component.packageName
            val row =
                TextView(activity).apply {
                    text = label
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(ink)
                    setPadding(px(12), px(8), px(24), px(8))
                    setOnClickListener {
                        openPopup?.dismiss()
                        (activity.applicationContext as? App)?.runtime?.androidApps
                            ?.openInWindow(component, null)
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
                }
        popup.showAsDropDown(anchor, anchor.width, 0)
    }

    /** Power items ask once, then run as the shell through Shizuku. */
    private fun confirmPower(activity: AppCompatActivity, title: Int, cmd: String): Boolean {
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setPositiveButton(android.R.string.ok) { _, _ -> shell(activity, cmd) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
        return true
    }

    private fun shell(activity: AppCompatActivity, cmd: String) {
        val bridge = (activity.applicationContext as? App)?.runtime?.adb ?: return
        bridge.runShell(activity, cmd) { }
    }

    private fun bridgeOf(activity: AppCompatActivity): AdbBridge? =
        (activity.applicationContext as? App)?.runtime?.adb

    /** Every native window on the layer. */
    private fun windows(activity: AppCompatActivity): List<FloatingLayout> {
        val layer = activity.findViewById<ViewGroup>(R.id.apps_window) ?: return emptyList()
        val found = ArrayList<FloatingLayout>()
        fun walk(view: View) {
            if (view is FloatingLayout) found.add(view)
            if (view is ViewGroup) for (i in 0 until view.childCount) walk(view.getChildAt(i))
        }
        walk(layer)
        return found
    }

    /** The window that owns focus (its title-bar buttons act on it); topmost otherwise. */
    private fun focusedWindow(activity: AppCompatActivity): FloatingLayout? {
        val all = windows(activity)
        return all.lastOrNull { it.B } ?: all.lastOrNull()
    }

    private fun clickFocused(activity: AppCompatActivity, id: Int): Boolean {
        val button = focusedWindow(activity)?.findViewById<View>(id) ?: return false
        button.performClick()
        return true
    }

    /** Copies the focused field's selection to the clipboard, clearing it for cut. */
    private fun copySelection(activity: AppCompatActivity, cut: Boolean): Boolean {
        val view = activity.currentFocus as? TextView ?: return false
        val start = view.selectionStart
        val end = view.selectionEnd
        if (start < 0 || end <= start) return false
        val text = view.text.subSequence(start, end).toString()
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
        if (cut && view is EditText) {
            view.text.replace(start, end, "")
            view.setSelection(start)
        }
        return true
    }

    /** "↓ 8 KB/s" style transfer speed. */
    private fun formatSpeed(bytesPerSec: Double): String =
        when {
            bytesPerSec >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024 * 1024))
            bytesPerSec >= 1024 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024)
            else -> String.format(Locale.US, "%.0f B/s", bytesPerSec)
        }

    /** The input-method badge of the reference (拼 for a Chinese IME, En otherwise). */
    private fun imeLabel(activity: AppCompatActivity): String {
        val id =
            runCatching { Settings.Secure.getString(activity.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) }
                .getOrNull().orEmpty().lowercase()
        if (id.isEmpty()) return "拼"
        val chinese =
            listOf("pinyin", "sogou", "baidu", "iflytek", "miui", "xiaoai", "google", "inputmethod").any { id.contains(it) }
        return if (chinese) "拼" else "En"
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
            val anchor =
                label(activity.getString(labelRes).removePrefix("● "), bold = labelRes == R.string.midesk_brand)
            if (labelRes == R.string.midesk_brand) {
                // The brand mark: the black Xiaomi "mi" logo instead of a plain dot.
                anchor.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    ContextCompat.getDrawable(activity, R.drawable.midesk_mi_logo), null, null, null,
                )
                anchor.compoundDrawablePadding = px(6)
            }
            anchor.setOnClickListener { showMenu(activity, anchor, items, px) }
            addWithMargin(bar, anchor, if (first) 0 else 12)
            first = false
        }

        bar.addView(
            View(activity),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )

        // The right cluster mirrors the macOS menu bar reference: battery %, network
        // speed, input-method badge, battery icon, Wi-Fi, search, Control Centre and
        // the date + time.
        val batteryPercent = label("")
        val speed = label("↓ 0 KB/s", size = 12f)
        val ime = label("拼", size = 12f)
        val batteryIcon = BatteryIcon(activity)
        val wifiIcon = WifiIcon(activity)
        val search = SearchIcon(activity)
        val controlCentre = ControlCenterIcon(activity)
        val clock = label("")
        val openControlCentre =
            View.OnClickListener { anchor -> MiDeskControlCenter.show(activity, anchor) }
        // Only the Control Centre glyph opens the panel; the other items are display-only.
        controlCentre.setOnClickListener(openControlCentre)
        search.setOnClickListener {
            activity.findViewById<View>(R.id.btnStartMenu)?.takeIf { it.visibility == View.VISIBLE }?.performClick()
        }
        clock.setOnClickListener { activity.findViewById<View>(R.id.btn_calendar)?.performClick() }
        val batteryBox =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(batteryIcon, LinearLayout.LayoutParams(px(25), px(12)))
                addView(
                    batteryPercent,
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = px(3) },
                )
            }
        addWithMargin(bar, speed, 0)
        addWithMargin(bar, ime, 10)
        bar.addView(
            batteryBox,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = px(8) },
        )
        bar.addView(wifiIcon, LinearLayout.LayoutParams(px(20), px(15)).apply { marginStart = px(9) })
        bar.addView(search, LinearLayout.LayoutParams(px(15), px(15)).apply { marginStart = px(10) })
        bar.addView(controlCentre, LinearLayout.LayoutParams(px(20), px(13)).apply { marginStart = px(10) })
        addWithMargin(bar, clock, 12)

        val batteryManager = activity.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val handler = Handler(Looper.getMainLooper())
        var lastRx = -1L
        var lastTime = 0L
        val update =
            object : Runnable {
                override fun run() {
                    val percent =
                        batteryManager
                            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                            ?.takeIf { it in 0..100 }
                    batteryIcon.level = (percent ?: 100) / 100f
                    batteryIcon.charging = batteryManager?.isCharging == true
                    batteryIcon.invalidate()
                    batteryPercent.text = percent?.let { activity.getString(R.string.midesk_status_battery, it) }.orEmpty()
                    val now = SystemClock.elapsedRealtime()
                    val rx = runCatching { TrafficStats.getTotalRxBytes() }.getOrDefault(-1L)
                    if (lastRx >= 0 && rx >= lastRx && now > lastTime) {
                        val bytesPerSec = (rx - lastRx) * 1000.0 / (now - lastTime)
                        speed.text = "↓ " + formatSpeed(bytesPerSec)
                    }
                    lastRx = rx
                    lastTime = now
                    ime.text = imeLabel(activity)
                    clock.text = SimpleDateFormat("M月d日 E HH:mm", Locale.getDefault()).format(Date())
                    handler.postDelayed(this, 2_000L)
                }
            }
        val imeFilter = IntentFilter(Intent.ACTION_INPUT_METHOD_CHANGED)
        val imeReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    ime.text = imeLabel(activity)
                }
            }
        var imeRegistered = false
        bar.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= 33) {
                            activity.registerReceiver(imeReceiver, imeFilter, Context.RECEIVER_NOT_EXPORTED)
                        } else {
                            activity.registerReceiver(imeReceiver, imeFilter)
                        }
                        imeRegistered = true
                    }
                    update.run()
                }

                override fun onViewDetachedFromWindow(v: View) {
                    handler.removeCallbacks(update)
                    if (imeRegistered) {
                        imeRegistered = false
                        runCatching { activity.unregisterReceiver(imeReceiver) }
                    }
                }
            },
        )
        return bar
    }

    /** The sound popover: a compact volume slider under the sound item. */
    private fun soundPopover(activity: AppCompatActivity, anchor: View) {
        val px = { dp: Int -> (dp * activity.resources.displayMetrics.density).toInt() }
        val audio = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val panel =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(14), px(12), px(14), px(12))
                background =
                    GradientDrawable().apply {
                        setColor(0xF2FFFFFF.toInt())
                        cornerRadius = px(12).toFloat()
                    }
            }
        panel.addView(
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_cc_volume)
                setTextColor(0xFF1D1D1F.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            },
        )
        val bar =
            SeekBar(activity).apply {
                max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                            if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
                        }

                        override fun onStartTrackingTouch(sb: SeekBar?) {}
                        override fun onStopTrackingTouch(sb: SeekBar?) {}
                    },
                )
            }
        panel.addView(bar, LinearLayout.LayoutParams(px(220), LinearLayout.LayoutParams.WRAP_CONTENT))
        PopupWindow(panel, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true)
            .showAsDropDown(anchor, -px(40), px(4))
    }

    /** The menu bar's drawn Wi-Fi fan: three arcs over a dot. */
    private class WifiIcon(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            paint.color = 0xFF1D1D1F.toInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = h * 0.10f
            paint.strokeCap = Paint.Cap.ROUND
            val cx = w / 2f
            val cy = h * 1.02f
            for (i in 0..2) {
                val radius = h * (0.86f - i * 0.26f)
                canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, 225f, 90f, false, paint)
            }
            paint.style = Paint.Style.FILL
            canvas.drawCircle(cx, h * 0.86f, h * 0.10f, paint)
        }
    }

    /** The menu bar's drawn magnifier. */
    private class SearchIcon(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            paint.color = 0xFF1D1D1F.toInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = h * 0.11f
            paint.strokeCap = Paint.Cap.ROUND
            val r = w * 0.32f
            canvas.drawCircle(w * 0.42f, h * 0.42f, r, paint)
            canvas.drawLine(w * 0.66f, h * 0.66f, w * 0.95f, h * 0.95f, paint)
        }
    }

    /** The macOS-style Control Centre mark: two stacked switches with a knob each. */
    private class ControlCenterIcon(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = h * 0.13f
            paint.color = 0xFF1D1D1F.toInt()
            val r = h * 0.20f
            val top = h * 0.26f
            val bottom = h * 0.74f
            canvas.drawRoundRect(h * 0.10f, top - r, w - h * 0.10f, top + r, r, r, paint)
            canvas.drawRoundRect(h * 0.10f, bottom - r, w - h * 0.10f, bottom + r, r, r, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(w * 0.68f, top, r * 0.62f, paint)
            canvas.drawCircle(w * 0.32f, bottom, r * 0.62f, paint)
        }
    }

    /** A small drawn battery: outline, level fill and a bolt while charging. */
    private class BatteryIcon(context: Context) : View(context) {
        var level: Float = 1f
        var charging: Boolean = false
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            val d = resources.displayMetrics.density
            layoutParams = LinearLayout.LayoutParams((25 * d).toInt(), (12 * d).toInt())
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val r = h * 0.28f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = h * 0.10f
            paint.color = inkColor
            canvas.drawRoundRect(h * 0.10f, h * 0.10f, w - h * 0.42f, h * 0.90f, r, r, paint)
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(w - h * 0.34f, h * 0.32f, w - h * 0.10f, h * 0.68f, h * 0.12f, h * 0.12f, paint)
            val left = h * 0.22f
            val right = w - h * 0.54f
            val fill = (right - left) * level.coerceIn(0f, 1f)
            if (fill > 1f) {
                canvas.drawRoundRect(left, h * 0.22f, left + fill, h * 0.78f, r * 0.6f, r * 0.6f, paint)
            }
            if (charging) {
                val cx = (left + right) / 2f
                val bw = h * 0.5f
                val bh = h * 0.62f
                val bolt = Path()
                bolt.moveTo(cx + bw * 0.18f, h * 0.5f - bh / 2f)
                bolt.lineTo(cx - bw * 0.42f, h * 0.5f + bh * 0.10f)
                bolt.lineTo(cx - bw * 0.06f, h * 0.5f + bh * 0.10f)
                bolt.lineTo(cx - bw * 0.18f, h * 0.5f + bh / 2f)
                bolt.lineTo(cx + bw * 0.42f, h * 0.5f - bh * 0.10f)
                bolt.lineTo(cx + bw * 0.06f, h * 0.5f - bh * 0.10f)
                bolt.close()
                paint.color = 0xFFFFFFFF.toInt()
                canvas.drawPath(bolt, paint)
                paint.color = inkColor
            }
        }

        private val inkColor = 0xFF1D1D1F.toInt()
    }
}
