package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.alarm.pendingTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmTimerTest {
    @Test
    fun `a scheduled future timer is shown`() {
        assertEquals(2_000L to "5-minute timer", pendingTimer(2_000, "5-minute timer", now = 1_000, stillScheduled = true))
    }

    @Test
    fun `a timer in the past is not shown`() {
        assertNull(pendingTimer(1_000, "5-minute timer", now = 2_000, stillScheduled = true))
    }

    @Test
    fun `a timer Android dropped after a reboot is not shown`() {
        assertNull(pendingTimer(2_000, "5-minute timer", now = 1_000, stillScheduled = false))
    }
}
