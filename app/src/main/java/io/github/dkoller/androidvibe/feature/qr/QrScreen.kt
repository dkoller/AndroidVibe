package io.github.dkoller.androidvibe.feature.qr

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import io.github.dkoller.androidvibe.feature.camera.CameraAnalysisPreview
import io.github.dkoller.androidvibe.feature.camera.WithCamera
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle

private fun formatName(format: Int) = when (format) {
    Barcode.FORMAT_QR_CODE -> "QR"
    Barcode.FORMAT_EAN_13 -> "EAN-13"
    Barcode.FORMAT_EAN_8 -> "EAN-8"
    Barcode.FORMAT_UPC_A -> "UPC-A"
    Barcode.FORMAT_CODE_128 -> "Code 128"
    Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
    Barcode.FORMAT_PDF417 -> "PDF417"
    Barcode.FORMAT_AZTEC -> "Aztec"
    else -> "barcode"
}

@Composable
fun QrScreen() = WithCamera("Scanning codes needs the camera.") {
    val scanner = remember { BarcodeScanning.getClient() }
    DisposableEffect(scanner) { onDispose { scanner.close() } }
    var found by remember { mutableStateOf(emptyList<String>()) }

    ScreenColumn {
        CameraAnalysisPreview { image, done ->
            scanner.process(image)
                .addOnSuccessListener { codes ->
                    val new = codes.mapNotNull { c -> c.rawValue?.let { "${formatName(c.format)}: $it" } }
                    if (new.isNotEmpty()) found = (new + found).distinct().take(10)
                }
                .addOnCompleteListener { done() }
        }
        Note("Point at a QR code or barcode (a Swiss QR bill works too). Links are only shown, never opened. Google's ML Kit library may send anonymous usage statistics.")
        SectionTitle("Found")
        if (found.isEmpty()) Note("Nothing yet.")
        found.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
}
