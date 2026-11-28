package io.github.arcm111.dhikra.ui.today

import io.github.arcm111.dhikra.data.MockPrayerTimes
import io.github.arcm111.dhikra.data.Prayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The header's prayer line: الفجر to العشاء across most of it, the night squeezed, zooming in at dawn. */
class PrayerLineTest {

    // Makkah: Fajr 05:12, sunrise 06:30, Dhuhr 12:10, Asr 15:16, Maghrib 17:44, Isha 19:14.
    private val makkah = MockPrayerTimes.timetable("makkah", "2026-11-06")!!
    private val fajr = makkah.at(Prayer.FAJR)
    private val isha = makkah.at(Prayer.ISHA)

    private fun share(minutes: Int, now: Int, night: NightPhase) = prayerLineShare(makkah, minutes, now, night)
    private fun pointer(now: Int, night: NightPhase) = prayerLineShare(makkah, now, now, night, isNow = true)

    @Test
    fun duringTheDay_fajrStartsTheLine_andTheNightIsSqueezedAtTheEnd() {
        assertEquals(0f, share(fajr, 13 * 60, NightPhase.Day), 1e-4f)
        assertEquals(0.86f, share(isha, 13 * 60, NightPhase.Day), 1e-4f)
        val now = pointer(13 * 60, NightPhase.Day)
        assertTrue(now > share(makkah.at(Prayer.DHUHR), 13 * 60, NightPhase.Day) && now < share(makkah.at(Prayer.ASR), 13 * 60, NightPhase.Day))
    }

    @Test
    fun afterIsha_thePointerStaysInTheNightAtTheEnd() {
        val early = pointer(isha + 10, NightPhase.Evening)
        val late = pointer(23 * 60 + 59, NightPhase.Evening)
        assertTrue(early > 0.86f && late > early && late < 1f)
    }

    @Test
    fun afterMidnight_thePointerStartsTheLine_andTheNightBeforeFajrShrinksToIt() {
        assertEquals(0f, pointer(60, NightPhase.Dawn), 0f)
        val atOne = share(fajr, 60, NightPhase.Dawn)
        val atFive = share(fajr, 5 * 60, NightPhase.Dawn)
        assertTrue(atOne > atFive && atFive > 0f)
        // At Fajr the day's line again.
        assertEquals(0f, share(fajr, fajr, NightPhase.Dawn), 1e-4f)
        assertEquals(share(isha, 13 * 60, NightPhase.Day), share(isha, fajr, NightPhase.Dawn), 1e-4f)
    }
}
