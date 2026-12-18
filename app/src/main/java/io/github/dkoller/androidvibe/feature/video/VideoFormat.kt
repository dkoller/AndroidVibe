package io.github.dkoller.androidvibe.feature.video

import androidx.camera.video.VideoRecordEvent.Finalize

/** The note shown when a recording ends, and whether its file ([fileBytes] long) is kept as the last video. */
internal fun finishedRecording(error: Int, fileBytes: Long): Pair<String, Boolean> =
    if (error == Finalize.ERROR_NONE) "Saved inside the app" to true else "Recording failed (code $error)" to false
