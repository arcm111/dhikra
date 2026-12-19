package io.github.arcm111.dhikra.recitation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordClockTest {

    /** Two ayat of words as long as each other, then another surah. */
    private val index = QuranIndex(
        listOf(
            IndexedAyah(2, 1, "بتث بجد برز بسص بضط بعغ"),
            IndexedAyah(2, 2, "فقك فلم فنه"),
            IndexedAyah(3, 1, "كتب كرم كلم"),
        )
    )
    private val clock = WordClock(index)

    /** The first [count] words heard, one each half second from 1 s on; the sound heard to its end. */
    private fun hear(count: Int, to: Float = 1f + (count - 1) * 0.5f + 0.3f) =
        clock.hear(List(count) { HeardWord(it, 1f + it * 0.5f) }, to)

    private fun at(time: Float, quiet: Boolean = false) = clock.wordAt(time, quiet)

    @Test
    fun goesOnAtThePaceOfTheWordsBefore() {
        assertNull(at(1f))
        hear(3) // The third at 2 s.
        assertEquals(2, at(2.3f))
        assertEquals(3, at(2.6f))
        assertEquals(4, at(3.1f))
        // Never further than three words ahead of the voice heard.
        assertEquals(5, at(9f))
    }

    @Test
    fun waitsInThePauses() {
        hear(3)
        assertEquals(2, at(2.1f))
        for (t in 22..60) assertEquals(2, at(t / 10f, quiet = true))
        assertEquals(2, at(6.1f))
        assertEquals(3, at(6.6f))
    }

    @Test
    fun anAyahsEnd_waitsForTheVoiceToComeBack() {
        hear(6) // The ayah's last word at 3.5 s.
        assertEquals(5, at(3.8f))
        assertEquals(5, at(5f))
        for (t in 51..60) assertEquals(5, at(t / 10f, quiet = true))
        assertEquals(6, at(6.1f))
        assertEquals(7, at(6.7f))
    }

    @Test
    fun aSurahsEnd_isNotPassed() {
        clock.hear(listOf(HeardWord(7, 1f), HeardWord(8, 1.5f)), 1.8f)
        for (t in 20..25) at(t / 10f, quiet = true)
        assertEquals(8, at(2.6f))
        assertEquals(8, at(9f))
    }

    @Test
    fun oneWordTooFar_waitsForTheVoice_moreGoesBack() {
        hear(3)
        assertEquals(3, at(2.6f))
        // Heard to 2.9 s without the fourth: it had not begun.
        hear(3, to = 2.9f)
        assertEquals(3, at(2.5f))
        assertEquals(5, at(3.7f))
        // The reciter repeats from the second word.
        clock.hear(listOf(HeardWord(1, 3.6f)), 3.8f)
        assertEquals(1, at(3.8f))
    }

    @Test
    fun loudness_isNextToTheVoice() {
        val loudness = Loudness()
        assertFalse(loudness.quiet(0.1f))
        assertTrue(loudness.quiet(0.01f))
        assertFalse(loudness.quiet(0.05f))
        // Digital silence stays quiet, however long.
        repeat(80) { assertTrue(loudness.quiet(ShortArray(3200), 3200)) }
        assertFalse(loudness.quiet(0.01f))
    }

    @Test
    fun longerWords_takeLonger() {
        fun length(word: String) = QuranIndex(listOf(IndexedAyah(1, 1, word))).length(0)
        assertTrue(length("مِن") < length("كَتَبَ"))
        assertTrue(length("جَآءَ") > 2 * length("كَتَبَ") - 1)
        assertTrue(length("إِنَّ") > length("عَنْ") + 2)
    }
}
