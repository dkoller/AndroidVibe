package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.dnd.dndScopeNote
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DndScopeTest {
    @Test
    fun `before Android 15 the buttons switch the phone's Do not disturb`() {
        assertNull(dndScopeNote(34))
    }

    @Test
    fun `from Android 15 the screen says Off only ends AndroidVibe's own mode`() {
        val note = dndScopeNote(35)
        assertNotNull(note)
        assertTrue(note!!.contains("AndroidVibe turned on"))
        assertNotNull(dndScopeNote(36))
    }
}
