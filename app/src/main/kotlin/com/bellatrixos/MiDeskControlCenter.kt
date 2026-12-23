package com.bellatrixos

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bellatrixos.adb.AdbBridge
import com.bellatrixos.widgets.runtime.MediaListener

/**
 * The MiDesk control centre: the macOS-style glass panel that opens from the
 * menu bar's status cluster. Connectivity and focus toggles on the left, media
 * transport on the right, quick buttons and brightness/volume sliders below —
 * the same shape as the macOS Control Centre in the design reference.
 *
 * Toggles that ordinary apps cannot flip (Wi-Fi, Do Not Disturb, brightness,
 * screenshots) run as the shell through Shizuku; volume and media keys use the
 * standard Android APIs.
 */
object MiDeskControlCenter {
    private val handler = Handler(Looper.getMainLooper())
    private var popup: PopupWindow? = null

    private val ink = 0xFF1D1D1F.toInt()
    private val muted = 0xB36E6E73.toInt()
    // Liquid-glass look: translucent white cards with a light inner stroke.
    private val cardColor = 0x99FFFFFF.toInt()
    private val accent = 0xFF0A84FF.toInt()

    fun show(activity: AppCompatActivity, anchor: View) {
        if (popup?.isShowing == true) {
            popup?.dismiss()
            return
        }
        val density = activity.resources.displayMetrics.density
        val px = { dp: Int -> (dp * density).toInt() }

        val panel =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(10), px(10), px(10), px(10))
                background =
                    GradientDrawable().apply {
                        setColor(0xB3F2F2F7.toInt())
                        cornerRadius = px(24).toFloat()
                        setStroke(px(1), 0x80FFFFFF.toInt())
                    }
            }

        val cleanups = ArrayList<() -> Unit>()
        val top = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        top.addView(connectivityCard(activity, px, cleanups), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = px(6) })
        top.addView(mediaCard(activity, px, cleanups), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(6) })
        panel.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val quick = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(6), 0, 0)
        }
        quick.addView(
            quickButton(activity, px, "⌗", activity.getString(R.string.midesk_cc_screenshot)) {
                shell(activity, "input keyevent 120")
            },
            LinearLayout.LayoutParams(0, px(64), 1f).apply { marginEnd = px(6) },
        )
        quick.addView(
            quickButton(activity, px, "⚿", activity.getString(R.string.midesk_cc_lock)) {
                shell(activity, "input keyevent KEYCODE_SLEEP")
            },
            LinearLayout.LayoutParams(0, px(64), 1f).apply { marginStart = px(3); marginEnd = px(3) },
        )
        quick.addView(
            quickButton(activity, px, "☀", activity.getString(R.string.midesk_cc_display)) {
                runCatching {
                    activity.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            LinearLayout.LayoutParams(0, px(64), 1f).apply { marginStart = px(6) },
        )
        panel.addView(quick, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        panel.addView(
            sliderCard(activity, px, "☀", activity.getString(R.string.midesk_cc_display), brightnessOf(activity), 255) { value ->
                shellDebounced(
                    activity,
                    "settings put system screen_brightness_mode 0; settings put system screen_brightness $value",
                )
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) },
        )

        val audio = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        panel.addView(
            sliderCard(
                activity,
                px,
                "♪",
                activity.getString(R.string.midesk_cc_volume),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
            ) { value -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) },
        )

        val window =
            PopupWindow(panel, px(340), ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
                elevation = px(10).toFloat()
                isOutsideTouchable = true
                setOnDismissListener {
                    cleanups.forEach { runCatching { it() } }
                    popup = null
                }
            }
        window.showAsDropDown(anchor, -(px(340) - anchor.width) / 2, px(4))
        popup = window
    }

    /** Wi-Fi / Bluetooth / Focus toggles with their state underneath, kept in sync with the system. */
    private fun connectivityCard(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        cleanups: MutableList<() -> Unit>,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(cardColor, px(18))
                setPadding(px(4), px(4), px(4), px(4))
            }

        val appContext = activity.applicationContext
        val on = activity.getString(R.string.midesk_cc_on)
        val off = activity.getString(R.string.midesk_cc_off)
        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
        val wifiSub = { if (wifiManager.isWifiEnabled) on else off }
        val wifiRow = toggleRow(activity, px, "◉", activity.getString(R.string.midesk_cc_wifi), wifiSub()) {
            val enable = !wifiManager.isWifiEnabled
            shell(activity, "svc wifi ${if (enable) "enable" else "disable"}")
            handler.postDelayed({ (it.tag as? TextView)?.text = wifiSub() }, 900L)
        }
        card.addView(wifiRow, matchWrap)
        card.addView(divider(activity, px))

        val btSub = { if (bluetoothOf(activity)?.isEnabled == true) on else off }
        val btRow = toggleRow(activity, px, "✳", activity.getString(R.string.midesk_cc_bluetooth), btSub()) {
            val enable = bluetoothOf(activity)?.isEnabled != true
            // Android 13+ blocks apps from flipping Bluetooth; the shell (Shizuku) may.
            shell(activity, "svc bluetooth ${if (enable) "enable" else "disable"}")
            handler.postDelayed({ (it.tag as? TextView)?.text = btSub() }, 1200L)
        }
        card.addView(btRow, matchWrap)
        card.addView(divider(activity, px))

        val focusRow = toggleRow(activity, px, "☾", activity.getString(R.string.midesk_cc_focus), if (isDndOn(activity)) on else off) {
            val next = !isDndOn(activity)
            shell(activity, "settings put global zen_mode ${if (next) 1 else 0}")
            (it.tag as? TextView)?.text = if (next) on else off
            handler.postDelayed({ (it.tag as? TextView)?.text = if (isDndOn(activity)) on else off }, 700L)
        }
        card.addView(focusRow, matchWrap)

        // Wi-Fi and Bluetooth may be flipped from elsewhere (settings, tiles, shell): follow the system broadcasts.
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    (wifiRow.tag as? TextView)?.text = wifiSub()
                    (btRow.tag as? TextView)?.text = btSub()
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            }
        val registered =
            runCatching {
                if (Build.VERSION.SDK_INT >= 33) {
                    appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    appContext.registerReceiver(receiver, filter)
                }
            }.isSuccess
        if (registered) cleanups.add { runCatching { appContext.unregisterReceiver(receiver) } }
        return card
    }

    /** The media card: the current track (when notification access is granted) plus the three transport glyphs. */
    private fun mediaCard(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        cleanups: MutableList<() -> Unit>,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(cardColor, px(18))
                setPadding(px(10), px(12), px(10), px(10))
            }
        val titleView =
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_cc_not_playing)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
        val hintView =
            TextView(activity).apply {
                text = ""
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                gravity = Gravity.CENTER
                includeFontPadding = false
                visibility = View.GONE
            }
        card.addView(titleView, matchWrap)
        card.addView(hintView, matchWrap)

        val appContext = activity.applicationContext
        val component = ComponentName(appContext, MediaListener::class.java)
        val notifications = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val granted = runCatching { notifications.isNotificationListenerAccessGranted(component) }.getOrDefault(false)
        var controller: MediaController? = null

        fun openAccessSettings() {
            val list = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT < 30) {
                runCatching { activity.startActivity(list) }
                return
            }
            val detail =
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { activity.startActivity(detail) }.onFailure { runCatching { activity.startActivity(list) } }
        }

        fun openPlayingApp() {
            val pkg = controller?.packageName ?: return
            val launch = appContext.packageManager.getLaunchIntentForPackage(pkg) ?: return
            runCatching { activity.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }

        fun transport(code: Int) {
            val c = controller
            if (c != null) {
                val controls = c.transportControls
                when (code) {
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> controls.skipToPrevious()
                    KeyEvent.KEYCODE_MEDIA_NEXT -> controls.skipToNext()
                    else ->
                        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
                }
            } else {
                dispatchMedia(activity, code)
            }
        }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, px(10), 0, 0)
        }
        val buttons = ArrayList<TextView>()
        for ((glyph, code) in listOf("◀◀" to KeyEvent.KEYCODE_MEDIA_PREVIOUS, "▶" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "▶▶" to KeyEvent.KEYCODE_MEDIA_NEXT)) {
            val button =
                TextView(activity).apply {
                    text = glyph
                    setTextColor(ink)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    includeFontPadding = false
                    setPadding(px(2), px(2), px(2), px(2))
                    setOnClickListener { transport(code) }
                }
            buttons.add(button)
            // Equal thirds: earlier a MATCH_PARENT child filled the whole row and hid the rest,
            // and WRAP_CONTENT let the next-track glyph wrap onto a second line.
            row.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        val playButton = buttons[1]
        card.addView(row, matchWrap)
        val openMedia = View.OnClickListener { if (!granted) openAccessSettings() else openPlayingApp() }
        card.setOnClickListener(openMedia)
        titleView.setOnClickListener(openMedia)

        // Now-playing line: reads the active media session, which Android only exposes with
        // notification access (the same grant Bellatrix's media widgets use).
        if (granted) {
            val sessions = appContext.getSystemService(MediaSessionManager::class.java)
            val main = Handler(Looper.getMainLooper())
            fun pick(): MediaController? {
                val all = runCatching { sessions.getActiveSessions(component) }.getOrNull().orEmpty()
                return all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
            }
            fun refresh() {
                val c = controller
                val metadata = c?.metadata
                val title =
                    metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                        ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
                val artist =
                    metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
                titleView.text =
                    when {
                        title != null && artist != null -> "$title — $artist"
                        title != null -> title
                        artist != null -> artist
                        else ->
                            c?.packageName?.let { pkg ->
                                runCatching {
                                    appContext.packageManager
                                        .getApplicationLabel(appContext.packageManager.getApplicationInfo(pkg, 0))
                                        .toString()
                                }.getOrNull()
                            } ?: activity.getString(R.string.midesk_cc_not_playing)
                    }
                playButton.text = if (c?.playbackState?.state == PlaybackState.STATE_PLAYING) "❚❚" else "▶"
            }
            val callback =
                object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        refresh()
                    }

                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        refresh()
                    }

                    override fun onSessionDestroyed() {
                        refresh()
                    }
                }
            fun bind() {
                val next = pick()
                if (next?.sessionToken == controller?.sessionToken) {
                    refresh()
                    return
                }
                controller?.unregisterCallback(callback)
                controller = next
                next?.registerCallback(callback, main)
                refresh()
            }
            val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { bind() }
            runCatching { sessions.addOnActiveSessionsChangedListener(sessionListener, component, main) }
            bind()
            cleanups.add {
                runCatching { sessions.removeOnActiveSessionsChangedListener(sessionListener) }
                runCatching { controller?.unregisterCallback(callback) }
            }
        } else {
            hintView.text = activity.getString(R.string.midesk_cc_media_access)
            hintView.visibility = View.VISIBLE
        }
        return card
    }

    private fun quickButton(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        label: String,
        onClick: () -> Unit,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(cardColor, px(18))
                setOnClickListener { onClick() }
            }
        card.addView(
            TextView(activity).apply {
                text = glyph
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
            },
            matchWrap,
        )
        card.addView(
            TextView(activity).apply {
                text = label
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                gravity = Gravity.CENTER
                includeFontPadding = false
            },
            matchWrap,
        )
        return card
    }

    private fun sliderCard(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        label: String,
        startValue: Int,
        maxValue: Int,
        onValue: (Int) -> Unit,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(cardColor, px(18))
                setPadding(px(12), px(8), px(12), px(8))
            }
        card.addView(
            TextView(activity).apply {
                text = "$glyph  $label"
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                includeFontPadding = false
            },
            matchWrap,
        )
        val bar =
            SeekBar(activity).apply {
                this.max = maxValue.coerceAtLeast(1)
                this.progress = startValue.coerceIn(0, maxValue)
                thumb.setTint(accent)
                progressDrawable.setTint(accent)
                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                            if (fromUser) onValue(value)
                        }

                        override fun onStartTrackingTouch(sb: SeekBar?) {}
                        override fun onStopTrackingTouch(sb: SeekBar?) {}
                    },
                )
            }
        card.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return card
    }

    private fun toggleRow(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        title: String,
        subtitle: String,
        onClick: (View) -> Unit,
    ): LinearLayout {
        val row =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(8), px(6), px(8), px(6))
            }
        val icon =
            TextView(activity).apply {
                text = glyph
                setTextColor(accent)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                background = rounded(0xF2FFFFFF.toInt(), px(15))
                layoutParams = LinearLayout.LayoutParams(px(30), px(30))
            }
        val text =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(10), 0, 0, 0)
            }
        val titleView =
            TextView(activity).apply {
                this.text = title
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                includeFontPadding = false
            }
        val subtitleView =
            TextView(activity).apply {
                this.text = subtitle
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                includeFontPadding = false
            }
        text.addView(titleView, matchWrap)
        text.addView(subtitleView, matchWrap)
        row.addView(icon, LinearLayout.LayoutParams(px(30), px(30)))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.tag = subtitleView
        row.setOnClickListener { onClick(it) }
        return row
    }

    private val matchWrap =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private val wrapWrap =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(1, 0x66FFFFFF)
        }

    private fun divider(activity: AppCompatActivity, px: (Int) -> Int): View =
        View(activity).apply {
            setBackgroundColor(0x1A000000)
            layoutParams =
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                    marginStart = px(42)
                    marginEnd = px(10)
                }
        }

    private fun brightnessOf(activity: AppCompatActivity): Int =
        runCatching { Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS) }
            .getOrDefault(128)

    private fun isDndOn(activity: AppCompatActivity): Boolean =
        runCatching { Settings.Global.getInt(activity.contentResolver, "zen_mode", 0) != 0 }
            .getOrDefault(false)

    private fun bluetoothOf(activity: AppCompatActivity): BluetoothAdapter? =
        runCatching { activity.getSystemService(BluetoothManager::class.java)?.adapter }.getOrNull()

    private fun dispatchMedia(activity: AppCompatActivity, code: Int) {
        val audio = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private var pendingShell: Runnable? = null

    private fun shellDebounced(activity: AppCompatActivity, cmd: String) {
        pendingShell?.let { handler.removeCallbacks(it) }
        val task = Runnable { shell(activity, cmd) }
        pendingShell = task
        handler.postDelayed(task, 120L)
    }

    private fun shell(activity: AppCompatActivity, cmd: String) {
        val bridge = (activity.applicationContext as? App)?.runtime?.adb ?: return
        bridge.runShell(activity, cmd) { }
    }
}
