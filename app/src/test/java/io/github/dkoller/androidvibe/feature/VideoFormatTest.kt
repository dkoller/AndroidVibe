package io.github.dkoller.androidvibe.feature

import androidx.camera.video.VideoRecordEvent.Finalize
import io.github.dkoller.androidvibe.feature.video.finishedRecording
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFormatTest {
    @Test
    fun `normal stop is saved`() {
        assertEquals("Saved inside the app" to true, finishedRecording(Finalize.ERROR_NONE, 1000))
    }

    @Test
    fun `camera closed by going to the background keeps what was recorded`() {
        val (text, kept) = finishedRecording(Finalize.ERROR_SOURCE_INACTIVE, 1000)
        assertTrue(kept)
        assertFalse(text, text.contains("failed"))
    }

    @Test
    fun `camera already closed at start produces no file and is a failure`() {
        assertEquals("Recording failed (code 4)" to false, finishedRecording(Finalize.ERROR_SOURCE_INACTIVE, 0))
    }

    @Test
    fun `other errors are failures`() {
        assertEquals("Recording failed (code 6)" to false, finishedRecording(Finalize.ERROR_ENCODING_FAILED, 1000))
    }
}
