package io.github.dkoller.androidvibe.feature.wifi

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive
import io.github.dkoller.androidvibe.lab.rememberPermissionState
import java.net.Inet4Address

private fun standardName(standard: Int) = when (standard) {
    4 -> "Wi-Fi 4 (n)"
    5 -> "Wi-Fi 5 (ac)"
    6 -> "Wi-Fi 6 (ax)"
    7 -> "WiGig (ad)"
    8 -> "Wi-Fi 7 (be)"
    1 -> "legacy (a/b/g)"
    else -> "unknown"
}

private class WifiEvents(
    val onCaps: (NetworkCapabilities) -> Unit,
    val onLink: (LinkProperties) -> Unit,
    val onGone: () -> Unit,
)

@RequiresApi(Build.VERSION_CODES.S)
private class LocationInfoCallback(private val e: WifiEvents) :
    ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = e.onCaps(caps)
    override fun onLinkPropertiesChanged(network: Network, link: LinkProperties) = e.onLink(link)
    override fun onLost(network: Network) = e.onGone()
}

private class PlainCallback(private val e: WifiEvents) : ConnectivityManager.NetworkCallback() {
    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = e.onCaps(caps)
    override fun onLinkPropertiesChanged(network: Network, link: LinkProperties) = e.onLink(link)
    override fun onLost(network: Network) = e.onGone()
}

@Composable
fun WifiScreen() {
    val context = LocalContext.current
    val connectivity = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val wifiManager = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager? }
    val location = rememberPermissionState(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        grantedWhen = listOf(Manifest.permission.ACCESS_FINE_LOCATION),
    )
    val wifiOn = rememberLive { wifiManager?.isWifiEnabled == true }
    var info by remember { mutableStateOf<WifiInfo?>(null) }
    var ip by remember { mutableStateOf<String?>(null) }
    var connected by remember { mutableStateOf(false) }

    LifecycleStartEffect(location.granted) {
        val events = WifiEvents(
            onCaps = { caps ->
                connected = true
                // WifiInfo is only a TransportInfo from Android 12.
                info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    caps.transportInfo as? WifiInfo
                } else {
                    @Suppress("DEPRECATION")
                    wifiManager?.connectionInfo
                }
            },
            onLink = { link ->
                ip = link.linkAddresses.map { it.address }.filterIsInstance<Inet4Address>().firstOrNull()?.hostAddress
            },
            onGone = {
                connected = false
                info = null
                ip = null
            },
        )
        // Android 12+ hides Wi-Fi details unless the callback asks for location info.
        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationInfoCallback(events) else PlainCallback(events)
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        connectivity.registerNetworkCallback(request, callback)
        onStopOrDispose { connectivity.unregisterNetworkCallback(callback) }
    }

    ScreenColumn {
        ValueRow("Wi-Fi", if (wifiOn) "on" else "off")
        val i = info
        if (!connected || i == null) {
            Note("Not connected to a Wi-Fi network.")
        } else {
            val ssid = i.ssid?.removeSurrounding("\"")
            val hidden = ssid == null || ssid.startsWith("<")
            ValueRow("Network", if (hidden) "hidden (needs location permission)" else ssid!!)
            val bars = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifiManager != null) {
                "${wifiManager.calculateSignalLevel(i.rssi)}/${wifiManager.maxSignalLevel}"
            } else {
                @Suppress("DEPRECATION")
                "${WifiManager.calculateSignalLevel(i.rssi, 5)}/4"
            }
            ValueRow("Signal", "${i.rssi} dBm · $bars bars")
            ValueRow("Link speed", "${i.linkSpeed} Mbps")
            ValueRow("Band", "${wifiBand(i.frequency)} (${i.frequency} MHz)")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ValueRow("Standard", standardName(i.wifiStandard))
            ValueRow("IP address", ip ?: "unknown")
        }
        if (!location.granted) {
            Note("Android only reveals the network name to apps with location permission.")
            OutlinedButton(onClick = location.ask) { Text("Allow location") }
        }
    }
}
