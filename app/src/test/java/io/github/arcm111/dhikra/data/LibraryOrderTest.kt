package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The library's collections by title; the reminders in the mushaf's order. */
class LibraryOrderTest {

    private fun dua(id: String, title: String, reminder: Boolean = false) =
        LibraryEntry(id = id, type = ItemType.DUA, title = title, text = "نص", reminder = reminder)

    private fun quran(id: String, ref: QuranRef) =
        LibraryEntry(id = id, type = ItemType.QURAN, title = id, text = "", quran = ref, reminder = true)

    @Test
    fun collections_byTitle_whateverTheHamza() {
        val library = Library(listOf(dua("c", "دعاء الكرب"), dua("a", "أذكار الصباح"), dua("b", "اللهم بارك")))
        // «أ» reads as «ا»: «أذكار» before «اللهم», both before «دعاء».
        assertEquals(listOf("a", "b", "c"), library.ofType(ItemType.DUA).map { it.id })
    }

    @Test
    fun reminders_quranOnly_inTheMushafsOrder() {
        val library = Library(
            listOf(
                dua("z", "ذكر", reminder = true),
                quran("baqarah_257", QuranRef(2, 257)),
                quran("fatiha", QuranRef(1, 1)),
                quran("baqarah_255", QuranRef(2, 255)),
                dua("y", "تسبيح", reminder = true),
            )
        )
        // Reminders are ayat: texts of the other collections marked before are left out.
        assertEquals(listOf("fatiha", "baqarah_255", "baqarah_257"), library.reminders.map { it.id })
    }
}
