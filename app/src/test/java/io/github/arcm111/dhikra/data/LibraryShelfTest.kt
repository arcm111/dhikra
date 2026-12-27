package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryShelfTest {
    private fun text(id: String, type: ItemType, title: String, words: String = "", quran: QuranRef? = null, reminder: Boolean = false) =
        LibraryEntry(id = id, type = type, title = title, text = words, quran = quran, reminder = reminder)

    private val builtIn = Library(
        entries = listOf(text("d1", ItemType.DHIKR, "التسبيح", "سبحان الله"), text("q1", ItemType.QURAN, "آية الكرسي", quran = QuranRef(2, 255))),
        groups = listOf(LibraryGroup(id = "g1", type = ItemType.DHIKR, title = "أذكار الصباح", items = listOf(GroupItem("d1")))),
        blocks = listOf(LibraryBlock(id = "b1", title = "أذكار بعد الصلاة")),
    )
    private val library = builtIn.merge(
        Library(
            entries = listOf(
                text("mine", ItemType.DHIKR, "ذكري", "الحمد لله"),
                text("part", ItemType.QURAN, "رب أوزعني", quran = QuranRef(46, 15, word = 22)),
                text("rem", ItemType.QURAN, "تذكير", quran = QuranRef(3, 8), reminder = true),
            ),
            groups = listOf(LibraryGroup(id = "gm", type = ItemType.DHIKR, title = "مجموعتي", items = listOf(GroupItem("mine")))),
            blocks = listOf(LibraryBlock(id = "bm", title = "قسمي")),
        )
    )

    private fun dhikr(filter: ShelfFilter = ShelfFilter(), key: String = "") = library.shelf(ItemType.DHIKR, filter, ArabicText.searchKey(key), builtIn)

    @Test
    fun theUsersOwnAndTheAppsAreApart_groupsFirst() {
        assertEquals(Shelf(listOf("group:gm", "entry:mine"), listOf("group:g1", "entry:d1")), dhikr())
    }

    @Test
    fun filteredByKindAndSource() {
        assertEquals(Shelf(listOf("group:gm"), listOf("group:g1")), dhikr(ShelfFilter(ShelfKind.GROUPS)))
        assertEquals(Shelf(listOf("entry:mine"), listOf("entry:d1")), dhikr(ShelfFilter(ShelfKind.SINGLES)))
        assertEquals(Shelf(listOf("entry:mine"), emptyList()), dhikr(ShelfFilter(ShelfKind.SINGLES, ShelfSource.MINE)))
        assertEquals(Shelf(emptyList(), listOf("group:g1", "entry:d1")), dhikr(ShelfFilter(source = ShelfSource.DEFAULT)))
    }

    @Test
    fun aSearchFindsTexts_andTheGroupsReadingThem() {
        assertEquals(Shelf(emptyList(), listOf("group:g1", "entry:d1")), dhikr(key = "سبحان"))
        assertTrue(dhikr(key = "لا شيء كهذا").isEmpty)
    }

    @Test
    fun theQuransTab_isWholeAyatOnly_withoutReminders() {
        assertEquals(Shelf(emptyList(), listOf("entry:q1")), library.shelf(ItemType.QURAN, builtIn = builtIn))
    }

    @Test
    fun templates_ofSectionsAndSubsections() {
        val template = SectionTemplate(ProgramSection(id = "t", title = "قالبي", items = emptyList()), forPrayer = false)
        val bundle = ProgramBundle(Program(id = "p", name = "p", sections = emptyList(), templates = listOf(template)), library)
        val store = ProgramStore(listOf(Program(id = "x", name = "x", sections = emptyList())), "x", builtIn)
        fun ids(filter: ShelfFilter = ShelfFilter(), key: String = "") =
            bundle.templateShelf(filter, ArabicText.searchKey(key), store).let { shelf -> shelf.mine.map { it.id } to shelf.defaults.map { it.id } }
        assertEquals(listOf("t", "bm") to listOf("b1"), ids())
        assertEquals(listOf("t") to emptyList<String>(), ids(ShelfFilter(ShelfKind.SINGLES)))
        assertEquals(listOf("bm") to listOf("b1"), ids(ShelfFilter(ShelfKind.GROUPS)))
        assertEquals(listOf("t") to emptyList<String>(), ids(key = "قالبي"))
    }
}
