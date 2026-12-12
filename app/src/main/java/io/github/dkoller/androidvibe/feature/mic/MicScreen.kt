package io.github.dkoller.androidvibe.feature.mic

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

private const val RATE = 44_100

@Composable
fun MicScreen() {
    RequirePermissions(
        listOf(Manifest.permission.RECORD_AUDIO),
        "The loudness meter needs the microphone. Nothing is recorded or saved.",
    ) { MicContent() }
}

@SuppressLint("MissingPermission") // RequirePermissions
@Composable
private fun MicContent() {
    var dbfs by remember { mutableDoubleStateOf(SILENCE_DBFS) }
    var peak by remember { mutableDoubleStateOf(SILENCE_DBFS) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LifecycleStartEffect(Unit) {
        val job = scope.launch(Dispatchers.IO) {
            val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                .coerceAtLeast(4096)
            val record = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                error = "Microphone not available (in use by another app?)"
                record.release()
                return@launch
            }
            val buffer = ShortArray(size / 2)
            try {
                record.startRecording()
                error = null
                while (isActive) {
                    val n = record.read(buffer, 0, buffer.size)
                    if (n > 0) {
                        val level = rmsDbfs(buffer, n)
                        dbfs = level
                        if (level > peak) peak = level
                    }
                }
            } finally {
                runCatching { record.stop() }
                record.release()
            }
        }
        onStopOrDispose { job.cancel() }
    }

    ScreenColumn {
        Note("Speak, clap or make noise. Only the loudness is measured; nothing is recorded.")
        error?.let { Note(it) }
        ValueRow("Loudness", String.format(Locale.ROOT, "%.0f dBFS", dbfs))
        LinearProgressIndicator(progress = { levelFraction(dbfs) }, modifier = Modifier.fillMaxWidth().height(16.dp))
        ValueRow("Peak", String.format(Locale.ROOT, "%.0f dBFS", peak))
        OutlinedButton(onClick = { peak = SILENCE_DBFS }) { Text("Reset peak") }
        Note("0 dBFS is the loudest the microphone can measure; −90 is silence.")
    }
}
