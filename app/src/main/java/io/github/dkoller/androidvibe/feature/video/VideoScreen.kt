package io.github.dkoller.androidvibe.feature.video

import android.Manifest
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dkoller.androidvibe.feature.camera.WithCamera
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberPermissionState
import java.io.File

/** Slow-motion modes the back camera offers (Camera2 "high speed" ranges). */
private fun slowMotionModes(context: Context): List<String> = runCatching {
    val cameras = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    cameras.cameraIdList.flatMap { id ->
        val c = cameras.getCameraCharacteristics(id)
        if (c.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) return@flatMap emptyList()
        val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return@flatMap emptyList()
        map.highSpeedVideoSizes.flatMap { size ->
            map.getHighSpeedVideoFpsRangesFor(size).map { "${size.width}×${size.height} @ ${it.upper} fps" }
        }
    }.distinct().sortedDescending()
}.getOrDefault(emptyList())

@Composable
fun VideoScreen() = WithCamera("Recording video needs the camera.") { VideoContent() }

@Composable
private fun VideoContent() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val dir = remember { File(context.filesDir, "videos").apply { mkdirs() } }
    val recorder = remember { Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build() }
    val capture = remember { VideoCapture.withOutput(recorder) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var seconds by remember { mutableStateOf(0L) }
    var last by remember { mutableStateOf(dir.listFiles()?.maxByOrNull { it.lastModified() }) }
    var message by remember { mutableStateOf<String?>(null) }
    val slowMo = remember { slowMotionModes(context) }
    val mic = rememberPermissionState(listOf(Manifest.permission.RECORD_AUDIO))
    LaunchedEffect(Unit) { mic.askOnOpen() } // sound is optional: without it the screen still records video
    val withSound = mic.granted

    DisposableEffect(owner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener({
            if (disposed) return@addListener
            message = runCatching {
                val p = future.get()
                provider = p
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                p.unbindAll()
                p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                null
            }.getOrElse { "Can't open the camera: ${it.message}" }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            recording?.stop()
            provider?.unbindAll()
        }
    }

    ScreenColumn {
        AndroidView({ previewView }, modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f))
        Button(onClick = {
            val r = recording
            if (r != null) {
                r.stop(); recording = null
            } else {
                val file = File(dir, "video-${System.currentTimeMillis()}.mp4")
                val pending = recorder.prepareRecording(context, FileOutputOptions.Builder(file).build())
                    .let { if (withSound) @Suppress("MissingPermission") it.withAudioEnabled() else it }
                var started: Recording? = null
                started = pending.start(ContextCompat.getMainExecutor(context)) { e ->
                    when (e) {
                        is VideoRecordEvent.Status -> seconds = e.recordingStats.recordedDurationNanos / 1_000_000_000
                        is VideoRecordEvent.Finalize -> {
                            if (recording === started) recording = null // ended on its own: back to "Record"
                            val (text, kept) = finishedRecording(e.error, file.length())
                            message = text
                            if (kept) last = file
                        }
                    }
                }
                recording = started
            }
        }) { Text(if (recording != null) "Stop (${seconds}s)" else "Record") }
        if (!withSound) {
            Note("Recording without sound: the microphone isn't allowed.")
            OutlinedButton(onClick = mic.ask) { Text("Allow sound") }
        }
        message?.let { Note(it) }
        last?.let { file ->
            SectionTitle("Last video")
            AndroidView(
                factory = { ctx -> VideoView(ctx).apply { setMediaController(MediaController(ctx).also { it.setAnchorView(this) }) } },
                update = { it.setVideoURI(Uri.fromFile(file)) },
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
        }
        SectionTitle("Slow motion")
        if (slowMo.isEmpty()) {
            Note("Your camera doesn't offer slow motion to apps.")
        } else {
            Note("Your camera offers these slow-motion modes (recording them needs a special camera session, planned for later):")
            slowMo.take(6).forEach { ValueRow("Mode", it) }
        }
    }
}
