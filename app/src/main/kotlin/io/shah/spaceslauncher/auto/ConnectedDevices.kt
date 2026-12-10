package io.shah.spaceslauncher.auto

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Bluetooth devices connected right now (by address), kept across process restarts. */
class ConnectedDevices(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("auto", Context.MODE_PRIVATE)
    private val lock = Any()

    fun all(): Set<String> = prefs.getStringSet(KEY, emptySet()).orEmpty().toSet()
    fun add(address: String) = synchronized(lock) { prefs.edit().putStringSet(KEY, all() + address).apply() }
    fun remove(address: String) = synchronized(lock) { prefs.edit().putStringSet(KEY, all() - address).apply() }
    fun clear() = synchronized(lock) { prefs.edit().remove(KEY).apply() }

    private fun allowed() = Build.VERSION.SDK_INT < 31 ||
        app.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    /**
     * Ask the phone which audio devices (car, earbuds) are connected now, after boot or when a Bluetooth rule is added.
     * Without "Nearby devices", connections can't be seen, so nothing counts as connected.
     */
    @android.annotation.SuppressLint("MissingPermission")
    suspend fun refresh() {
        if (!allowed()) { clear(); return }
        val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        val found = mutableSetOf<String>()
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            withTimeoutOrNull(3_000) {
                suspendCancellableCoroutine { cont ->
                    val ok = runCatching {
                        adapter.getProfileProxy(app, object : BluetoothProfile.ServiceListener {
                            override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                                runCatching { proxy.connectedDevices.mapTo(found) { it.address } }
                                adapter.closeProfileProxy(p, proxy)
                                if (cont.isActive) cont.resume(Unit)
                            }
                            override fun onServiceDisconnected(p: Int) {}
                        }, profile)
                    }.getOrDefault(false)
                    if (!ok && cont.isActive) cont.resume(Unit)
                }
            }
        }
        synchronized(lock) { prefs.edit().putStringSet(KEY, found).apply() }
    }

    private companion object { const val KEY = "bluetooth" }
}
