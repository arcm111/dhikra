package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryLocksTest {
    private val builtIn = Library(
        entries = listOf(LibraryEntry(id = "ayat_al_kursi", type = ItemType.QURAN, title = "آية الكرسي", text = "…")),
        groups = listOf(LibraryGroup(id = "group_muawwidhat", type = ItemType.QURAN, title = "المعوذات")),
    )

    @Test
    fun theAppsOwnTextsAreLocked_theUsersAreNot() {
        assertTrue(LibraryLocks.isLockedEntry("ayat_al_kursi", builtIn))
        assertTrue(LibraryLocks.isLockedEntry("hisn_123", builtIn))
        assertFalse(LibraryLocks.isLockedEntry("a1b2c3d4e5f6", builtIn))
        assertTrue(LibraryLocks.isLockedGroup("group_muawwidhat", builtIn))
        assertTrue(LibraryLocks.isLocked("group:group_muawwidhat", builtIn))
        assertTrue(LibraryLocks.isLocked("entry:hisn_7", builtIn))
        assertFalse(LibraryLocks.isLocked("entry:mine", builtIn))
    }

    @Test
    fun aCopyIsTheUsersOwn_withTheSameWords() {
        val original = builtIn.entries.single()
        val copy = LibraryLocks.copyOf(original) { "$it (نسخة)" }
        assertNotEquals(original.id, copy.id)
        assertEquals("آية الكرسي (نسخة)", copy.title)
        assertEquals(original.text, copy.text)
        assertEquals(original.type, copy.type)
        assertFalse(LibraryLocks.isLockedEntry(copy.id, builtIn))
    }
}
