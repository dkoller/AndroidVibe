package io.github.dkoller.androidvibe.lab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsTest {
    @Test
    fun `closing the dialog without answering is not a denial`() {
        assertFalse(deniedByUser(emptyMap()))
    }

    @Test
    fun `a refused permission is a denial`() {
        assertTrue(deniedByUser(mapOf("a" to true, "b" to false)))
    }

    @Test
    fun `all allowed is not a denial`() {
        assertFalse(deniedByUser(mapOf("a" to true)))
    }
}
