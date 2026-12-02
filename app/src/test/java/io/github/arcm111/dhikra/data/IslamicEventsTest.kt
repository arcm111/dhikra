package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IslamicEventsTest {

    private fun on(month: Int, day: Int, weekday: Int = Calendar.SATURDAY, optional: Boolean = true) =
        IslamicEvents.on(month, day, weekday, optional)

    @Test
    fun arafah_isAnOccasionAndAFast() {
        val events = on(12, 9)
        assertTrue(IslamicEvent.ARAFAH in events)
        assertTrue(IslamicEvent.FAST_ARAFAH in events)
        assertTrue(IslamicEvent.FIRST_TEN in events)
    }

    @Test
    fun noFasting_onTheEidsAndTashriq_orInRamadan() {
        // 13 Dhu al-Hijjah: a White Day by number, but a day of Tashriq.
        assertEquals(listOf(IslamicEvent.TASHRIQ), on(12, 13, Calendar.MONDAY))
        assertEquals(listOf(IslamicEvent.EID_FITR), on(10, 1, Calendar.THURSDAY))
        assertEquals(listOf(IslamicEvent.EID_ADHA), on(12, 10, Calendar.MONDAY))
        assertTrue(on(9, 14, Calendar.MONDAY).isEmpty())
    }

    @Test
    fun theOptionalOnes_areMarked_andCanBeHidden() {
        assertEquals(EventKind.OBSERVED_BY_SOME, on(3, 12).single().kind)
        assertTrue(on(3, 12, optional = false).isEmpty())
        assertEquals(listOf(IslamicEvent.ISRA_MIRAJ), on(7, 27))
        // Mid-Sha'ban falls on a White Day too.
        assertEquals(listOf(IslamicEvent.MID_SHABAN, IslamicEvent.FAST_WHITE_DAYS), on(8, 15))
    }

    @Test
    fun theLastTen_oddNights() {
        assertEquals(listOf(21, 23, 25, 27, 29), (20..30).filter { IslamicEvent.ODD_NIGHT in on(9, it) })
        assertEquals(listOf(IslamicEvent.RAMADAN), on(9, 1))
    }

    @Test
    fun weeklyAndMonthlyFasts() {
        assertEquals(listOf(IslamicEvent.FAST_MONDAY_THURSDAY), on(5, 3, Calendar.MONDAY))
        assertEquals(listOf(IslamicEvent.FAST_WHITE_DAYS), on(5, 14, Calendar.SUNDAY))
        assertTrue(on(5, 4, Calendar.TUESDAY).isEmpty())
        assertEquals(listOf(IslamicEvent.FAST_SHAWWAL), on(10, 2, Calendar.SATURDAY))
        assertEquals(listOf(IslamicEvent.NEW_YEAR), on(1, 1))
        assertEquals(listOf(IslamicEvent.ASHURA, IslamicEvent.FAST_ASHURA), on(1, 10))
        assertFalse(IslamicEvent.FAST_TASUA in on(1, 10))
    }
}
