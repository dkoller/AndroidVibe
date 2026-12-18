package io.github.dkoller.androidvibe.feature.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import java.util.concurrent.Executors

/** Camera permission + presence check around [content]. */
@Composable
fun WithCamera(why: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
        ScreenColumn { Note("This phone has no camera.") }
        return
    }
    RequirePermissions(listOf(Manifest.permission.CAMERA), why, content = content)
}

/**
 * Live back-camera preview that hands each frame to [analyze] as an ML Kit image.
 * [analyze] must call the returned `done` when finished with the frame (frames are dropped meanwhile).
 * Shows a note under the preview if the camera can't be opened.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun CameraAnalysisPreview(analyze: (InputImage, done: () -> Unit) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val currentAnalyze = rememberUpdatedState(analyze)
    var message by remember { mutableStateOf<String?>(null) }

    DisposableEffect(owner) {
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener({
            if (disposed) return@addListener
            message = runCatching {
                val p = future.get()
                provider = p
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy: ImageProxy ->
                    val media = proxy.image
                    if (media == null) {
                        proxy.close()
                    } else {
                        currentAnalyze.value(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)) { proxy.close() }
                    }
                }
                p.unbindAll()
                p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                null
            }.getOrElse { "Can't open the camera: ${it.message}" }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbindAll()
            executor.shutdown()
        }
    }
    AndroidView({ previewView }, modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f))
    message?.let { Note(it) }
}
