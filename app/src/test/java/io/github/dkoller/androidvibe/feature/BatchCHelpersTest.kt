package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.screentime.formatDuration
import io.github.dkoller.androidvibe.feature.shortcuts.SHORTCUT_TARGETS
import io.github.dkoller.androidvibe.feature.widget.widgetText
import io.github.dkoller.androidvibe.lab.LabNavigation
import io.github.dkoller.androidvibe.lab.features
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchCHelpersTest {
    @Test
    fun `durations`() {
        assertEquals("0 min", formatDuration(30_000))
        assertEquals("5 min", formatDuration(5 * 60_000L))
        assertEquals("1 h 05 min", formatDuration(65 * 60_000L))
        assertEquals("12 h 00 min", formatDuration(12 * 3_600_000L))
    }

    @Test
    fun `widget text`() {
        assertEquals("🔋 82 % · 18:05", widgetText(82, 18, 5))
        assertEquals("🔋 ? · 09:00", widgetText(null, 9, 0))
    }

    @Test
    fun `shortcuts point at real lab screens`() {
        val ids = features.map { it.id }.toSet()
        assertTrue(SHORTCUT_TARGETS.isNotEmpty())
        SHORTCUT_TARGETS.forEach { assertTrue(it.id, it.id in ids) }
    }

    @Test
    fun `navigation requests are consumed once`() {
        LabNavigation.open("torch")
        assertEquals("torch", LabNavigation.take())
        assertNull(LabNavigation.take())
    }

    @Test
    fun `lab has 58 unique features`() {
        val ids = features.map { it.id }
        assertEquals(58, ids.size)
        assertEquals(58, ids.toSet().size)
    }
}
