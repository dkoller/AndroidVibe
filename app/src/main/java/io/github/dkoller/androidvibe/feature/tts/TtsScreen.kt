package io.github.dkoller.androidvibe.feature.tts

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

@Composable
fun TtsScreen() {
    val context = LocalContext.current
    var ready by remember { mutableStateOf<Boolean?>(null) }
    var text by remember { mutableStateOf("Hello from AndroidVibe!") }
    var rate by remember { mutableFloatStateOf(1f) }
    var pitch by remember { mutableFloatStateOf(1f) }
    val tts = remember { TextToSpeech(context) { status -> ready = status == TextToSpeech.SUCCESS } }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }

    ScreenColumn {
        when (ready) {
            null -> Note("Starting the speech engine…")
            false -> Note("No speech engine available on this phone.")
            true -> {
                ValueRow("Voice", tts.voice?.locale?.displayName ?: Locale.getDefault().displayName)
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth())
                Note(String.format(Locale.ROOT, "Speed %.1f×", rate))
                Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.5f..2f)
                Note(String.format(Locale.ROOT, "Pitch %.1f×", pitch))
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.5f..2f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        tts.setSpeechRate(rate)
                        tts.setPitch(pitch)
                        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lab")
                    }) { Text("Speak") }
                    OutlinedButton(onClick = { tts.stop() }) { Text("Stop") }
                }
            }
        }
    }
}
