package io.github.dkoller.androidvibe.auth

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileTest {
    @Test
    fun `greetingName uses display name`() {
        assertEquals("Ada Lovelace", UserProfile("ada@x.ch", "Ada Lovelace", null).greetingName)
    }

    @Test
    fun `greetingName falls back to email when name null`() {
        assertEquals("ada@x.ch", UserProfile("ada@x.ch", null, null).greetingName)
    }

    @Test
    fun `greetingName falls back to email when name blank`() {
        assertEquals("ada@x.ch", UserProfile("ada@x.ch", "   ", null).greetingName)
    }

    @Test
    fun `initial is uppercase first letter`() {
        assertEquals("A", UserProfile("ada@x.ch", null, null).initial)
    }
}
