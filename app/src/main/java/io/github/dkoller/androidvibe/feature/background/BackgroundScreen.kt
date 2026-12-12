package io.github.dkoller.androidvibe.feature.background

import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val PERIODIC = "lab-periodic"

private fun log(context: Context) = context.getSharedPreferences("background", Context.MODE_PRIVATE)

/** Writes a timestamp each time Android lets it run. Does nothing else. */
class LogWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = log(applicationContext)
        val line = SimpleDateFormat("EEE HH:mm:ss", Locale.getDefault()).format(Date()) + " · " + (inputData.getString("kind") ?: "?")
        val lines = (listOf(line) + prefs.getString("lines", "").orEmpty().split('\n').filter { it.isNotBlank() }).take(30)
        prefs.edit().putString("lines", lines.joinToString("\n")).apply()
        return Result.success()
    }
}

@Composable
fun BackgroundScreen() {
    val context = LocalContext.current
    val work = remember { WorkManager.getInstance(context) }
    val periodic by remember { work.getWorkInfosForUniqueWorkFlow(PERIODIC).map { list -> list.firstOrNull()?.state } }
        .collectAsState(initial = null)
    val lines by remember {
        work.getWorkInfosByTagFlow("lab").map { log(context).getString("lines", "").orEmpty().split('\n').filter { it.isNotBlank() } }
    }.collectAsState(initial = emptyList())

    ScreenColumn {
        Note("Background work runs even when the app is closed, but Android decides when, to save battery. The fastest repeat it allows is every 15 minutes, often later.")
        ValueRow("Repeating job", when (periodic) {
            null, WorkInfo.State.CANCELLED -> "off"
            WorkInfo.State.RUNNING -> "running now"
            else -> "on (every ~15 min)"
        })
        if (periodic == null || periodic == WorkInfo.State.CANCELLED) {
            Button(onClick = {
                work.enqueueUniquePeriodicWork(
                    PERIODIC, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<LogWorker>(15, TimeUnit.MINUTES).addTag("lab")
                        .setInputData(androidx.work.workDataOf("kind" to "every 15 min")).build(),
                )
            }) { Text("Start repeating job") }
        } else {
            OutlinedButton(onClick = { work.cancelUniqueWork(PERIODIC) }) { Text("Stop repeating job") }
        }
        OutlinedButton(onClick = {
            work.enqueue(OneTimeWorkRequestBuilder<LogWorker>().setInitialDelay(10, TimeUnit.SECONDS).addTag("lab")
                .setInputData(androidx.work.workDataOf("kind" to "one-off after 10 s")).build())
        }) { Text("Run once in 10 s") }
        SectionTitle("Runs so far")
        if (lines.isEmpty()) Note("None yet. Close the app and come back later.")
        lines.forEach { Text(it) }
    }
}
