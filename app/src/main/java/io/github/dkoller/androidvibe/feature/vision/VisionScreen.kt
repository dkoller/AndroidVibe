package io.github.dkoller.androidvibe.feature.vision

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import io.github.dkoller.androidvibe.feature.camera.CameraAnalysisPreview
import io.github.dkoller.androidvibe.feature.camera.WithCamera
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow

@Composable
fun VisionScreen() = WithCamera("Face and object detection needs the camera. Detection runs on the phone; images aren't sent anywhere.") {
    val faces = remember {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build()
        )
    }
    val objects = remember {
        ObjectDetection.getClient(
            ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build()
        )
    }
    DisposableEffect(Unit) { onDispose { faces.close(); objects.close() } }
    var faceLines by remember { mutableStateOf(emptyList<String>()) }
    var objectLines by remember { mutableStateOf(emptyList<String>()) }

    ScreenColumn {
        CameraAnalysisPreview { image, done ->
            val f = faces.process(image)
            val o = objects.process(image)
            Tasks.whenAllComplete(f, o).addOnCompleteListener {
                if (f.isSuccessful) faceLines = f.result.mapIndexed { i, face ->
                    val smile = face.smilingProbability?.let { " · smiling ${(it * 100).toInt()} %" } ?: ""
                    val eyes = face.leftEyeOpenProbability?.let { l -> face.rightEyeOpenProbability?.let { r -> " · eyes open ${((l + r) * 50).toInt()} %" } } ?: ""
                    "Face ${i + 1}$smile$eyes"
                }
                if (o.isSuccessful) objectLines = o.result.map { obj ->
                    obj.labels.maxByOrNull { it.confidence }?.let { "${it.text} (${(it.confidence * 100).toInt()} %)" } ?: "object"
                }
                done()
            }
        }
        Note("Point at people (or yourself in a mirror) and everyday things.")
        Note("Images stay on the phone. Google's ML Kit library may send anonymous usage statistics (no images).")
        SectionTitle("Faces")
        ValueRow("Count", faceLines.size.toString())
        faceLines.forEach { Text(it) }
        SectionTitle("Objects")
        if (objectLines.isEmpty()) Note("None. It knows broad groups: food, plants, home goods, fashion, places.")
        objectLines.forEach { Text(it) }
    }
}
