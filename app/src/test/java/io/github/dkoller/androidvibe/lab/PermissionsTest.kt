package io.github.dkoller.androidvibe.lab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsTest {
    @Test
    fun `closing the dialog without answering is not a denial`() {
        // Android reports "not granted" but offers no rationale after a dismissal.
        assertFalse(deniedByUser(granted = false, anyRationale = false))
    }

    @Test
    fun `a refused permission is a denial`() {
        assertTrue(deniedByUser(granted = false, anyRationale = true))
    }

    @Test
    fun `allowed is not a denial`() {
        assertFalse(deniedByUser(granted = true, anyRationale = false))
    }
}
