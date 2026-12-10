package io.github.dkoller.androidvibe

import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun smokeTest() {
        assertEquals("io.github.dkoller.androidvibe", BuildConfig.APPLICATION_ID)
    }
}
