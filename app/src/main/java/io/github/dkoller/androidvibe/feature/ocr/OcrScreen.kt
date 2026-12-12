package io.github.dkoller.androidvibe.feature.ocr

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.dkoller.androidvibe.feature.camera.CameraAnalysisPreview
import io.github.dkoller.androidvibe.feature.camera.WithCamera
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn

/** Last text the camera read; the Translate screen offers it as input. */
object LastRecognizedText { var text: String = "" }

@Composable
fun OcrScreen() = WithCamera("Reading text needs the camera.") {
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(recognizer) { onDispose { recognizer.close() } }
    var live by remember { mutableStateOf("") }
    var frozen by remember { mutableStateOf<String?>(null) }

    ScreenColumn {
        CameraAnalysisPreview { image, done ->
            if (frozen != null) { done(); return@CameraAnalysisPreview }
            recognizer.process(image)
                .addOnSuccessListener { live = it.text }
                .addOnCompleteListener { done() }
        }
        Note("Point at printed text: a sign, a menu, a page. Works offline; images stay on the phone. Google's ML Kit library may send anonymous usage statistics.")
        OutlinedButton(onClick = {
            frozen = if (frozen == null) live.also { LastRecognizedText.text = it } else null
        }) { Text(if (frozen == null) "Freeze text" else "Continue") }
        Text((frozen ?: live).ifBlank { "No text found yet." })
    }
}
