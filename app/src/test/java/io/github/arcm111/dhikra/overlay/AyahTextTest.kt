package io.github.arcm111.dhikra.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class AyahTextTest {
    @Test
    fun pauseSignsAreNotWords_andStayWithTheWordBefore() {
        val ayah = AyahText.of("ٱللَّهُ لَآ إِلَـٰهَ إِلَّا هُوَ ۚ ٱلْحَىُّ ٱلْقَيُّومُ")
        assertEquals(7, ayah.words.size)
        assertEquals("ٱلْحَىُّ", ayah.text.substring(ayah.words[5]))
        assertEquals("ۚ", ayah.text.substring(ayah.signs.single()))
        assertEquals('\u00A0', ayah.text[ayah.signs.single().first - 1])
    }

    @Test
    fun theHizbSignStaysWithTheWordAfter() {
        val ayah = AyahText.of("۞ إِنَّ ٱللَّهَ")
        assertEquals(listOf("إِنَّ", "ٱللَّهَ"), ayah.words.map { ayah.text.substring(it) })
        assertEquals('\u00A0', ayah.text[1])
    }
}
