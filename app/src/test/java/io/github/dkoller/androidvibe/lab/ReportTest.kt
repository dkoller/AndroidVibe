package io.github.dkoller.androidvibe.lab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

class ReportTest {
    private val url = issueUrl(screenId = "camera", screenTitle = "Camera", android = "15", model = "samsung SM-S921B", build = 42)

    @Test
    fun `points at new issue page with label`() {
        assertTrue(url.startsWith("https://github.com/dkoller/AndroidVibe/issues/new?"))
        assertTrue(url.contains("labels=from-app"))
    }

    @Test
    fun `title and body carry the details, url-encoded`() {
        val decoded = URLDecoder.decode(url, "UTF-8")
        assertTrue(decoded.contains("title=[Camera] "))
        assertTrue(decoded.contains("Screen: Camera (camera)"))
        assertTrue(decoded.contains("Android: 15"))
        assertTrue(decoded.contains("Phone: samsung SM-S921B"))
        assertTrue(decoded.contains("Build: 42"))
        assertEquals(false, url.contains(" "))
    }
}
