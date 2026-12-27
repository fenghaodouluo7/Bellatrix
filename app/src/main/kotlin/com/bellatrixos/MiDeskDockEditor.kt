package com.bellatrixos

import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.bellatrixos.taskbar.TaskBarDB
import com.bellatrixos.taskbar.TaskBarItemPins
import com.bellatrixos.windows.installed_apps.AppsDatabase

/**
 * The Dock editor: a checklist of every app the launcher knows, with the Dock's
 * current apps checked. Confirming keeps the Dock's existing order for the apps
 * that stay checked and appends newly checked ones; the change goes through
 * [TaskBarDB.e], so prefs, layout.toml and the visible Dock all update together.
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
        val labels = keys.map { labelsByKey[it] ?: it }.toTypedArray()
        val pinned = adapter.D.map { it.a() }.toSet()
        val checked = BooleanArray(keys.size) { keys[it] in pinned }

        AlertDialog.Builder(activity)
            .setTitle(R.string.midesk_dock_edit)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val result = ArrayList<String>()
                // Keep the current order for apps that stay on the Dock.
                for (item in adapter.D) {
                    val key = item.a()
                    val index = keys.indexOf(key)
                    if (index >= 0 && checked[index] && key !in result) result.add(key)
                }
                // Append newly checked apps in the list's order.
                for (index in keys.indices) {
                    if (checked[index] && keys[index] !in result) result.add(keys[index])
                }
                val pins = result.mapIndexed { index, name -> TaskBarItemPins(name, index) }
                TaskBarDB.e(pins)
                MiDeskDockRecents.refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
