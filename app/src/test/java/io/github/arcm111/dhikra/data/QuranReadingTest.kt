package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranReadingTest {

    @Test
    fun aSurah_isListedUnderItsLetter_withoutAl() {
        assertEquals('ب', QuranReading.indexLetter("البقرة"))
        assertEquals('ف', QuranReading.indexLetter("الفاتحة"))
        assertEquals('ا', QuranReading.indexLetter("آل عمران"))
        assertEquals('ا', QuranReading.indexLetter("الأنعام"))
        assertEquals('ي', QuranReading.indexLetter("يونس"))
        assertEquals('ه', QuranReading.indexLetter("هود"))
    }

    @Test
    fun theIndex_isInTheAlphabetsOrder_andTheQuransWithin() {
        val surahs = listOf(Surah(2, "البقرة", 286), Surah(3, "آل عمران", 200), Surah(6, "الأنعام", 165), Surah(1, "الفاتحة", 7), Surah(10, "يونس", 109))
        val index = QuranReading.byLetter(surahs)
        assertEquals(listOf('ا', 'ب', 'ف', 'ي'), index.map { it.first })
        assertEquals(listOf(3, 6), index.first().second.map { it.number })
    }

    @Test
    fun aBookmark_toggles() {
        val place = QuranPlace(2, 5)
        val once = QuranReading.toggled(emptyList(), place, 1L)
        assertEquals(listOf(place), once.map { it.place })
        assertTrue(QuranReading.toggled(once, place, 2L).isEmpty())
    }

    @Test
    fun aSurah_isFound_byNameOrNumber() {
        val baqarah = Surah(2, "البقرة", 286)
        listOf("البقرة", "بقرة", "بقره", "سورة البقرة", "بق", "2", "٢").forEach { assertTrue(it, QuranReading.matches(baqarah, it)) }
        assertTrue(QuranReading.matches(Surah(3, "آل عمران", 200), "ال عمران"))
        assertTrue(QuranReading.matches(Surah(6, "الأنعام", 165), "انعام"))
        assertEquals(false, QuranReading.matches(baqarah, "نساء"))
        assertEquals(false, QuranReading.matches(baqarah, "3"))
        assertTrue(QuranReading.matches(Surah(23, "المؤمنون", 118), "2"))
    }
}
