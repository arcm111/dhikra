package io.github.arcm111.dhikra.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The day's Quran reading, counted in the mushaf's pages. */
class QuranWirdTest {

    private fun ayat(sura: Int, from: Int, to: Int) = QuranPages.indexOf(sura, from)..QuranPages.indexOf(sura, to)

    @Test
    fun theMushafsPages_startWhereTheyDo() {
        fun page(sura: Int, ayah: Int) = QuranPages.pageOf(QuranPages.indexOf(sura, ayah))
        assertEquals(1, page(1, 1))
        assertEquals(1, page(1, 7))
        assertEquals(2, page(2, 1))
        assertEquals(3, page(2, 6))
        assertEquals(42, page(2, 255))
        assertEquals(50, page(3, 1))
        assertEquals(293, page(18, 1))
        assertEquals(440, page(36, 1))
        assertEquals(562, page(67, 1))
        assertEquals(604, page(112, 1))
        assertEquals(604, page(114, 6))
        assertEquals(Quran.AYAH_COUNT - 1, QuranPages.indexOf(114, 6))
        // The whole Quran is all of them.
        assertEquals(604f, QuranPages.count(listOf(0 until Quran.AYAH_COUNT)), 0.001f)
    }

    @Test
    fun aDaysReading_addsUpToPages_eachAyahOnce() {
        // Al-Fatiha is a page; the next has five ayat.
        val fatiha = DayReading("d").with(ayat(1, 1, 7))
        assertEquals(10, fatiha.tenths)
        assertEquals(12, fatiha.with(ayat(2, 1, 1)).tenths)
        val read = fatiha.with(ayat(2, 1, 5))
        assertEquals(20, read.tenths)
        assertEquals(listOf(0..11), read.read)
        assertEquals(read, read.with(ayat(1, 3, 6)).with(ayat(2, 2, 4)))
        // Apart, then joined.
        val apart = DayReading("d").with(ayat(2, 3, 5)).with(ayat(1, 1, 7))
        assertEquals(2, apart.read.size)
        assertEquals(read.read, apart.with(ayat(2, 1, 2)).read)
        // Those read elsewhere on top.
        assertEquals(50, read.copy(byHand = 3).tenths)
    }

    @Test
    fun theTarget_isReached_onlyWhenSet() {
        val read = DayReading("d").with(ayat(1, 1, 7)).with(ayat(2, 1, 5))
        assertTrue(read.reaches(2))
        assertTrue(read.reaches(1))
        assertFalse(read.reaches(3))
        assertFalse(read.reaches(0))
        // Many parts of pages rounded: still the whole of them.
        val fifty = QuranPages.indexOf(3, 1)
        val everyOther = (0 until fifty step 2).fold(DayReading("d")) { day, i -> day.with(i..i) }
        val all = (1 until fifty step 2).fold(everyOther) { day, i -> day.with(i..i) }
        assertEquals(490, all.tenths)
        assertTrue(all.reaches(49))
    }

    @Test
    fun anotherDay_startsFromNothing() {
        val state = WirdState(5, DayReading("2026-12-28", listOf(0..6), 2))
        assertEquals(30, state.on("2026-12-28").tenths)
        assertEquals(DayReading("2026-12-29"), state.on("2026-12-29"))
    }

    @Test
    fun aDaysReading_isKept_andWhatIsNotOneLeftOut() {
        val day = DayReading("2026-12-29", listOf(0..6, 20..30), 4)
        assertEquals(day, DayReading.decode(JSONObject(day.encode().toString())))
        val odd = JSONObject("""{"day":"d","byHand":-2,"read":[[5,3],[9000,9001],[-1,4],"x",[10,12]]}""")
        assertEquals(DayReading("d", listOf(10..12)), DayReading.decode(odd))
    }
}
