package io.github.dkoller.androidvibe.feature.audio

import android.Manifest
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive
import java.io.File

private fun deviceName(type: Int) = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "speaker"
    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "earpiece"
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "wired headphones"
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth audio"
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth headset (calls)"
    AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio"
    AudioDeviceInfo.TYPE_HDMI -> "HDMI"
    else -> "type $type"
}

private val streams = listOf(
    "Media" to AudioManager.STREAM_MUSIC, "Ring" to AudioManager.STREAM_RING,
    "Alarm" to AudioManager.STREAM_ALARM, "Calls" to AudioManager.STREAM_VOICE_CALL,
)

@Composable
fun AudioScreen() = RequirePermissions(listOf(Manifest.permission.RECORD_AUDIO), "Recording a voice memo needs the microphone.") {
    AudioContent()
}

@Suppress("DEPRECATION") // MediaRecorder() and speakerphone are fine for this demo on all versions
@Composable
private fun AudioContent() {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val file = remember { File(context.filesDir, "memo.m4a") }
    val newFile = remember { File(context.filesDir, "memo-new.m4a") } // recorded here, so a failed take keeps the old memo
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var hasMemo by remember { mutableStateOf(file.exists()) }
    var message by remember { mutableStateOf<String?>(null) }
    val volumes = rememberLive { streams.map { (name, s) -> "$name ${audio.getStreamVolume(s)}/${audio.getStreamMaxVolume(s)}" } }
    val outputs = rememberLive { audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { deviceName(it.type) }.distinct() }

    // Stops recording; the new take replaces the memo only if it was saved. maxReached: Android already stopped it at 60 s.
    fun stopRecording(maxReached: Boolean = false): Boolean {
        val r = recorder ?: return false
        recorder = null
        val stopped = runCatching { r.stop() }.isSuccess || maxReached
        r.release()
        val saved = stopped && newFile.renameTo(file)
        if (!saved) newFile.delete()
        hasMemo = file.exists()
        return saved
    }

    fun savedMessage(saved: Boolean) = when {
        saved -> "Saved inside the app"
        hasMemo -> "Too short to save; kept the previous memo."
        else -> "Too short to save."
    }

    fun stopAll() {
        stopRecording()
        player?.release()
        player = null
        audio.mode = AudioManager.MODE_NORMAL
        audio.isSpeakerphoneOn = false
    }
    // Stop recording/playback and restore normal audio when leaving the screen or the app.
    LifecycleStartEffect(Unit) { onStopOrDispose { stopAll() } }

    fun play(earpiece: Boolean) {
        stopAll()
        val usage = if (earpiece) AudioAttributes.USAGE_VOICE_COMMUNICATION else AudioAttributes.USAGE_MEDIA
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(usage).build())
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopAll() }
                prepare()
                if (earpiece) { // switch to call mode only once the memo is known to be playable
                    audio.mode = AudioManager.MODE_IN_COMMUNICATION
                    audio.isSpeakerphoneOn = false
                }
                start()
            }
        }.onFailure { stopAll(); message = "Can't play: ${it.message}" }.getOrNull()
    }

    ScreenColumn {
        SectionTitle("Voice memo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (recorder != null) {
                    message = savedMessage(stopRecording())
                } else {
                    stopAll()
                    recorder = runCatching {
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()).apply {
                            setAudioSource(MediaRecorder.AudioSource.MIC)
                            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                            setAudioSamplingRate(44_100)
                            setAudioEncodingBitRate(96_000)
                            setMaxDuration(60_000)
                            setOnInfoListener { _, what, _ ->
                                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                                    val saved = stopRecording(maxReached = true)
                                    message = if (saved) "Stopped at 60 s. Saved inside the app" else savedMessage(false)
                                }
                            }
                            setOutputFile(newFile.absolutePath)
                            prepare()
                            start()
                        }
                    }.onFailure { message = "Can't record: ${it.message}" }.getOrNull()
                    if (recorder != null) message = "Recording… (max 60 s)"
                }
            }) { Text(if (recorder != null) "Stop recording" else "Record") }
        }
        if (hasMemo) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { play(earpiece = false) }) { Text("Play on speaker") }
                OutlinedButton(onClick = { play(earpiece = true) }) { Text("Play on earpiece") }
            }
            Note("For the earpiece, hold the phone to your ear like a call.")
        }
        message?.let { Note(it) }
        SectionTitle("Volume")
        volumes.forEach { Note(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI) }) { Text("Media −") }
            OutlinedButton(onClick = { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI) }) { Text("Media +") }
        }
        SectionTitle("Outputs")
        ValueRow("Available", outputs.joinToString(", "))
        ValueRow("Ringer", when (audio.ringerMode) { AudioManager.RINGER_MODE_SILENT -> "silent"; AudioManager.RINGER_MODE_VIBRATE -> "vibrate"; else -> "normal" })
    }
}
