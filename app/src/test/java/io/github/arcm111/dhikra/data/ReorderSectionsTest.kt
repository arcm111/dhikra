package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Tiles moved in a prayer time's grid: each takes the time of the place it is put in. */
class ReorderSectionsTest {

    private val fajr = ProgramSection(id = "a", title = "بعد الفجر", reminderMinutes = 5 * 60, anchor = SectionAnchor(Prayer.FAJR, 10))
    private val morning = ProgramSection(id = "b", title = "أذكار الصباح", reminderMinutes = 5 * 60 + 15)
    private val dhuhr = ProgramSection(id = "c", title = "بعد الظهر", reminderMinutes = 12 * 60)
    private val program = Program(id = "p", name = "p", sections = listOf(fajr, dhuhr, morning))

    @Test
    fun movedFirst_takesTheFirstPlacesTime_andTheOtherTheSecond() {
        val moved = program.reorderSections(before = listOf("a", "b"), after = listOf("b", "a"))
        val byId = moved.sections.associateBy { it.id }
        assertEquals(fajr.anchor, byId.getValue("b").anchor)
        assertEquals(5 * 60, byId.getValue("b").reminderMinutes)
        assertEquals(null, byId.getValue("a").anchor)
        assertEquals(5 * 60 + 15, byId.getValue("a").reminderMinutes)
        // Titles and steps stay; the program's order follows; the others untouched.
        assertEquals("أذكار الصباح", byId.getValue("b").title)
        assertEquals(listOf("b", "c", "a"), moved.sections.map { it.id })
        assertEquals(dhuhr, byId.getValue("c"))
    }

    @Test
    fun sameMinute_theProgramsOrderSaysWhichFirst() {
        val untimed = program.copy(sections = listOf(fajr.copy(anchor = null, reminderMinutes = null), morning.copy(reminderMinutes = null)))
        assertEquals(listOf("b", "a"), untimed.reorderSections(listOf("a", "b"), listOf("b", "a")).sections.map { it.id })
    }

    @Test
    fun notTheSameSections_nothingChanges() {
        assertSame(program, program.reorderSections(listOf("a", "b"), listOf("a", "c")))
    }
}
