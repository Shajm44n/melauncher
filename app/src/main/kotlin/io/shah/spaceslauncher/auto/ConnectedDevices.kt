package io.shah.spaceslauncher.auto

import android.content.Context

/** Bluetooth devices connected right now (by address), kept across process restarts. */
class ConnectedDevices(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("auto", Context.MODE_PRIVATE)

    fun all(): Set<String> = prefs.getStringSet(KEY, emptySet()).orEmpty().toSet()
    fun add(address: String) = prefs.edit().putStringSet(KEY, all() + address).apply()
    fun remove(address: String) = prefs.edit().putStringSet(KEY, all() - address).apply()
    fun clear() = prefs.edit().remove(KEY).apply()

    private companion object { const val KEY = "bluetooth" }
}
