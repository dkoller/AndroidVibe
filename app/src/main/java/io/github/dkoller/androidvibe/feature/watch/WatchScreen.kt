package io.github.dkoller.androidvibe.feature.watch

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow

@Composable
fun WatchScreen() {
    val context = LocalContext.current
    val playServices = remember { GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS }
    var nodes by remember { mutableStateOf<List<Node>?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val fromWatch by WatchInbox.last.collectAsState()

    LifecycleResumeEffect(Unit) {
        if (playServices) {
            Wearable.getNodeClient(context).connectedNodes
                .addOnSuccessListener { nodes = it }
                .addOnFailureListener { nodes = emptyList(); status = "Wear OS app not set up on this phone" }
        }
        onPauseOrDispose { }
    }

    ScreenColumn {
        if (!playServices) { Note("Needs Google Play services."); return@ScreenColumn }
        SectionTitle("Watch")
        val n = nodes
        ValueRow("Connected", when {
            n == null -> "checking…"
            n.isEmpty() -> "no watch"
            else -> n.joinToString(", ") { it.displayName }
        })
        if (!n.isNullOrEmpty()) {
            Button(onClick = {
                val client = Wearable.getMessageClient(context)
                n.forEach { node ->
                    client.sendMessage(node.id, PATH_BUZZ, "buzz".toByteArray())
                        .addOnSuccessListener { status = "Sent. The watch app vibrates if it's installed." }
                        .addOnFailureListener { status = "Couldn't reach the watch: ${it.message}" }
                }
            }) { Text("Buzz the watch") }
        }
        status?.let { Note(it) }
        SectionTitle("From the watch")
        Text(fromWatch ?: "Nothing yet. Tap \"Ping phone\" in the watch app.", style = MaterialTheme.typography.bodyLarge)
        SectionTitle("Install the watch app (once)")
        Note("The watch app is androidvibe-wear.apk in the same GitHub release as the phone app. Watches can't install downloaded files themselves, so it goes over Wi-Fi:")
        Note("1. On the watch: Settings → System → About → tap \"Build number\" 7 times. Then Developer options → turn on \"Wireless debugging\" (watch and phone on the same Wi-Fi).")
        Note("2. On the phone: install a free installer app such as \"Wear Installer 2\" or \"Bugjaeger\" from the Play Store.")
        Note("3. Download androidvibe-wear.apk on the phone, open it with the installer app and pair with the code shown on the watch.")
        Note("The watch app shows time, watch battery and live heart rate, can ping this phone, and vibrates when you tap \"Buzz the watch\" here.")
    }
}
