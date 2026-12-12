package io.github.dkoller.androidvibe.feature.ultrasound

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import io.github.dkoller.androidvibe.feature.spectrum.goertzelPower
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
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin

private const val RATE = 48_000
private const val TONE_HZ = 19_000.0

@Composable
fun UltrasoundScreen() {
    RequirePermissions(listOf(Manifest.permission.RECORD_AUDIO), "Ultrasound proximity needs the microphone to hear the echo. Nothing is recorded.") {
        UltrasoundContent()
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun UltrasoundContent() {
    var running by remember { mutableStateOf(false) }
    var level by remember { mutableDoubleStateOf(-120.0) }
    var baseline by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LifecycleStartEffect(running) {
        if (!running) return@LifecycleStartEffect onStopOrDispose { }
        baseline = null
        // Speaker: a continuous 19 kHz tone (one exact period loop of 48 samples × 19 cycles = 2400 samples).
        val loop = ShortArray(2400) { (sin(2 * PI * TONE_HZ * it / RATE) * 8000).toInt().toShort() }
        val track = try { AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(loop.size * 2)
            .build().also {
                it.write(loop, 0, loop.size)
                it.setLoopPoints(0, loop.size, -1)
                it.play()
            }
        } catch (e: Exception) {
            error = "Speaker not available: ${e.message}"
            running = false
            return@LifecycleStartEffect onStopOrDispose { }
        }
        val job = scope.launch(Dispatchers.IO + CoroutineExceptionHandler { _, e -> error = e.message ?: "Microphone problem" }) {
            val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4800)
            // UNPROCESSED skips noise filters that may remove ultrasound; not every phone supports it.
            var record = AudioRecord(MediaRecorder.AudioSource.UNPROCESSED, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                record = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            }
            if (record.state != AudioRecord.STATE_INITIALIZED) { error = "Microphone not available"; record.release(); return@launch }
            val buf = ShortArray(2400)
            var calibration = 0
            var sum = 0.0
            try {
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                while (isActive) {
                    val n = record.read(buf, 0, buf.size)
                    if (n <= 0) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                    val db = 10 * log10(goertzelPower(buf, RATE, TONE_HZ, n) + 1e-12)
                    level = db
                    if (calibration < 20) { sum += db; calibration++; if (calibration == 20) baseline = sum / 20 }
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
        onStopOrDispose {
            job.cancel()
            runCatching { track.stop() }
            track.release()
        }
    }

    ScreenColumn {
        Note("The speaker plays a 19 kHz tone most adults can't hear (children and pets may). The microphone measures how loud it comes back. Move your hand over the phone and watch the level change.")
        Button(onClick = { running = !running }) { Text(if (running) "Stop" else "Start") }
        error?.let { Note(it) }
        if (running) {
            val b = baseline
            ValueRow("Echo level", String.format(Locale.ROOT, "%.1f dB", level))
            ValueRow("Change", if (b == null) "calibrating… keep still" else String.format(Locale.ROOT, "%+.1f dB", level - b))
            LinearProgressIndicator(
                progress = { if (b == null) 0f else ((level - b + 10) / 30).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(16.dp),
            )
            Note("Some phones filter out ultrasound; then the level stays flat.")
        }
    }
}
