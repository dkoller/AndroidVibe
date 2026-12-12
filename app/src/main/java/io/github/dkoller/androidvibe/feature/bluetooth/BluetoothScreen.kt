package io.github.dkoller.androidvibe.feature.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import kotlinx.coroutines.delay

private const val SCAN_MS = 20_000L

private val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
} else {
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION) // older Android: location
}
private val grantedWhen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permissions else listOf(Manifest.permission.ACCESS_FINE_LOCATION)

@Composable
fun BluetoothScreen() {
    val context = LocalContext.current
    val adapter = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager?)?.adapter }
    if (adapter == null) {
        ScreenColumn { Note("This phone has no Bluetooth.") }
        return
    }
    RequirePermissions(permissions, "Finding nearby devices needs the Bluetooth permission.", grantedWhen = grantedWhen) {
        BluetoothContent()
    }
}

@SuppressLint("MissingPermission") // RequirePermissions
@Composable
private fun BluetoothContent() {
    val context = LocalContext.current
    val adapter = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter }
    val enabled = rememberLive { adapter.isEnabled }
    var scanning by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(emptyList<NearbyDevice>()) }
    var error by remember { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { scanning = false } // stop scanning in the background
    }

    val callback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = try { result.device.name } catch (_: SecurityException) { null }
                devices = upsertDevice(devices, NearbyDevice(result.device.address, name, result.rssi))
            }
            override fun onScanFailed(errorCode: Int) {
                error = "Scan failed (code $errorCode)"
                scanning = false
            }
        }
    }
    DisposableEffect(scanning, enabled) {
        val scanner = if (enabled) adapter.bluetoothLeScanner else null
        if (scanning && scanner != null) {
            error = null
            runCatching { scanner.startScan(callback) }.onFailure { error = it.message; scanning = false }
        }
        onDispose { if (scanner != null) runCatching { scanner.stopScan(callback) } }
    }
    LaunchedEffect(scanning) {
        if (scanning) {
            delay(SCAN_MS)
            scanning = false
        }
    }

    ScreenColumn {
        if (!enabled) {
            Note("Bluetooth is turned off.")
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) { Text("Open Bluetooth settings") }
            return@ScreenColumn
        }
        Button(onClick = { if (!scanning) devices = emptyList(); scanning = !scanning }) {
            Text(if (scanning) "Stop scan" else "Scan for 20 s")
        }
        error?.let { Note(it) }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Note("On this Android version, location must be switched on to find devices.")
        SectionTitle("Nearby (${devices.size})")
        if (devices.isEmpty()) Note(if (scanning) "Searching…" else "Tap Scan. Headphones, watches and many gadgets show up.")
        devices.forEach { Text("${it.name ?: "unnamed"} · ${it.rssi} dBm\n${it.address}") }
        val paired = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        SectionTitle("Paired (${paired.size})")
        paired.forEach { Text(runCatching { it.name }.getOrNull() ?: it.address) }
    }
}
