package io.github.dkoller.androidvibe.feature.translate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import io.github.dkoller.androidvibe.feature.ocr.LastRecognizedText
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

private val targets = listOf(TranslateLanguage.ENGLISH, TranslateLanguage.GERMAN, TranslateLanguage.FRENCH, TranslateLanguage.ITALIAN)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslateScreen() {
    var input by remember { mutableStateOf("Grüezi! Wie gaht's?") }
    var target by remember { mutableStateOf(TranslateLanguage.ENGLISH) }
    var detected by remember { mutableStateOf<String?>(null) }
    var output by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }

    fun run() {
        status = "Detecting language…"
        LanguageIdentification.getClient().identifyLanguage(input)
            .addOnSuccessListener { tag ->
                val source = TranslateLanguage.fromLanguageTag(tag)
                detected = if (tag == "und") "unknown" else Locale.forLanguageTag(tag).displayLanguage
                when {
                    source == null -> status = "Can't translate from this language."
                    source == target -> { output = input; status = "Already in that language." }
                    else -> {
                        val translator = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
                        status = "Getting language pack (first time only, ~30 MB, also over mobile data)…"
                        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                            .onSuccessTask { translator.translate(input) } // a failed download reports its own error
                            .addOnSuccessListener { output = it; status = null }
                            .addOnFailureListener { status = "Failed: ${it.message}" }
                            .addOnCompleteListener { translator.close() }
                    }
                }
            }
            .addOnFailureListener { status = "Failed: ${it.message}" }
    }

    ScreenColumn {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth())
        if (LastRecognizedText.text.isNotBlank()) {
            OutlinedButton(onClick = { input = LastRecognizedText.text }) { Text("Use text from camera") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            targets.forEach { t ->
                FilterChip(selected = target == t, onClick = { target = t }, label = { Text(Locale.forLanguageTag(t).displayLanguage) })
            }
        }
        Button(onClick = ::run) { Text("Translate") }
        detected?.let { ValueRow("Detected", it) }
        status?.let { Note(it) }
        if (output.isNotEmpty()) Text(output, style = MaterialTheme.typography.headlineSmall)
        Note("Translation runs on the phone; your text isn't sent anywhere. Language packs (~30 MB each) are downloaded from Google once, also over mobile data. Google's ML Kit library may send anonymous usage statistics (no text).")
    }
}
