package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepSearchTest {
    private fun entry(id: String, type: ItemType, title: String, text: String = "", quran: QuranRef? = null, reminder: Boolean = false) =
        LibraryEntry(id = id, type = type, title = title, text = text, quran = quran, reminder = reminder)

    private val library = Library(
        entries = listOf(
            entry("seek", ItemType.DHIKR, "الاستغفار", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ"),
            entry("tasbih", ItemType.DHIKR, "التسبيح", "سُبْحَانَ اللَّهِ"),
            entry("dua", ItemType.DUA, "دعاء التوبة", "رَبِّ اغْفِرْ لِي"),
            entry("mulk", ItemType.QURAN, "قبل النوم", "تَبَـٰرَكَ", QuranRef(67, 1, 30)),
            entry("note", ItemType.DHIKR, "تذكير", "سبحان", reminder = true),
        ),
        groups = listOf(LibraryGroup("g", ItemType.DHIKR, "أذكار الصباح", items = listOf(GroupItem("tasbih", 33)))),
        blocks = listOf(LibraryBlock("b", "بعد الصلاة")),
    )
    private val hisn = listOf(
        StepSource.Text(entry("hisn_1", ItemType.DHIKR, "أذكار النوم", "باسمك ربي وضعت جنبي"), 3, outside = true),
        // The same words as the library's own.
        StepSource.Text(entry("hisn_2", ItemType.DHIKR, "الذكر", "سبحان الله"), 100, outside = true),
        StepSource.Text(entry("hisn_3", ItemType.DUA, "دعاء الكرب", "لا إله إلا الله العظيم"), 1, outside = true),
    )
    private fun surah(number: Int, name: String) = Surah(number, name, Quran.ayahCount(number)).let {
        it to StepSource.Text(entry("quran_sura_$number", ItemType.QURAN, "سورة $name", quran = QuranRef(number, 1, it.ayahCount)), outside = true)
    }
    private val surahs = listOf(surah(2, "البَقَرَة"), surah(67, "المُلك"), surah(68, "القَلَم"))
    private val search = StepSearch(library, hisn, surahs)

    private fun keys(list: List<StepSource>) = list.map { it.key.substringAfter(':') }

    @Test fun `nothing typed lists the library alone`() {
        val all = search.find("", StepFilter.ALL)
        assertEquals(setOf("seek", "tasbih", "dua", "mulk", "g", "b"), keys(all.library).toSet())
        assertTrue(all.hisn.isEmpty() && all.surahs.isEmpty())
    }

    @Test fun `marks and hamza forms don't matter`() {
        assertEquals(listOf("seek"), keys(search.find("استغفر", StepFilter.ALL).library))
        assertEquals(listOf("seek"), keys(search.find("أَسْتَغْفِرُ", StepFilter.ALL).library))
        assertEquals(listOf("quran_sura_2"), keys(search.find("البقره", StepFilter.ALL).surahs))
    }

    @Test fun `titles come first`() {
        val found = keys(StepSearch(library.copy(entries = library.entries + entry("z", ItemType.DUA, "آخر", "سبحان التسبيح"))).find("التسبيح", StepFilter.ALL).library)
        assertEquals("tasbih", found.first())
        assertTrue("z" in found)
    }

    @Test fun `every word typed must be there, in any order`() {
        assertEquals(listOf("hisn_1"), keys(search.find("النوم جنبي", StepFilter.ALL).hisn))
        assertTrue(search.find("النوم الكرب", StepFilter.ALL).isEmpty)
    }

    @Test fun `what the library has is not listed twice`() {
        val found = search.find("سبحان الله", StepFilter.ALL)
        assertEquals(listOf("tasbih"), keys(found.library))
        assertTrue(found.hisn.isEmpty())
        val kept = StepSearch(library.upsert(hisn[0].entry), hisn, surahs)
        val sleep = kept.find("جنبي", StepFilter.ALL)
        assertTrue(sleep.hisn.isEmpty())
        assertEquals(3, (sleep.library.single() as StepSource.Text).count)
    }

    @Test fun `the library's own text stands for a whole surah`() {
        val found = search.find("الملك", StepFilter.ALL)
        assertEquals(listOf("mulk"), keys(found.surahs))
        assertEquals(false, found.surahs.single().outside)
        assertEquals(listOf("mulk"), keys(search.find("67", StepFilter.ALL).surahs))
        // Listed once when its own title matches too.
        val both = search.find("", StepFilter.QURAN)
        assertEquals(listOf("mulk"), keys(both.library))
        assertEquals(listOf("quran_sura_2", "quran_sura_68"), keys(both.surahs))
    }

    @Test fun `a surah's text since changed is not replaced`() {
        val changed = library.upsert(entry("quran_sura_2", ItemType.QURAN, "آية الكرسي", quran = QuranRef(2, 255)))
        val source = StepSearch(changed, hisn, surahs).find("البقرة", StepFilter.QURAN).surahs.single()
        assertNotEquals("quran_sura_2", source.entry.id)
        assertEquals(QuranRef(2, 1, 286), source.entry.quran)
    }

    @Test fun `a number is a surah's, not a reference in the sources`() {
        val cited = hisn + StepSource.Text(entry("hisn_9", ItemType.DUA, "دعاء", "نص").copy(description = "البخاري 6768"), outside = true)
        val found = StepSearch(library, cited, surahs).find("٦٧", StepFilter.ALL)
        assertTrue(found.hisn.isEmpty() && found.library.isEmpty())
        assertEquals(listOf("mulk"), keys(found.surahs))
        assertTrue(found.surahsFirst)
    }

    @Test fun `one kind at a time`() {
        assertEquals(listOf("hisn_3"), keys(search.find("", StepFilter.DUA).hisn))
        assertEquals(listOf("dua"), keys(search.find("", StepFilter.DUA).library))
        assertEquals(listOf("g"), keys(search.find("", StepFilter.GROUPS).library))
        assertEquals(listOf("b"), keys(search.find("الصلاة", StepFilter.BLOCKS).library))
        // A group is found by its texts too.
        assertEquals(listOf("g"), keys(search.find("التسبيح", StepFilter.GROUPS).library))
    }
}
