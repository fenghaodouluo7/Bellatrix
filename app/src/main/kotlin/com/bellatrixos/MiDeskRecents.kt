package com.bellatrixos

import android.content.Context

/**
 * The most recently opened app keys, for the Dock's recent-apps section right
 * of the divider. Keys are taskbar keys (UIExplorer, a package name, ...), kept
 * most-recent-first and persisted so the section survives a restart.
 */
object MiDeskRecents {
    private const val PREFS = "MiDeskRecents"
    private const val KEY = "keys"
    private const val MAX = 5

    private var loaded = false
    private val list = ArrayList<String>()

    /** Called on the main thread whenever the list changes. */
    @Volatile
    var listener: (() -> Unit)? = null

    private fun load(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.getSharedPreferences(PREFS, 0).getString(KEY, "").orEmpty()
        if (saved.isNotEmpty()) {
            list.addAll(saved.split('\n').filter { it.isNotBlank() })
        }
    }

    fun keys(context: Context): List<String> {
        load(context)
        return list.toList()
    }

    fun record(
        context: Context,
        key: String,
    ) {
        if (key.isBlank()) return
        load(context)
        list.remove(key)
        list.add(0, key)
        while (list.size > MAX) list.removeAt(list.size - 1)
        save(context)
        listener?.invoke()
    }

    fun remove(
        context: Context,
        key: String,
    ) {
        load(context)
        if (!list.remove(key)) return
        save(context)
        listener?.invoke()
    }

    private fun save(context: Context) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, list.joinToString("\n")).apply()
    }
}
