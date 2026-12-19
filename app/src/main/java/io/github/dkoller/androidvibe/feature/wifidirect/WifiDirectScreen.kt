package io.github.dkoller.androidvibe.feature.wifidirect

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

private const val PORT = 8988

private val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    listOf(Manifest.permission.NEARBY_WIFI_DEVICES)
} else listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
private val grantedWhen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permissions else listOf(Manifest.permission.ACCESS_FINE_LOCATION)

@Composable
fun WifiDirectScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)) {
        ScreenColumn { Note("This phone doesn't support Wi-Fi Direct.") }
        return
    }
    RequirePermissions(permissions, "Finding nearby phones needs the nearby-devices permission.", grantedWhen = grantedWhen) {
        WifiDirectContent()
    }
}

/** One line in, one line out, then close. */
private fun exchange(socket: Socket, mine: String): String = socket.use { s ->
    s.soTimeout = 15_000
    s.getOutputStream().bufferedWriter().apply { write(mine + "\n"); flush() }
    s.getInputStream().bufferedReader().readLine() ?: "(nothing)"
}

@SuppressLint("MissingPermission")
@Composable
private fun WifiDirectContent() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager? }
    val channel = remember { manager?.initialize(context, Looper.getMainLooper(), null) }
    var peers by remember { mutableStateOf(emptyList<WifiP2pDevice>()) }
    var status by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf(emptyList<String>()) }
    val scope = rememberCoroutineScope()
    var socketJob by remember { mutableStateOf<Job?>(null) }
    val openSockets = remember { mutableListOf<java.io.Closeable>() }
    var formedGroup by remember { mutableStateOf(false) }
    val wifi = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager? }
    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager? }
    val wifiOn = rememberLive { wifi?.isWifiEnabled != false }
    // Before Android 13, finding peers needs location switched on, not only the permission.
    val locationOn = rememberLive {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || locationManager == null || LocationManagerCompat.isLocationEnabled(locationManager)
    }
    val mine = "Hello from ${Build.MANUFACTURER} ${Build.MODEL} 👋"

    if (manager == null || channel == null) {
        ScreenColumn { Note("Wi-Fi Direct isn't available right now.") }
        return
    }

    LifecycleStartEffect(manager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (intent.action) {
                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION ->
                        manager.requestPeers(channel) { list -> peers = list.deviceList.toList() }
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> manager.requestConnectionInfo(channel) { info ->
                        if (info == null || !info.groupFormed || socketJob?.isActive == true) return@requestConnectionInfo
                        formedGroup = true
                        status = if (info.isGroupOwner) "Connected (this phone hosts)" else "Connected"
                        socketJob = scope.launch(Dispatchers.IO) {
                            val reply = runCatching {
                                if (info.isGroupOwner) {
                                    // Listen only on the Wi-Fi Direct link, not on home/café Wi-Fi.
                                    ServerSocket(PORT, 1, info.groupOwnerAddress).also { synchronized(openSockets) { openSockets += it } }.use { server ->
                                        server.soTimeout = 30_000
                                        exchange(server.accept(), mine)
                                    }
                                } else {
                                    val socket = Socket().also { synchronized(openSockets) { openSockets += it } }
                                    socket.connect(InetSocketAddress(info.groupOwnerAddress, PORT), 15_000)
                                    exchange(socket, mine)
                                }
                            }.getOrElse { "Exchange failed: ${it.message}" }
                            messages = listOf("Other phone: $reply") + messages
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        // Leaving the screen or the app: close sockets, stop searching, and end only a group this screen made.
        onStopOrDispose {
            context.unregisterReceiver(receiver)
            socketJob?.cancel()
            synchronized(openSockets) { openSockets.forEach { runCatching { it.close() } }; openSockets.clear() }
            manager.stopPeerDiscovery(channel, null)
            if (formedGroup) manager.removeGroup(channel, null)
            formedGroup = false
            peers = emptyList()
        }
    }

    DisposableEffect(channel) {
        onDispose { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) channel.close() }
    }

    val listener = { done: String ->
        object : WifiP2pManager.ActionListener {
            override fun onSuccess() { status = done }
            override fun onFailure(reason: Int) {
                status = when (reason) {
                    WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct not supported"
                    WifiP2pManager.BUSY -> "Busy, try again"
                    else -> "Failed, try again"
                }
            }
        }
    }

    ScreenColumn {
        Note("Needs AndroidVibe on two phones, both on this screen with Wi-Fi on. Tap Search on both, then tap the other phone on one of them and accept the prompt. They swap a hello message directly, without a router or internet.")
        when {
            !wifiOn -> Note("Wi-Fi is off. Turn it on to find nearby phones.")
            !locationOn -> {
                Note("Location must be switched on to find nearby phones on this Android version.")
                OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Open location settings") }
            }
            else -> Button(onClick = { manager.discoverPeers(channel, listener("Searching… keep this screen open")) }) { Text("Search") }
        }
        status?.let { Note(it) }
        SectionTitle("Nearby (${peers.size})")
        peers.forEach { p ->
            OutlinedButton(onClick = {
                val config = WifiP2pConfig().apply { deviceAddress = p.deviceAddress; @Suppress("DEPRECATION") run { wps.setup = WpsInfo.PBC } }
                manager.connect(channel, config, listener("Connecting… accept on the other phone"))
            }) { Text(p.deviceName.ifBlank { p.deviceAddress }) }
        }
        if (messages.isNotEmpty()) SectionTitle("Messages")
        messages.forEach { Text(it) }
    }
}
