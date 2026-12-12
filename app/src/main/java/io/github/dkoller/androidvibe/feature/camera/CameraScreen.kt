package io.github.dkoller.androidvibe.feature.camera

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
        ScreenColumn { Note("This phone has no camera.") }
        return
    }
    RequirePermissions(listOf(Manifest.permission.CAMERA), "The camera screen needs permission to use the camera.") {
        CameraContent()
    }
}

@Composable
private fun CameraContent() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val capture = remember { ImageCapture.Builder().build() }
    val photosDir = remember { File(context.filesDir, "photos").apply { mkdirs() } }
    var front by remember { mutableStateOf(false) }
    var lastPhoto by remember { mutableStateOf(photosDir.listFiles()?.maxByOrNull { it.lastModified() }) }
    var count by remember { mutableStateOf(photosDir.listFiles()?.size ?: 0) }
    var message by remember { mutableStateOf<String?>(null) }

    DisposableEffect(front, owner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener({
            if (disposed) return@addListener // left the screen before the camera was ready: don't open it
            message = try {
                val p = future.get()
                provider = p
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                p.unbindAll()
                p.bindToLifecycle(owner, selector, preview, capture)
                null
            } catch (e: Exception) {
                "Can't open this camera: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbindAll()
        }
    }

    ScreenColumn {
        AndroidView({ previewView }, modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val name = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date()) + ".jpg"
                val file = File(photosDir, name)
                capture.takePicture(
                    ImageCapture.OutputFileOptions.Builder(file).build(),
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            lastPhoto = file
                            count = photosDir.listFiles()?.size ?: 0
                            message = "Saved (kept inside the app)"
                        }
                        override fun onError(exception: ImageCaptureException) {
                            message = "Photo failed: ${exception.message}"
                        }
                    },
                )
            }) { Text("Take photo") }
            OutlinedButton(onClick = { front = !front }) { Text(if (front) "Back camera" else "Front camera") }
        }
        message?.let { Note(it) }
        Note("Photos taken: $count")
        lastPhoto?.let {
            AsyncImage(model = Uri.fromFile(it), contentDescription = "Last photo", contentScale = ContentScale.Crop, modifier = Modifier.size(160.dp))
        }
    }
}
