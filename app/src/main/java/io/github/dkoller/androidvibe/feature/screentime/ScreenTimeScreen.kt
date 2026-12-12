package io.github.dkoller.androidvibe.feature.screentime

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.Calendar

private fun hasAccess(context: Context): Boolean {
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

@Composable
fun ScreenTimeScreen() {
    val context = LocalContext.current
    val access = rememberLive { hasAccess(context) }
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }
    // Heavy system query: run off the main thread, once per visit (and when access changes).
    val today by produceState(emptyList<Pair<String, Long>>(), access, reload) {
        if (!access) { value = emptyList(); return@produceState }
        value = withContext(Dispatchers.IO) { loadToday(context) }
    }
    ScreenTimeContent(access, today, context)
}

private fun loadToday(context: Context): List<Pair<String, Long>> {
        val usage = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val start = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
        return usage.queryAndAggregateUsageStats(start, System.currentTimeMillis()).values
            .filter { it.totalTimeInForeground > 60_000 }
            .sortedByDescending { it.totalTimeInForeground }
            .take(12)
            .map { s ->
                val label = runCatching {
                    context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(s.packageName, 0)).toString()
                }.getOrDefault(s.packageName)
                label to s.totalTimeInForeground
            }
}

@Composable
private fun ScreenTimeContent(access: Boolean, today: List<Pair<String, Long>>, context: Context) {
    ScreenColumn {
        if (!access) {
            Note("Screen time needs \"Usage access\". Turn on AndroidVibe in the list that opens, then come back. The numbers stay on the phone.")
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) { Text("Allow usage access") }
            return@ScreenColumn
        }
        SectionTitle("Today")
        ValueRow("Total", formatDuration(today.sumOf { it.second }))
        today.forEach { (name, ms) -> ValueRow(name, formatDuration(ms)) }
    }
}
