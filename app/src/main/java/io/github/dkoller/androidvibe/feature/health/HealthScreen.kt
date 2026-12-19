package io.github.dkoller.androidvibe.feature.health

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import io.github.dkoller.androidvibe.feature.screentime.formatDuration
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

private val PERMISSIONS = setOf(
    HealthPermission.getReadPermission(StepsRecord::class),
    HealthPermission.getReadPermission(HeartRateRecord::class),
    HealthPermission.getReadPermission(SleepSessionRecord::class),
)

private class HealthData(val stepsToday: Long?, val steps7: Long?, val lastHeart: String?, val lastSleep: String?)

@Composable
fun HealthScreen() {
    val context = LocalContext.current
    val status = remember { HealthConnectClient.getSdkStatus(context) }
    if (status != HealthConnectClient.SDK_AVAILABLE) {
        ScreenColumn {
            Note("Health Connect isn't available on this phone." + if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) " It needs an update from the Play Store." else "")
            if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                OutlinedButton(onClick = {
                    context.openSettings(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata")))
                }) { Text("Open Play Store") }
            }
        }
        return
    }
    val client = remember { HealthConnectClient.getOrCreate(context) }
    var granted by remember { mutableStateOf<Set<String>?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<HealthData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { refresh++ }

    LaunchedEffect(refresh) {
        error = null
        runCatching {
            val g = client.permissionController.getGrantedPermissions()
            granted = g
            if (g.isEmpty()) return@runCatching
            val zone = ZoneId.systemDefault()
            val startOfDay = LocalDate.now().atStartOfDay(zone).toInstant()
            val now = Instant.now()
            suspend fun steps(from: Instant) = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(from, now)))[StepsRecord.COUNT_TOTAL]
            val stepsToday = if (HealthPermission.getReadPermission(StepsRecord::class) in g) steps(startOfDay) else null
            val steps7 = if (HealthPermission.getReadPermission(StepsRecord::class) in g) steps(now.minus(Duration.ofDays(7))) else null
            val heart = if (HealthPermission.getReadPermission(HeartRateRecord::class) in g) {
                client.readRecords(ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.after(now.minus(Duration.ofDays(2))), ascendingOrder = false, pageSize = 1))
                    .records.firstOrNull()?.samples?.lastOrNull()?.let { "${it.beatsPerMinute} bpm" }
            } else null
            val sleep = if (HealthPermission.getReadPermission(SleepSessionRecord::class) in g) {
                client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.after(now.minus(Duration.ofDays(3))), ascendingOrder = false, pageSize = 1))
                    .records.firstOrNull()?.let { formatDuration(Duration.between(it.startTime, it.endTime).toMillis()) }
            } else null
            data = HealthData(stepsToday, steps7, heart, sleep)
        }.onFailure {
            if (it is CancellationException) throw it // leaving the screen is not an error
            error = it.message ?: "Couldn't read Health Connect"
        }
    }

    ScreenColumn {
        Note("Health Connect is Android's shared health store: steps, heart rate and sleep from your watch, Samsung Health, Fitbit, Google Fit… AndroidVibe only reads.")
        val g = granted
        if (g != null && g.isEmpty()) {
            Button(onClick = { launcher.launch(PERMISSIONS) }) { Text("Allow reading health data") }
        }
        error?.let { Note(it) }
        data?.let { d ->
            SectionTitle("Your data")
            ValueRow("Steps today", d.stepsToday?.toString() ?: "–")
            ValueRow("Steps 7 days", d.steps7?.toString() ?: "–")
            ValueRow("Last heart rate", d.lastHeart ?: "–")
            ValueRow("Last sleep", d.lastSleep ?: "–")
            OutlinedButton(onClick = { launcher.launch(PERMISSIONS) }) { Text("Change permissions") }
            Note("\"–\" means no data or not allowed. Data only appears if an app or watch writes it to Health Connect.")
        }
    }
}
