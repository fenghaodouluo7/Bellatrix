package com.bellatrixos

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bellatrixos.adb.AdbBridge
import com.bellatrixos.widgets.runtime.MediaListener

/**
 * The MiDesk control centre, laid out after the macOS / iOS control centre in the
 * reference: a column of glass pill toggles (Wi-Fi, Bluetooth, Focus) beside a
 * media card, round quick-action buttons with a Focus-style pill, then the
 * brightness and volume cards with icons at both ends of each slider.
 *
 * Toggles that ordinary apps cannot flip (Wi-Fi, Bluetooth, Do Not Disturb,
 * brightness, screenshots) run as the shell through Shizuku; volume and media
 * keys use the standard Android APIs.
 */
object MiDeskControlCenter {
    private val handler = Handler(Looper.getMainLooper())
    private var popup: PopupWindow? = null

    private val ink = 0xFF1D1D1F.toInt()
    private val muted = 0xB36E6E73.toInt()
    // Liquid-glass look: translucent white cards with a light inner stroke.
    private val cardColor = 0x99FFFFFF.toInt()
    private val accent = 0xFF0A84FF.toInt()
    private val iconOff = 0xFF8E8E93.toInt()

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
                background = panelBg(px(26))
            }

        val cleanups = ArrayList<() -> Unit>()
        val top = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pillGap = px(5)
        val column = column(activity, px, cleanups)
        val colHeight = px(44) * 3 + pillGap * 2
        top.addView(
            column,
            LinearLayout.LayoutParams(0, colHeight, 1f).apply { marginEnd = px(6) },
        )
        top.addView(
            mediaCard(activity, px, cleanups, colHeight),
            LinearLayout.LayoutParams(0, colHeight, 1f).apply { marginStart = px(6) },
        )
        panel.addView(top, matchWrap)

        val quick = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(2), px(8), px(2), 0)
        }
        quick.addView(
            roundButton(activity, px, "⌗", activity.getString(R.string.midesk_cc_screenshot)) {
                shell(activity, "input keyevent 120")
            },
            LinearLayout.LayoutParams(0, px(62), 1f).apply { marginEnd = px(4) },
        )
        quick.addView(
            roundButton(activity, px, "⚿", activity.getString(R.string.midesk_cc_lock)) {
                shell(activity, "input keyevent KEYCODE_SLEEP")
            },
            LinearLayout.LayoutParams(0, px(62), 1f).apply { marginStart = px(4); marginEnd = px(4) },
        )
        quick.addView(
            pillButton(activity, px, "☀", activity.getString(R.string.midesk_cc_display)) {
                runCatching {
                    activity.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            LinearLayout.LayoutParams(0, px(62), 1f).apply { marginStart = px(4); marginEnd = px(4) },
        )
        quick.addView(
            roundButton(activity, px, "▤", activity.getString(R.string.midesk_cc_mission)) {
                popup?.dismiss()
                MiDeskMissionControl.toggle(activity)
            },
            LinearLayout.LayoutParams(0, px(62), 1f).apply { marginStart = px(4) },
        )
        panel.addView(quick, matchWrap)

        panel.addView(
            sliderCard(
                activity,
                px,
                "☀",
                activity.getString(R.string.midesk_cc_display),
                brightnessOf(activity),
                255,
                "☀",
                "☀",
            ) { value ->
                shellDebounced(
                    activity,
                    "settings put system screen_brightness_mode 0; settings put system screen_brightness $value",
                )
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8) },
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
                "♪",
                "♫",
            ) { value -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) },
        )

        val window =
            PopupWindow(panel, px(368), ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
                elevation = px(10).toFloat()
                isOutsideTouchable = true
                setOnDismissListener {
                    cleanups.forEach { runCatching { it() } }
                    popup = null
                }
            }
        window.showAsDropDown(anchor, -(px(368) - anchor.width) / 2, px(4))
        popup = window
    }

    /** Wi-Fi / Bluetooth / Focus: a column of glass pills with a coloured round icon. */
    private fun column(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        cleanups: MutableList<() -> Unit>,
    ): LinearLayout {
        val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val appContext = activity.applicationContext
        val on = activity.getString(R.string.midesk_cc_on)
        val off = activity.getString(R.string.midesk_cc_off)
        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiSub = {
            if (!wifiManager.isWifiEnabled) {
                off
            } else {
                val ssid =
                    runCatching { wifiManager.connectionInfo?.ssid }.getOrNull()
                        ?.trim('"')
                        ?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
                ssid ?: on
            }
        }
        val wifiRow = togglePill(activity, px, "", activity.getString(R.string.midesk_cc_wifi), wifiSub(), WifiFanDrawable()) {
            val enable = !wifiManager.isWifiEnabled
            shell(activity, "svc wifi ${if (enable) "enable" else "disable"}")
            handler.postDelayed({ (it.tag as? TextView)?.text = wifiSub() }, 900L)
        }
        col.addView(wifiRow, pillLp(px(5), 0))
        col.addView(spacer(activity, px), LinearLayout.LayoutParams(1, px(5)))

        val btSub = { if (bluetoothOf(activity)?.isEnabled == true) on else off }
        val btRow = togglePill(activity, px, "✳", activity.getString(R.string.midesk_cc_bluetooth), btSub()) {
            val enable = bluetoothOf(activity)?.isEnabled != true
            // Android 13+ blocks apps from flipping Bluetooth; the shell (Shizuku) may.
            shell(activity, "svc bluetooth ${if (enable) "enable" else "disable"}")
            handler.postDelayed({ (it.tag as? TextView)?.text = btSub() }, 1200L)
        }
        col.addView(btRow, pillLp(0, 0))
        col.addView(spacer(activity, px), LinearLayout.LayoutParams(1, px(5)))

        val focusRow = togglePill(activity, px, "☾", activity.getString(R.string.midesk_cc_focus), if (isDndOn(activity)) on else off) {
            val next = !isDndOn(activity)
            shell(activity, "settings put global zen_mode ${if (next) 1 else 0}")
            (it.tag as? TextView)?.text = if (next) on else off
            handler.postDelayed({ (it.tag as? TextView)?.text = if (isDndOn(activity)) on else off }, 700L)
        }
        col.addView(focusRow, pillLp(0, 0))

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
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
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
        return col
    }

    private fun pillLp(top: Int, bottom: Int) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = top
            bottomMargin = bottom
        }

    private fun spacer(activity: AppCompatActivity, px: (Int) -> Int): View =
        View(activity).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(1)).apply {} }

    /** One glass pill: round coloured icon, title and a muted subtitle (state / SSID). */
    private fun togglePill(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        title: String,
        subtitle: String,
        iconDrawable: Drawable? = null,
        onClick: (View) -> Unit,
    ): LinearLayout {
        val row =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(cardColor, px(22))
                setPadding(px(4), px(4), px(8), px(4))
            }
        val icon =
            FrameLayout(activity).apply {
                background =
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        colors = intArrayOf(0xFFA8D4FF.toInt(), 0xFF2F8EFF.toInt(), 0xFF0A5FCF.toInt())
                        gradientType = GradientDrawable.RADIAL_GRADIENT
                        gradientRadius = px(30).toFloat()
                        setStroke(2, 0xB3FFFFFF.toInt())
                    }
                layoutParams = LinearLayout.LayoutParams(px(36), px(36))
            }
        if (iconDrawable != null) {
            icon.addView(
                ImageView(activity).apply {
                    setImageDrawable(iconDrawable)
                    layoutParams = FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER)
                },
            )
        } else {
            icon.addView(
                TextView(activity).apply {
                    text = glyph
                    setTextColor(0xFFFFFFFF.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    gravity = Gravity.CENTER
                },
                FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT),
            )
        }
        val text =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(8), 0, 0, 0)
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
        row.addView(icon)
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.tag = subtitleView
        row.setOnClickListener { onClick(it) }
        return row
    }

    /** The media card: album-art tile, now-playing line and the three transport buttons. */
    private fun mediaCard(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        cleanups: MutableList<() -> Unit>,
        height: Int,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(cardColor, px(22))
                setPadding(px(10), px(10), px(10), px(6))
                minimumHeight = height
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
            }
        val album =
            TextView(activity).apply {
                text = "♪"
                setTextColor(0xFF0A84FF.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                gravity = Gravity.CENTER
                background =
                    GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(0x662F9BFF.toInt(), 0x2E0A6FE0.toInt()),
                    ).apply {
                        cornerRadius = px(10).toFloat()
                        setStroke(px(1), 0x99FFFFFF.toInt())
                    }
            }
        card.addView(album, LinearLayout.LayoutParams(px(40), px(40)))
        val titleView =
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_cc_not_playing)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.START
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, px(6), 0, 0)
            }
        card.addView(titleView, matchWrap)
        val hintView =
            TextView(activity).apply {
                text = ""
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                gravity = Gravity.START
                includeFontPadding = false
                visibility = View.GONE
            }
        card.addView(hintView, matchWrap)
        card.addView(View(activity), LinearLayout.LayoutParams(1, 0, 1f))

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
            setPadding(0, px(4), 0, 0)
        }
        val buttons = ArrayList<TextView>()
        for ((glyph, code) in listOf("◀◀" to KeyEvent.KEYCODE_MEDIA_PREVIOUS, "▶" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "▶▶" to KeyEvent.KEYCODE_MEDIA_NEXT)) {
            val button =
                TextView(activity).apply {
                    text = glyph
                    setTextColor(ink)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    includeFontPadding = false
                    setPadding(px(2), px(2), px(2), px(2))
                    setOnClickListener { transport(code) }
                }
            buttons.add(button)
            row.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        val playButton = buttons[1]
        card.addView(row, matchWrap)
        val openMedia = View.OnClickListener { if (!granted) openAccessSettings() else openPlayingApp() }
        card.setOnClickListener(openMedia)
        titleView.setOnClickListener(openMedia)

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

    /** A round quick-action button with its label below (screenshot, lock). */
    private fun roundButton(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        label: String,
        onClick: () -> Unit,
    ): LinearLayout {
        val cell =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener { onClick() }
            }
        val circle =
            TextView(activity).apply {
                text = glyph
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                gravity = Gravity.CENTER
                background = rounded(cardColor, px(22))
            }
        cell.addView(circle, LinearLayout.LayoutParams(px(46), px(46)))
        cell.addView(
            TextView(activity).apply {
                text = label
                setTextColor(0xE61D1D1F.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                gravity = Gravity.CENTER
                includeFontPadding = false
                setShadowLayer(3f, 0f, 0f, 0xCCFFFFFF.toInt())
                setPadding(0, px(3), 0, 0)
            },
            wrapWrap,
        )
        return cell
    }

    /** A glass pill quick action with a round glyph (Display). */
    private fun pillButton(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        label: String,
        onClick: () -> Unit,
    ): LinearLayout {
        val pill =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = rounded(cardColor, px(24))
                setOnClickListener { onClick() }
            }
        pill.addView(
            TextView(activity).apply {
                text = glyph
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(px(34), px(34)),
        )
        pill.addView(
            TextView(activity).apply {
                text = label
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                setPadding(px(6), 0, px(4), 0)
            },
            wrapWrap,
        )
        return pill
    }

    private fun sliderCard(
        activity: AppCompatActivity,
        px: (Int) -> Int,
        glyph: String,
        label: String,
        startValue: Int,
        maxValue: Int,
        lowGlyph: String,
        highGlyph: String,
        onValue: (Int) -> Unit,
    ): LinearLayout {
        val card =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(cardColor, px(22))
                setPadding(px(12), px(10), px(12), px(8))
            }
        card.addView(
            TextView(activity).apply {
                text = "$glyph  $label"
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                includeFontPadding = false
            },
            matchWrap,
        )
        val sliderRow =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, px(4), 0, 0)
            }
        sliderRow.addView(
            TextView(activity).apply {
                text = lowGlyph
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
            },
            wrapWrap,
        )
        val bar =
            SeekBar(activity).apply {
                this.max = maxValue.coerceAtLeast(1)
                this.progress = startValue.coerceIn(0, maxValue)
                progressTintList = ColorStateList.valueOf(accent)
                progressBackgroundTintList = ColorStateList.valueOf(0x4DFFFFFF)
                thumbTintList = ColorStateList.valueOf(0xFFFFFFFF.toInt())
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
        sliderRow.addView(bar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        sliderRow.addView(
            TextView(activity).apply {
                text = highGlyph
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
            },
            wrapWrap,
        )
        card.addView(sliderRow, matchWrap)
        return card
    }

    private val matchWrap =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private val wrapWrap =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    /** Liquid-glass surface: a translucent gradient fill, a bright rim, top sheen and a soft bottom shade. */
    private fun rounded(color: Int, radius: Int): Drawable {
        val fill =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x8CFFFFFF.toInt(), 0x38FFFFFF.toInt()),
            ).apply {
                cornerRadius = radius.toFloat()
                setStroke(2, 0xD9FFFFFF.toInt())
            }
        val gloss =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x5CFFFFFF, 0x00FFFFFF),
            ).apply {
                cornerRadius = radius.toFloat()
            }
        val shade =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x00000000, 0x1A000000),
            ).apply {
                cornerRadius = radius.toFloat()
            }
        return LayerDrawable(arrayOf(fill, gloss, shade)).apply {
            setLayerInset(1, 3, 3, 3, 3)
            setLayerInset(2, 3, 3, 3, 3)
        }
    }

    /** The panel itself: a clearer glass sheet with a bright rim, top sheen and a soft shadow underneath. */
    private fun panelBg(radius: Int): Drawable {
        val fill =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x70FFFFFF.toInt(), 0x24FFFFFF.toInt()),
            ).apply {
                cornerRadius = radius.toFloat()
                setStroke(3, 0xCCFFFFFF.toInt())
            }
        val gloss =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x66FFFFFF, 0x00FFFFFF),
            ).apply {
                cornerRadius = radius.toFloat()
            }
        val shade =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x00000000, 0x24000000),
            ).apply {
                cornerRadius = radius.toFloat()
            }
        return LayerDrawable(arrayOf(fill, gloss, shade)).apply {
            setLayerInset(1, 3, 3, 3, 3)
            setLayerInset(2, 3, 3, 3, 3)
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
