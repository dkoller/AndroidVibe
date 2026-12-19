package io.github.dkoller.androidvibe.feature.speech

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn

private fun errorText(code: Int) = when (code) {
    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that, try again"
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard"
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network problem"
    SpeechRecognizer.ERROR_AUDIO -> "Microphone problem"
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy, try again"
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Missing microphone permission"
    else -> "Error $code"
}

@Composable
fun SpeechScreen() {
    val context = LocalContext.current
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        ScreenColumn { Note("No speech recognition service on this phone.") }
        return
    }
    RequirePermissions(listOf(Manifest.permission.RECORD_AUDIO), "Speech recognition needs the microphone.") {
        SpeechContent()
    }
}

@Composable
private fun SpeechContent() {
    val context = LocalContext.current
    var listening by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tap Listen and say something.") }
    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(recognizer) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = "Listening…" }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() { status = "Thinking…" }
            override fun onError(error: Int) { listening = false; status = errorText(error) }
            override fun onResults(results: Bundle) {
                listening = false
                text = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: text
                status = "Done. Tap Listen to try again."
            }
            override fun onPartialResults(partial: Bundle) {
                partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { text = it }
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose { recognizer.destroy() }
    }
    // Switching apps mid-sentence stops the microphone.
    LifecycleStartEffect(recognizer) {
        onStopOrDispose {
            if (listening) {
                recognizer.cancel()
                listening = false
                status = "Stopped because you left the app. Tap Listen to try again."
            }
        }
    }

    ScreenColumn {
        Button(onClick = {
            if (listening) {
                recognizer.stopListening()
            } else {
                text = ""
                listening = true
                recognizer.startListening(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                )
            }
        }) { Text(if (listening) "Stop" else "Listen") }
        Note(status)
        if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.headlineSmall)
    }
}
