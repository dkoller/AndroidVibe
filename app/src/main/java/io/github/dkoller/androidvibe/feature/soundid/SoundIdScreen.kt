package io.github.dkoller.androidvibe.feature.soundid

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import com.google.mediapipe.tasks.audio.audioclassifier.AudioClassifier
import com.google.mediapipe.tasks.audio.core.RunningMode
import com.google.mediapipe.tasks.components.containers.AudioData
import com.google.mediapipe.tasks.core.BaseOptions
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val RATE = 16_000
private const val CLIP = 15_600 // YAMNet input: 0.975 s at 16 kHz

@Composable
fun SoundIdScreen() {
    RequirePermissions(listOf(Manifest.permission.RECORD_AUDIO), "Sound recognition listens through the microphone. Everything runs on the phone; nothing is recorded or sent.") {
        SoundIdContent()
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun SoundIdContent() {
    val context = LocalContext.current
    var top by remember { mutableStateOf(emptyList<Pair<String, Float>>()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LifecycleStartEffect(Unit) {
        val job = scope.launch(Dispatchers.IO + CoroutineExceptionHandler { _, e -> error = e.message ?: "Microphone problem" }) {
            val classifier = try {
                AudioClassifier.createFromOptions(
                    context,
                    AudioClassifier.AudioClassifierOptions.builder()
                        .setBaseOptions(BaseOptions.builder().setModelAssetPath("yamnet.tflite").build())
                        .setRunningMode(RunningMode.AUDIO_CLIPS)
                        .setMaxResults(3)
                        .build(),
                )
            } catch (e: Throwable) {
                error = "Couldn't load the sound model: ${e.message}"
                return@launch
            }
            val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CLIP * 2)
            val record = try {
                AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            } catch (e: Exception) {
                error = "Microphone busy or unavailable (another app may be using it)"; classifier.close(); return@launch
            }
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                error = "Microphone not available"
                record.release(); classifier.close(); return@launch
            }
            val pcm = ShortArray(CLIP)
            val floats = FloatArray(CLIP)
            val format = AudioData.AudioDataFormat.builder().setNumOfChannels(1).setSampleRate(RATE.toFloat()).build()
            try {
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                while (isActive) {
                    var filled = 0
                    while (filled < CLIP && isActive) {
                        val n = record.read(pcm, filled, CLIP - filled)
                        if (n <= 0) throw IllegalStateException("Microphone busy or unavailable (another app may be using it)")
                        filled += n
                    }
                    if (filled < CLIP) continue
                    for (i in 0 until CLIP) floats[i] = pcm[i] / 32768f
                    val data = AudioData.create(format, CLIP)
                    data.load(floats)
                    val result = classifier.classify(data)
                    top = result.classificationResults().firstOrNull()?.classifications()?.firstOrNull()?.categories()
                        ?.map { it.categoryName() to it.score() }.orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.message ?: "Microphone problem"
            } finally {
                runCatching { record.stop() }
                record.release()
                classifier.close()
            }
        }
        onStopOrDispose { job.cancel() }
    }

    ScreenColumn {
        Note("Listens about once a second and names what it hears: speech, music, dogs, doorbells, clapping, traffic… (521 kinds of sound, YAMNet model, all on the phone).")
        error?.let { Note(it) }
        if (top.isEmpty() && error == null) Note("Listening…")
        top.forEach { (name, score) ->
            Text("$name · ${(score * 100).toInt()} %")
            LinearProgressIndicator(progress = { score }, modifier = Modifier.fillMaxWidth())
        }
    }
}
