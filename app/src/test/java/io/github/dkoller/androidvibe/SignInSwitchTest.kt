package io.github.dkoller.androidvibe

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInSwitchTest {
    @Test
    fun `sign-in is off without a web client id`() {
        assertFalse(isSignInEnabled(""))
        assertFalse(isSignInEnabled("  "))
    }

    @Test
    fun `sign-in is on with a web client id`() {
        assertTrue(isSignInEnabled("123.apps.googleusercontent.com"))
    }
}
