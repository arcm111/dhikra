package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

/** The progress card's longer spans, from the days' records. */
class PeriodProgressTest {

    private fun summary(done: Int, total: Int) =
        ProgramSummary("p", "برنامج", listOf(SectionSummary("s", "قسم", null, done, total)))

    // 2026-11-27 is a Friday; the Arabic week starts on Saturday 2026-11-21.
    private val records = mapOf(
        "2026-11-21" to summary(5, 10),
        "2026-11-23" to summary(10, 10),
        "2026-11-27" to summary(0, 10),
        "2026-11-02" to summary(10, 10),
        "2026-03-15" to summary(2, 4),
    )

    @Test
    fun aWeek_isItsDaysUpToToday_eachAPart() {
        val week = periodProgress(ProgressPeriod.WEEK, "2026-11-27", Calendar.SATURDAY) { records[it] }
        assertEquals(15, week.done)
        assertEquals(30, week.total)
        assertEquals(3, week.days)
        assertEquals(7, week.parts.size)
        assertEquals(0.5f, week.parts[0]!!, 0f)
        assertNull(week.parts[1])
        assertEquals(1f, week.parts[2]!!, 0f)
        assertEquals(0f, week.parts[6]!!, 0f)
    }

    @Test
    fun aMonth_andAYear() {
        val month = periodProgress(ProgressPeriod.MONTH, "2026-11-27") { records[it] }
        assertEquals(30, month.parts.size)
        assertEquals(4, month.days)
        assertEquals(25, month.done)
        val year = periodProgress(ProgressPeriod.YEAR, "2026-11-27") { records[it] }
        assertEquals(12, year.parts.size)
        assertEquals(0.5f, year.parts[2]!!, 0f) // March
        assertEquals(25f / 40f, year.parts[10]!!, 1e-4f) // November
        assertNull(year.parts[0])
        assertNull(year.parts[11]) // December, to come
    }
}
