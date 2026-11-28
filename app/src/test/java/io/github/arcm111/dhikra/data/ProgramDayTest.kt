package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgramDayTest {

    @Test
    fun beforeFajr_itIsStillTheDayBefore() {
        assertEquals("2026-11-25", ProgramDay.of("2026-11-26", minutes = 0, fajr = 6 * 60 + 12))
        assertEquals("2026-11-25", ProgramDay.of("2026-11-26", minutes = 6 * 60 + 11, fajr = 6 * 60 + 12))
        assertEquals("2026-02-28", ProgramDay.of("2026-03-01", minutes = 3 * 60, fajr = 5 * 60))
    }

    @Test
    fun fromFajr_itIsTheDate() {
        assertEquals("2026-11-26", ProgramDay.of("2026-11-26", minutes = 6 * 60 + 12, fajr = 6 * 60 + 12))
        assertEquals("2026-11-26", ProgramDay.of("2026-11-26", minutes = 23 * 60 + 59, fajr = 6 * 60 + 12))
    }

    @Test
    fun withoutFajr_itTurnsAtMidnight() {
        assertEquals("2026-11-26", ProgramDay.of("2026-11-26", minutes = 1, fajr = null))
    }
}
