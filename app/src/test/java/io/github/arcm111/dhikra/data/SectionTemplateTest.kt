package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Templates: a prayer template's prayer first, sections started from them, kept with the program. */
class SectionTemplateTest {

    private val dua = LibraryEntry(id = "dua", type = ItemType.DUA, title = "دعاء", text = "اللهم")
    private val library = Library(entries = listOf(dua))
    private val duaStep = ProgramItem(id = "d", type = ItemType.DUA, entryId = "dua")
    private val dhikr = ProgramItem(id = "t", type = ItemType.TASK, title = "التسبيح")

    private fun template(forPrayer: Boolean, vararg items: ProgramItem) =
        SectionTemplate(ProgramSection(id = "tp", title = "أذكار بعد الصلاة", icon = "📿", items = items.toList()), forPrayer)

    @Test
    fun aPrayerTemplateGetsThePrayerFirst() {
        val items = template(true, duaStep, dhikr).withPrayerFirst().section.items
        assertEquals(3, items.size)
        assertEquals(ItemType.TASK, items[0].type)
        assertEquals("الصلاة", items[0].title)
        assertTrue(items[0].isPrayerItself())
        assertEquals(listOf("d", "t"), items.drop(1).map { it.id })
    }

    @Test
    fun aPrayerAlreadyThereIsMovedFirstNotAddedAgain() {
        val prayer = ProgramItem(id = "p", type = ItemType.TASK, title = "صلاة العصر")
        val items = template(true, duaStep, prayer).withPrayerFirst().section.items
        assertEquals(listOf("p", "d"), items.map { it.id })
    }

    @Test
    fun aGeneralTemplateIsLeftAsItIs() {
        val general = template(false, duaStep, dhikr)
        assertEquals(general, general.withPrayerFirst())
    }

    @Test
    fun aSectionFromAPrayerTemplateGetsItsPrayersTaskAndItsTime() {
        val blank = ProgramSection(title = "", reminderMinutes = 15 * 60 + 30, anchor = SectionAnchor(Prayer.ASR))
        val section = template(true, duaStep).withPrayerFirst().startSection(blank)
        assertEquals("أذكار بعد الصلاة", section.title)
        assertEquals("📿", section.icon)
        assertEquals(SectionAnchor(Prayer.ASR), section.anchor)
        assertEquals("صلاة العصر", section.items[0].title)
        assertEquals("dua", section.items[1].entryId)
        // Its own ids: its progress its own.
        assertNotEquals("d", section.items[1].id)
        assertEquals(blank.id, section.id)
    }

    @Test
    fun thePrayersTaskIsInTheLanguageOfTheTemplatesPrayer() {
        val blank = ProgramSection(title = "", anchor = SectionAnchor(Prayer.ASR))
        val latinTitle = SectionTemplate(ProgramSection(title = "After prayer", items = listOf(ProgramItem(type = ItemType.TASK, title = "الصلاة"))), true)
        assertEquals("صلاة العصر", latinTitle.startSection(blank).items[0].title)
        val english = SectionTemplate(ProgramSection(title = "After prayer"), true).withPrayerFirst()
        assertEquals("Asr prayer", english.startSection(blank).items[0].title)
    }

    @Test
    fun aSectionFromAGeneralTemplateHasJustItsSteps() {
        val blank = ProgramSection(title = "")
        val section = template(false, duaStep, dhikr).startSection(blank)
        assertEquals(listOf("dua", ""), section.items.map { it.entryId })
        assertEquals("التسبيح", section.items[1].title)
        assertNull(section.anchor)
    }

    @Test
    fun templatesAreStoredAndExportedWithTheProgram() {
        val program = Program(id = "p1", name = "برنامجي", templates = listOf(template(true, duaStep).withPrayerFirst(), template(false, dhikr).let { it.copy(section = it.section.copy(id = "tg")) }))
        val store = ProgramJson.decodeStore(ProgramJson.encodeStore(ProgramStore(listOf(program), "p1", library)))
        val read = store.active.templates
        assertEquals(listOf(true, false), read.map { it.forPrayer })
        assertEquals("الصلاة", read[0].section.items[0].title)
        assertEquals("dua", read[0].section.items[1].entryId)
        assertTrue(store.active.sections.isEmpty())
        val exported = ProgramJson.decode(ProgramJson.encode(ProgramBundle(program, library))).program
        assertEquals(2, exported.templates.size)
        // An older file, without templates, reads as before.
        assertTrue(ProgramJson.decode(ProgramJson.encode(ProgramBundle(program.copy(templates = emptyList()), library))).program.templates.isEmpty())
    }

    @Test
    fun aTemplateCountsAsReadingTheLibrary() {
        val program = Program(name = "p", templates = listOf(template(false, duaStep)))
        assertEquals(1, program.usages("dua"))
        assertFalse(program.withoutEntry("dua").templates.single().section.items.any { it.entryId == "dua" })
        assertEquals(0, program.upsertTemplate(template(false)).removeTemplate("tp").templates.size)
    }

    @Test
    fun aSectionFromATemplateReadsTheSameSubsection() {
        val step = ProgramItem(id = "b", type = ItemType.HEADING, blockId = "after_prayer")
        val section = template(false, step).startSection(ProgramSection(title = ""))
        assertEquals("after_prayer", section.items.single().blockId)
        assertNotEquals("b", section.items.single().id)
    }

    @Test
    fun aProgramsCopyHasItsTemplatesWithIdsOfTheirOwn() {
        val original = Program(name = "أ", sections = listOf(ProgramSection(id = "s", title = "س", items = listOf(dhikr))), templates = listOf(template(true, dhikr, duaStep)))
        val copy = original.duplicate("ب")
        assertEquals("ب", copy.name)
        assertNotEquals(original.id, copy.id)
        assertTrue(copy.ids.none { it in original.ids })
        val (from, to) = original.templates.single() to copy.templates.single()
        assertEquals(from.section.title, to.section.title)
        assertTrue(to.forPrayer)
        assertNotEquals(from.id, to.id)
        assertEquals(from.section.items.map { it.copy(id = "") }, to.section.items.map { it.copy(id = "") })
        assertTrue(to.section.items.none { item -> from.section.items.any { it.id == item.id } })
    }
}
