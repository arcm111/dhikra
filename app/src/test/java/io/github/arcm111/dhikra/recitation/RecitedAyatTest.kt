package io.github.arcm111.dhikra.recitation

import org.junit.Assert.assertEquals
import org.junit.Test

/** The ayat finished by a recitation, told from where it is heard. */
class RecitedAyatTest {

    private fun heard(vararg places: Pair<Int, Int>): List<Pair<Int, IntRange>> = RecitedAyat().let { ayat ->
        places.mapNotNull { (sura, ayah) -> ayat.at(RecitedPlace(sura, ayah, 1)) } + listOfNotNull(ayat.end())
    }

    @Test
    fun anAyah_isFinished_onceTheNextIsHeard() {
        assertEquals(listOf(2 to 255..255, 2 to 256..256), heard(2 to 255, 2 to 255, 2 to 256, 2 to 257))
        // A short one gone by between two places heard.
        assertEquals(listOf(55 to 1..2), heard(55 to 1, 55 to 3))
    }

    @Test
    fun aJump_orGoingBack_finishesNothing() {
        assertEquals(emptyList<Pair<Int, IntRange>>(), heard(2 to 10, 2 to 40, 2 to 38, 18 to 1))
    }

    @Test
    fun theNextSurah_finishesTheOneBefore_andSoDoesTheEnd() {
        assertEquals(listOf(112 to 3..3, 112 to 4..4, 113 to 1..1), heard(112 to 3, 112 to 4, 113 to 0, 113 to 1, 113 to 2))
        assertEquals(listOf(114 to 5..5, 114 to 6..6), heard(114 to 5, 114 to 6))
        assertEquals(emptyList<Pair<Int, IntRange>>(), heard(114 to 3))
    }
}
