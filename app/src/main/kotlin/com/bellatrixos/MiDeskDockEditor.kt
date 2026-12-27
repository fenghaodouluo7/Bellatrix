package com.bellatrixos

import android.app.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.bellatrixos.taskbar.TaskBarDB
import com.bellatrixos.taskbar.TaskBarItemPins
import com.bellatrixos.windows.icons.IconEngine
import com.bellatrixos.windows.installed_apps.AppsDatabase

/**
 * The Dock editor, styled like a macOS settings sheet: a rounded light panel with the
 * Dock's apps listed by icon and name, a blue tick for the ones shown, and Cancel /
 * Done at the bottom. Confirming keeps the Dock's existing order for the apps that
 * stay ticked and appends newly ticked ones; the change goes through [TaskBarDB.e],
 * so prefs, layout.toml and the visible Dock all update together.
 */
object MiDeskDockEditor {
    fun show(activity: MainActivity) {
        val adapter = activity.t0 ?: return
        val labelsByKey = LinkedHashMap<String, String>()

        fun add(key: String, label: String?) {
            if (key.isBlank()) return
            labelsByKey.putIfAbsent(
                key,
                label?.takeIf { it.isNotBlank() }
                    ?: MiDeskNames.label(activity, key)
                    ?: AppsDatabase.a(activity, key),
            )
        }

        // Every app in the Start Menu: Bellatrix windows, Android apps and Linux apps.
        activity.M0?.x?.forEach { item ->
            item.c()?.let { key -> add(key, item.b()) }
        }
        // Anything already pinned stays listed even if it is not in the Start Menu right now.
        adapter.D.forEach { item -> add(item.a(), null) }
        // The shell's own windows stay listable even if the Start Menu's list does not carry
        // one of them right now, so un-pinning Files or Settings can always be undone here.
        for (key in arrayOf("UIExplorer", "UISettings", "UITerminal", "UINotepad", "UIBrowser", "UIPhotos", "UIMusic", "UIVideo")) {
            add(key, null)
        }
        // Every launchable Android app, read straight from the package manager so the list is
        // complete even before the Start Menu has finished loading.
        runCatching {
            val pm = activity.packageManager
            val intent =
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0).sortedBy { it.loadLabel(pm).toString().lowercase() }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == activity.packageName) continue
                add(pkg, info.loadLabel(pm).toString())
            }
        }

        // Sort by label, except the currently pinned apps keep their own relative order first.
        val pinnedOrder = adapter.D.map { it.a() }
        val keys =
            pinnedOrder.filter { labelsByKey.containsKey(it) } +
                labelsByKey.keys.filter { it !in pinnedOrder }.sortedBy { labelsByKey[it]?.lowercase() ?: it.lowercase() }
        if (keys.isEmpty()) return
        val labels = keys.map { labelsByKey[it] ?: it }
        val pinned = adapter.D.map { it.a() }.toSet()
        val checked = BooleanArray(keys.size) { keys[it] in pinned }

        val density = activity.resources.displayMetrics.density
        val px = { dp: Int -> (dp * density).toInt() }
        val ink = 0xFF1D1D1F.toInt()
        val muted = 0xFF6E6E73.toInt()
        val accent = 0xFF0A84FF.toInt()

        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(18), px(16), px(18), px(14))
            background = GradientDrawable().apply {
                setColor(0xFFF5F5F7.toInt())
                cornerRadius = px(16).toFloat()
                setStroke(px(1), 0x1A000000)
            }
        }
        panel.addView(
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_dock_edit)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(ink)
                setTypeface(typeface, Typeface.BOLD)
            },
        )
        panel.addView(
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_dock_edit_hint)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(muted)
                setPadding(0, px(3), 0, px(8))
            },
        )

        val ticks = ArrayList<TextView>()
        fun paintTick(view: TextView, on: Boolean) {
            view.text = if (on) "✓" else ""
            view.setTextColor(0xFFFFFFFF.toInt())
            view.setBackgroundColor(0)
            view.background =
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    if (on) {
                        setColor(accent)
                    } else {
                        setColor(0x00000000)
                        setStroke(px(1).coerceAtLeast(1), 0xFFC7C7CC.toInt())
                    }
                }
        }

        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        for ((i, key) in keys.withIndex()) {
            val tick =
                TextView(activity).apply {
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    includeFontPadding = false
                }
            paintTick(tick, checked[i])
            val row =
                LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(px(6), px(8), px(6), px(8))
                    isClickable = true
                    setOnClickListener {
                        checked[i] = !checked[i]
                        paintTick(tick, checked[i])
                    }
                }
            val icon = ImageView(activity)
            row.addView(icon, LinearLayout.LayoutParams(px(26), px(26)))
            IconEngine.b(activity).c(
                key,
                object : IconEngine.Callback {
                    override fun i(bitmap: Bitmap?) {
                        if (bitmap != null) icon.setImageBitmap(bitmap)
                    }
                },
            )
            row.addView(
                TextView(activity).apply {
                    text = labels[i]
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(ink)
                    setPadding(px(10), 0, px(8), 0)
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
            )
            ticks.add(tick)
            row.addView(tick, LinearLayout.LayoutParams(px(22), px(22)))
            list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val scroll = ScrollView(activity).apply { isVerticalScrollBarEnabled = false }
        scroll.addView(list)
        panel.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                minOf(px(56) * keys.size, px(380)),
            ),
        )

        val buttons = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            setPadding(0, px(10), 0, 0)
        }
        var dialogRef: Dialog? = null
        val cancel =
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_btn_cancel)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(accent)
                setPadding(px(14), px(8), px(14), px(8))
                setOnClickListener { dialogRef?.dismiss() }
            }
        val done =
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_btn_done)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(px(18), px(8), px(18), px(8))
                background = GradientDrawable().apply {
                    setColor(accent)
                    cornerRadius = px(8).toFloat()
                }
            }
        buttons.addView(cancel)
        buttons.addView(done)
        panel.addView(buttons, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val dialog = Dialog(activity)
        dialogRef = dialog
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(panel)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(0))
            val screenW = activity.resources.displayMetrics.widthPixels
            setLayout((screenW * 0.42f).toInt().coerceAtLeast(px(320)), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        done.setOnClickListener {
            val result = ArrayList<String>()
            // Keep the current order for apps that stay on the Dock.
            for (item in adapter.D) {
                val key = item.a()
                val index = keys.indexOf(key)
                if (index >= 0 && checked[index] && key !in result) result.add(key)
            }
            // Append newly ticked apps in the list's order.
            for (index in keys.indices) {
                if (checked[index] && keys[index] !in result) result.add(keys[index])
            }
            val pins = result.mapIndexed { index, name -> TaskBarItemPins(name, index) }
            TaskBarDB.e(pins)
            MiDeskDockRecents.refresh()
            dialogRef?.dismiss()
        }
        dialog.show()
    }
}
