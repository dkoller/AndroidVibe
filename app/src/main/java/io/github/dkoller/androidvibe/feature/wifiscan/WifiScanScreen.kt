package io.github.dkoller.androidvibe.feature.wifiscan

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.feature.wifi.wifiBand
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive

private class Network(val name: String, val details: String, val level: Int)

@Composable
fun WifiScanScreen() = RequirePermissions(
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
    "Android only lets apps see nearby Wi-Fi networks with precise location permission.",
    grantedWhen = listOf(Manifest.permission.ACCESS_FINE_LOCATION),
) { WifiScanContent() }

@SuppressLint("MissingPermission")
@Composable
private fun WifiScanContent() {
    val context = LocalContext.current
    val wifi = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager }
    val locationOn = rememberLive { LocationManagerCompat.isLocationEnabled(locationManager) }
    val wifiOn = rememberLive { wifi.isWifiEnabled }
    var networks by remember { mutableStateOf(emptyList<Network>()) }
    var status by remember { mutableStateOf<String?>(null) }

    fun read() {
        networks = wifi.scanResults.map { r ->
            @Suppress("DEPRECATION") val ssid = r.SSID
            val secure = listOf("WPA3", "WPA2", "WPA", "WEP").firstOrNull { r.capabilities.contains(it) } ?: "open"
            Network(
                ssid.ifBlank { "(hidden)" },
                "${r.level} dBm · ${wifiBand(r.frequency)} ch ${wifiChannel(r.frequency) ?: "?"} · $secure",
                r.level,
            )
        }.sortedByDescending { it.level }
    }

    LifecycleStartEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                status = if (intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)) null else "Android limited the scan; showing older results."
                read()
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        read()
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }

    ScreenColumn {
        when {
            !wifiOn -> Note("Wi-Fi is off. Turn it on to see networks.")
            !locationOn -> {
                Note("Location must be switched on for Wi-Fi scans.")
                OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Open location settings") }
            }
            else -> {
                @Suppress("DEPRECATION")
                Button(onClick = { status = if (wifi.startScan()) "Scanning…" else "Android allows only 4 scans per 2 minutes; try again soon." }) { Text("Scan now") }
                status?.let { Note(it) }
            }
        }
        SectionTitle("Networks (${networks.size})")
        networks.forEach { Text("${it.name}\n${it.details}") }
    }
}
