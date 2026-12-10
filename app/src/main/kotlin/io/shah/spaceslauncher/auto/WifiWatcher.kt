package io.shah.spaceslauncher.auto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build

/** Reports the Wi-Fi network's name while the launcher runs. Needs precise location; without it, reports nothing. */
object WifiWatcher {
    @Volatile private var started = false

    fun start(context: Context, onSsid: (String?) -> Unit) {
        if (started || context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        started = true
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val callback = if (Build.VERSION.SDK_INT >= 31) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) =
                    onSsid(clean((caps.transportInfo as? WifiInfo)?.ssid))
                override fun onLost(network: Network) = onSsid(null)
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                @Suppress("DEPRECATION")
                override fun onAvailable(network: Network) =
                    onSsid(clean(context.applicationContext.getSystemService(WifiManager::class.java).connectionInfo?.ssid))
                override fun onLost(network: Network) = onSsid(null)
            }
        }
        runCatching { cm.registerNetworkCallback(request, callback) }.onFailure { started = false }
    }

    /** The name without quotes; null when Android hides it. */
    fun clean(ssid: String?): String? = ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID && it != "<unknown ssid>" }
}
