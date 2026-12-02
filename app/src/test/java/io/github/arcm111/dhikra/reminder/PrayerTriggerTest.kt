package io.github.arcm111.dhikra.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTriggerTest {

    private val zone = TimeZone.getTimeZone("Asia/Riyadh")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }

    // Fajr moves by a minute a day: 05:12 on the 8th, 05:13 on the 9th.
    private val fajr = mapOf("2026-11-08" to 5 * 60 + 12, "2026-11-09" to 5 * 60 + 13)

    @Test
    fun todaysTimeWhileItIsStillAhead() {
        val trigger = ReminderScheduler.nextPrayerTrigger(at(2026, 11, 8, 3, 0)) { fajr[it] }
        assertEquals(at(2026, 11, 8, 5, 12).timeInMillis, trigger)
    }

    @Test
    fun tomorrowsOwnTimeOnceTodaysHasPassed() {
        val trigger = ReminderScheduler.nextPrayerTrigger(at(2026, 11, 8, 6, 0)) { fajr[it] }
        assertEquals(at(2026, 11, 9, 5, 13).timeInMillis, trigger)
    }

    @Test
    fun atTheVeryMinute_itIsTomorrows() {
        // The alarm that just fired schedules the next one: not the same minute again.
        val trigger = ReminderScheduler.nextPrayerTrigger(at(2026, 11, 8, 5, 12)) { fajr[it] }
        assertEquals(at(2026, 11, 9, 5, 13).timeInMillis, trigger)
    }

    @Test
    fun noTimesNoTrigger() {
        assertNull(ReminderScheduler.nextPrayerTrigger(at(2026, 11, 8, 3, 0)) { null })
    }

    @Test
    fun aTimePastMidnight_isStillToComeThisMorning() {
        // Isha's end, 30 min before the next Fajr: yesterday's (the 8th's) time, at 04:43 on the 9th.
        val ishaEnd = mapOf("2026-11-08" to 24 * 60 + 5 * 60 + 13 - 30, "2026-11-09" to 24 * 60 + 5 * 60 + 14 - 30)
        val trigger = ReminderScheduler.nextPrayerTrigger(at(2026, 11, 9, 1, 0)) { ishaEnd[it] }
        assertEquals(at(2026, 11, 9, 4, 43).timeInMillis, trigger)
        // Past it: the next night's.
        val later = ReminderScheduler.nextPrayerTrigger(at(2026, 11, 9, 6, 0)) { ishaEnd[it] }
        assertEquals(at(2026, 11, 10, 4, 44).timeInMillis, later)
    }
}
