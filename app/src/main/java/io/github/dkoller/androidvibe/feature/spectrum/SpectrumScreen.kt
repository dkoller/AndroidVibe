package io.github.dkoller.androidvibe.feature.spectrum

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.feature.mic.rmsDbfs
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ln
import kotlin.math.log10

private const val RATE = 44_100
private const val BARS = 64

@Composable
fun SpectrumScreen() {
    RequirePermissions(listOf(Manifest.permission.RECORD_AUDIO), "The spectrum and tuner need the microphone. Nothing is recorded.") {
        SpectrumContent()
    }
}

/** Log-spaced bars from 50 Hz to 10 kHz, each 0..1. */
private fun bars(mag: DoubleArray): FloatArray {
    val binHz = RATE.toDouble() / FFT_SIZE
    return FloatArray(BARS) { b ->
        val lo = 50 * Math.pow(200.0, b.toDouble() / BARS)
        val hi = 50 * Math.pow(200.0, (b + 1).toDouble() / BARS)
        val from = (lo / binHz).toInt().coerceAtLeast(1)
        val to = (hi / binHz).toInt().coerceAtLeast(from + 1).coerceAtMost(mag.size)
        val peak = (from until to).maxOfOrNull { mag[it] } ?: 0.0
        ((20 * log10(peak + 1e-9) + 20) / 60).toFloat().coerceIn(0f, 1f)
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun SpectrumContent() {
    var levels by remember { mutableStateOf(FloatArray(BARS)) }
    var pitch by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LifecycleStartEffect(Unit) {
        val job = scope.launch(Dispatchers.IO + CoroutineExceptionHandler { _, e -> error = e.message ?: "Microphone problem" }) {
            val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(FFT_SIZE * 2)
            val record = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            if (record.state != AudioRecord.STATE_INITIALIZED) { error = "Microphone busy or unavailable (another app may be using it)"; record.release(); return@launch }
            val buf = ShortArray(FFT_SIZE)
            try {
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                while (isActive) {
                    var filled = 0
                    while (filled < FFT_SIZE && isActive) {
                        val n = record.read(buf, filled, FFT_SIZE - filled)
                        if (n <= 0) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                        filled += n
                    }
                    if (filled < FFT_SIZE) continue
                    levels = bars(spectrum(buf))
                    pitch = if (rmsDbfs(buf, FFT_SIZE) > -50) dominantFrequency(buf, RATE) else null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.message ?: "Microphone problem"
            } finally {
                runCatching { record.stop() }
                record.release()
            }
        }
        onStopOrDispose { job.cancel() }
    }

    val color = MaterialTheme.colorScheme.primary
    ScreenColumn {
        Note("Sing, whistle or play an instrument. Bars go from low (left, 50 Hz) to high (right, 10 kHz).")
        error?.let { Note(it) }
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val w = size.width / BARS
            levels.forEachIndexed { i, v ->
                val h = size.height * v
                drawRect(color, Offset(i * w + 1, size.height - h), Size(w - 2, h))
            }
        }
        val p = pitch
        if (p == null) {
            ValueRow("Tuner", "play a note…")
        } else {
            val note = noteName(p)
            Text("${note.name}  ${if (note.cents >= 0) "+" else ""}${note.cents} cents", style = MaterialTheme.typography.headlineMedium)
            ValueRow("Frequency", String.format(Locale.ROOT, "%.1f Hz", p))
        }
    }
}
