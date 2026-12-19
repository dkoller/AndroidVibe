package io.github.dkoller.androidvibe.feature.bleheart

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Build
import android.os.ParcelUuid
import android.provider.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.UUID

private val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
private val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
private val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

private val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
} else listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
private val grantedWhen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permissions else listOf(Manifest.permission.ACCESS_FINE_LOCATION)

@Composable
fun BleHeartScreen() {
    val context = LocalContext.current
    val adapter = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager?)?.adapter }
    if (adapter == null) { ScreenColumn { Note("This phone has no Bluetooth.") }; return }
    RequirePermissions(permissions, "Connecting to a heart rate sensor needs the Bluetooth permission.", grantedWhen = grantedWhen) {
        BleHeartContent()
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun BleHeartContent() {
    val context = LocalContext.current
    val adapter = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter }
    val enabled = rememberLive { adapter.isEnabled }
    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager? }
    // Before Android 12, Bluetooth scans find nothing unless location is switched on.
    val locationOn = rememberLive {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || locationManager == null || LocationManagerCompat.isLocationEnabled(locationManager)
    }
    var found by remember { mutableStateOf(emptyList<BluetoothDevice>()) }
    var scanning by remember { mutableStateOf(false) }
    var gatt by remember { mutableStateOf<BluetoothGatt?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var bpm by remember { mutableStateOf<Int?>(null) }

    val scanCallback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (found.none { it.address == result.device.address }) found = found + result.device
            }
            override fun onScanFailed(errorCode: Int) { status = "Scan failed ($errorCode)"; scanning = false }
        }
    }
    DisposableEffect(scanning, enabled, locationOn) {
        val scanner = if (enabled && locationOn) adapter.bluetoothLeScanner else null
        if (scanning && scanner != null) {
            val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(HEART_RATE_SERVICE)).build()
            runCatching { scanner.startScan(listOf(filter), ScanSettings.Builder().build(), scanCallback) }
                .onFailure { status = it.message; scanning = false }
        }
        onDispose { if (scanner != null) runCatching { scanner.stopScan(scanCallback) } }
    }
    // Leaving the screen or the app ends the scan and frees the sensor for other apps (watch, Strava…).
    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            scanning = false
            gatt?.close()
            gatt = null
            bpm = null
        }
    }

    val gattCallback = remember {
        object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, s: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) { status = "Connected, looking for heart rate…"; g.discoverServices() }
                else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    status = if (s == BluetoothGatt.GATT_SUCCESS) "Disconnected" else "Connection failed ($s), try again"
                    bpm = null
                    g.close()
                    if (gatt == g) gatt = null
                }
            }
            override fun onServicesDiscovered(g: BluetoothGatt, s: Int) {
                val ch = g.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT)
                if (ch == null) { status = "This device has no heart rate service"; return }
                g.setCharacteristicNotification(ch, true)
                val descriptor = ch.getDescriptor(CCCD) ?: return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    g.writeDescriptor(descriptor)
                }
                status = "Receiving"
            }
            override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray) {
                parseHeartRate(value)?.let { bpm = it }
            }
            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    parseHeartRate(ch.value ?: return)?.let { bpm = it }
                }
            }
        }
    }

    ScreenColumn {
        if (!enabled) { Note("Bluetooth is off. Turn it on to connect."); return@ScreenColumn }
        Note("Works with Bluetooth chest straps and watches that broadcast heart rate (Polar, Garmin \"broadcast HR\", Wahoo, many fitness bands). Wear OS watches usually don't broadcast it.")
        val connected = gatt
        if (connected == null && !locationOn) {
            Note("Location must be switched on to find sensors on this Android version.")
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Open location settings") }
        } else if (connected == null) {
            Button(onClick = { found = emptyList(); scanning = !scanning }) { Text(if (scanning) "Stop search" else "Search") }
            SectionTitle("Heart rate sensors (${found.size})")
            found.forEach { device ->
                OutlinedButton(onClick = {
                    scanning = false
                    status = "Connecting…"
                    gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
                }) { Text(runCatching { device.name }.getOrNull() ?: device.address) }
            }
        } else {
            Text(bpm?.let { "❤️ $it bpm" } ?: "—", style = MaterialTheme.typography.displaySmall)
            OutlinedButton(onClick = { connected.close(); gatt = null; bpm = null; status = null }) { Text("Disconnect") }
        }
        status?.let { Note(it) }
    }
}
