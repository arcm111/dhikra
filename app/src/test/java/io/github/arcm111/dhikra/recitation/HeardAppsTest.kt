package io.github.arcm111.dhikra.recitation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeardAppsTest {
    @Test
    fun playersAndQuranAppsComeFirst() {
        assertTrue(HeardApps.likely("org.mozilla.firefox", "Firefox", plays = true))
        assertTrue(HeardApps.likely("com.quran.labs.androidquran", "Quran", plays = false))
        assertTrue(HeardApps.likely("com.example.reader", "القرآن الكريم", plays = false))
        assertFalse(HeardApps.likely("com.example.notes", "Notes", plays = false))
    }
}
