package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.alarm.nextAlarmText
import org.junit.Assert.assertEquals
import org.junit.Test

class NextAlarmTest {
    private val own = "io.github.dkoller.androidvibe"

    @Test
    fun `the Clock app's alarm is shown as is`() {
        assertEquals("Fri 07:00:00", nextAlarmText("Fri 07:00:00", "com.google.android.deskclock", own))
        assertEquals("Fri 07:00:00", nextAlarmText("Fri 07:00:00", null, own))
    }

    @Test
    fun `the lab's own timer is labelled`() {
        assertEquals("Fri 07:00:00 (this lab's timer)", nextAlarmText("Fri 07:00:00", own, own))
    }
}
