package io.github.dkoller.androidvibe.feature.video

import androidx.camera.video.VideoRecordEvent.Finalize

/**
 * The note shown when a recording ends, and whether its file ([fileBytes] long) is kept as the last video.
 * When the camera closes mid-recording (the app went to the background), CameraX ends with
 * ERROR_SOURCE_INACTIVE but still writes what was recorded; if the camera was already closed, no file is written.
 */
internal fun finishedRecording(error: Int, fileBytes: Long): Pair<String, Boolean> = when {
    error == Finalize.ERROR_NONE -> "Saved inside the app" to true
    error == Finalize.ERROR_SOURCE_INACTIVE && fileBytes > 0 ->
        "The camera closed (e.g. the app went to the background); saved what was recorded" to true
    else -> "Recording failed (code $error)" to false
}
