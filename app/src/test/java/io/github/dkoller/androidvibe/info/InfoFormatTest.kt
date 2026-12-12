package io.github.dkoller.androidvibe.info

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId

class InfoFormatTest {
    private val zone = ZoneId.of("Europe/Zurich")
    private val t = 1765480440000L // 2025-12-11T19:14:00Z

    @Test
    fun `formatBuilt shows local time and build number`() {
        assertEquals("11.12.2025 20:14 (build 12)", formatBuilt(t, 12, zone))
    }

    @Test
    fun `formatBuilt local build`() {
        assertEquals("local build", formatBuilt(0, 0, zone))
    }

    @Test
    fun `formatTime has seconds`() {
        assertEquals("11.12.2025 20:14:05", formatTime(t + 5_000, zone))
    }

    @Test
    fun `formatPlace combinations`() {
        assertEquals("Zürich, Switzerland", formatPlace("Zürich", "Switzerland"))
        assertEquals("Switzerland", formatPlace(null, "Switzerland"))
        assertEquals("Zürich", formatPlace("Zürich", null))
        assertNull(formatPlace(null, null))
        assertNull(formatPlace(" ", ""))
    }

    @Test
    fun `formatLocation known with place`() {
        assertEquals(
            "Zürich, Switzerland · 47.3769, 8.5417",
            formatLocation(LocationState.Known(47.37689, 8.54169, "Zürich, Switzerland")),
        )
    }

    @Test
    fun `formatLocation known without place`() {
        assertEquals("-33.9000, 151.2000", formatLocation(LocationState.Known(-33.9, 151.2, null)))
    }

    @Test
    fun `formatLocation states`() {
        assertEquals("searching…", formatLocation(LocationState.Searching))
        assertEquals("permission denied", formatLocation(LocationState.PermissionDenied))
        assertEquals("turned off on this phone", formatLocation(LocationState.TurnedOff))
    }
}
