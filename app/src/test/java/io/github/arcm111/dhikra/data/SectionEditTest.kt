package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionEditTest {
    private val ayat = LibraryEntry(id = "e1", type = ItemType.DUA, title = "Dua A", text = "a")
    private val other = LibraryEntry(id = "e2", type = ItemType.DUA, title = "Dua B", text = "b")
    private val group = LibraryGroup(id = "g1", type = ItemType.DUA, title = "Morning", items = listOf(GroupItem("e1"), GroupItem("e2")))
    private val library = Library(listOf(ayat, other), listOf(group))

    private val here = ProgramSection(
        id = "s1",
        title = "Here",
        items = listOf(
            ProgramItem(id = "i1", type = ItemType.DUA, entryId = "e1"),
            ProgramItem(id = "i2", type = ItemType.DUA, groupId = "g1"),
        ),
    )
    private val elsewhere = ProgramSection(
        id = "s2",
        title = "Elsewhere",
        items = listOf(
            ProgramItem(id = "j1", type = ItemType.DUA, groupId = "g1"),
            ProgramItem(id = "j2", type = ItemType.DUA, entryId = "e1"),
        ),
    )
    private val programs = listOf(Program(name = "P", sections = listOf(here, elsewhere)))
    private var ids = 0
    private val freshId = { "new${++ids}" }

    @Test
    fun unchangedAndNewContentIsNotShared() {
        val added = LibraryEntry(id = "e9", type = ItemType.DUA, title = "New", text = "n")
        val edit = SectionEdit(here, entries = listOf(ayat, added))
        assertTrue(edit.sharedImpact(library, programs).isEmpty)
    }

    @Test
    fun countsEachOtherStepOnce() {
        // e1 is read by j2 directly and by j1 through g1; g1 by j1.
        val edit = SectionEdit(here, entries = listOf(ayat.copy(text = "changed")), groups = listOf(group.copy(title = "Evening")))
        val impact = edit.sharedImpact(library, programs)
        assertEquals(2, impact.changes.size)
        assertEquals(2, impact.changes.first { !it.isGroup }.steps)
        assertEquals(1, impact.changes.first { it.isGroup }.steps)
        assertEquals(2, impact.steps)
    }

    @Test
    fun theEditedSectionItselfIsNotCounted() {
        val alone = Program(name = "P", sections = listOf(here))
        val edit = SectionEdit(here, entries = listOf(ayat.copy(text = "changed")))
        assertTrue(edit.sharedImpact(library, listOf(alone)).isEmpty)
    }

    @Test
    fun copiesKeepTheOriginalsForOtherSections() {
        val edit = SectionEdit(here, entries = listOf(ayat.copy(text = "changed")))
        val copied = edit.withCopiesOfShared(library, programs, copyTitle = { "$it (copy)" }, newId = freshId)
        val after = copied.libraryAfter(library)

        // The original text is untouched.
        assertEquals("a", after.entry("e1")!!.text)
        // The single step reads a copy with the edits, under a copy's title.
        val single = copied.section.items.first { it.id == "i1" }
        assertNotEquals("e1", single.entryId)
        assertEquals("changed", after.entry(single.entryId)!!.text)
        assertEquals("Dua A (copy)", after.entry(single.entryId)!!.title)
        // The group, read elsewhere too, is copied to read the new text; the original still reads e1.
        val groupStep = copied.section.items.first { it.id == "i2" }
        assertNotEquals("g1", groupStep.groupId)
        assertEquals(listOf(single.entryId, "e2"), after.group(groupStep.groupId)!!.items.map { it.entryId })
        assertEquals(listOf("e1", "e2"), after.group("g1")!!.items.map { it.entryId })
    }

    @Test
    fun aRenamedCopyKeepsItsNewTitle() {
        val edit = SectionEdit(here, entries = listOf(ayat.copy(title = "Mine", text = "changed")))
        val copied = edit.withCopiesOfShared(library, programs, copyTitle = { "$it (copy)" }, newId = freshId)
        val single = copied.section.items.first { it.id == "i1" }
        assertEquals("Mine", copied.libraryAfter(library).entry(single.entryId)!!.title)
    }

    @Test
    fun aGroupOnlyThisSectionReadsIsChangedInPlace() {
        val alone = listOf(Program(name = "P", sections = listOf(here, elsewhere.copy(items = listOf(elsewhere.items[1])))))
        val edit = SectionEdit(here, groups = listOf(group.copy(required = 1)))
        val copied = edit.withCopiesOfShared(library, alone, copyTitle = { "$it (copy)" }, newId = freshId)
        assertEquals("g1", copied.section.items.first { it.id == "i2" }.groupId)
        assertEquals(1, copied.libraryAfter(library).group("g1")!!.required)
    }

    @Test
    fun applyToSavesSectionAndLibraryTogether() {
        val bundle = ProgramBundle(programs.first(), library)
        val renamed = here.copy(title = "Renamed")
        val saved = SectionEdit(renamed, entries = listOf(other.copy(text = "B!"))).applyTo(bundle)
        assertEquals("Renamed", saved.program.section("s1")!!.title)
        assertEquals("B!", saved.library.entry("e2")!!.text)
        assertEquals(2, saved.program.sections.size)
    }

    @Test
    fun copiesKeepTheSubsectionsChangedAndMade() {
        val stored = LibraryBlock(id = "b1", title = "Old")
        val base = library.copy(blocks = listOf(stored))
        val made = LibraryBlock(id = "b2", title = "Made", items = listOf(
            ProgramItem(id = "x", type = ItemType.DUA, entryId = "e1"),
            ProgramItem(id = "y", type = ItemType.DUA, groupId = "g1"),
        ))
        val section = here.copy(items = listOf(ProgramItem(id = "h", type = ItemType.HEADING, blockId = "b2")))
        val edit = SectionEdit(section, entries = listOf(ayat.copy(text = "changed")), blocks = listOf(stored.copy(title = "New"), made))
        val after = edit.withCopiesOfShared(base, programs, copyTitle = { "$it (copy)" }, newId = freshId).libraryAfter(base)
        assertEquals("New", after.block("b1")!!.title)
        val (single, grouped) = after.block("b2")!!.items
        assertEquals("changed", after.entry(single.entryId)!!.text)
        assertEquals(single.entryId, after.group(grouped.groupId)!!.items.first().entryId)
        assertEquals("a", after.entry("e1")!!.text)
    }

    @Test
    fun textsReadThroughSubsectionsAndTemplatesAreShared() {
        val block = LibraryBlock(id = "b", title = "Block", items = listOf(
            ProgramItem(id = "x", type = ItemType.DUA, entryId = "e1"),
            ProgramItem(id = "y", type = ItemType.DUA, groupId = "g1"),
        ))
        val base = library.copy(blocks = listOf(block))
        fun reader(id: String) = ProgramSection(id = id, title = id, items = listOf(ProgramItem(id = "$id-b", type = ItemType.HEADING, blockId = "b")))
        val edit = SectionEdit(here, entries = listOf(ayat.copy(text = "changed")))
        fun steps(program: Program) = edit.sharedImpact(base, listOf(program)).steps

        assertEquals(0, steps(Program(name = "P", sections = listOf(here))))
        // Its text and its group, in each of the two sections.
        val both = Program(name = "P", sections = listOf(here, reader("s3"), reader("s4")))
        assertEquals(4, steps(both))
        assertEquals(2, steps(Program(name = "P", sections = listOf(here), templates = listOf(SectionTemplate(reader("t"), false)))))
        // A copy for this section leaves the subsection as it was.
        val after = edit.withCopiesOfShared(base, listOf(both), copyTitle = { "$it (copy)" }, newId = freshId).libraryAfter(base)
        assertEquals("a", after.entry("e1")!!.text)
        assertEquals(block, after.block("b"))
        // Places: here's step, the group, and the subsection's step (once, however many read it).
        assertEquals(3, listOf(both).entryPlaces("e1", base))
        assertEquals(2, listOf(both).groupPlaces("g1", base))
    }
}

class NoticeStepTest {
    private val legacy = """
        { "format": "dhikra.store", "version": 1, "active": "p",
          "library": [], "programs": [ { "id": "p", "name": "P", "sections": [
            { "id": "s1", "title": "S", "notices": [ { "kind": "warning", "text": "Mind the time" }, { "kind": "info", "text": "Read slowly" } ],
              "items": [ { "id": "t1", "type": "task", "text": "Pray" } ] } ] } ] }
    """.trimIndent()

    @Test
    fun legacyMessagesBecomeStepsOnTopWithStableIds() {
        val section = ProgramJson.decodeStore(legacy).active.sections.single()
        assertTrue(section.notices.isEmpty())
        assertEquals(listOf(ItemType.NOTICE, ItemType.NOTICE, ItemType.TASK), section.items.map { it.type })
        assertEquals(listOf("s1-notice-0", "s1-notice-1"), section.items.take(2).map { it.id })
        assertEquals(NoticeKind.WARNING, section.items[0].kind)
        assertEquals("Read slowly", section.items[1].text)
        // Read twice, the same ids: the program stays the same program.
        assertEquals(section, ProgramJson.decodeStore(legacy).active.sections.single())
    }

    @Test
    fun messageStepsAreNotCountedAndRoundTrip() {
        val store = ProgramJson.decodeStore(legacy)
        val section = store.active.sections.single()
        assertEquals(1, section.trackableItems.size)
        assertEquals(0, section.items[0].target)
        val again = ProgramJson.decodeStore(ProgramJson.encodeStore(store)).active.sections.single()
        assertEquals(section.items, again.items)
    }
}
