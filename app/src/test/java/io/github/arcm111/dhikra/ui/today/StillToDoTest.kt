package io.github.arcm111.dhikra.ui.today

import io.github.arcm111.dhikra.data.ProgramSection
import org.junit.Assert.assertEquals
import org.junit.Test

class StillToDoTest {

    private fun section(id: String, minutes: Int?) = ProgramSection(id = id, title = id, reminderMinutes = minutes)

    private val day = listOf(
        section("evening", 20 * 60),
        section("morning", 6 * 60),
        section("untimed", null),
        section("noon", 12 * 60),
        section("afternoon", 15 * 60),
    )

    private fun ids(due: Set<String>, done: Set<String> = emptySet()) =
        buildDayTimeline(day, null, 13 * 60).stillToDo(due) { it.id !in done }
            .let { rest -> rest.unfinished.map { it.id } to rest.later.map { it.id } }

    @Test
    fun passedThenUntimedAndTheOnesToCome() {
        assertEquals(listOf("morning", "untimed") to listOf("afternoon", "evening"), ids(due = setOf("noon")))
    }

    @Test
    fun theOnesDoneAreLeftOut() {
        assertEquals(listOf("untimed") to listOf("evening"), ids(due = setOf("noon"), done = setOf("morning", "afternoon")))
    }
}
