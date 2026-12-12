package io.github.dkoller.androidvibe.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.BuildConfig
import kotlinx.coroutines.delay
import java.time.ZoneId

@Composable
fun InfoLines(
    startMillis: Long,
    location: LocationState,
    onAskPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1_000 - System.currentTimeMillis() % 1_000) // tick on the full second
            value = System.currentTimeMillis()
        }
    }
    val zone = ZoneId.systemDefault()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoRow("Built", formatBuilt(BuildConfig.BUILD_TIME_MILLIS, BuildConfig.BUILD_NUMBER, zone))
        InfoRow("Started", formatTime(startMillis, zone))
        InfoRow("Now", formatTime(now, zone))
        InfoRow("Location", formatLocation(location))
        when (location) {
            LocationState.PermissionDenied -> TextButton(onClick = onAskPermission) { Text("Ask again") }
            LocationState.TurnedOff -> TextButton(onClick = onOpenLocationSettings) { Text("Open location settings") }
            else -> Unit
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(90.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
