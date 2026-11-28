package io.github.arcm111.dhikra.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import kotlin.random.Random

/** When the random reminders come: within the day's hours, spread out, the next day once over. */
class InspirationPlanTest {

    private fun at(hour: Int, minute: Int = 0): Calendar = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, 17, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun minuteOfDay(millis: Long): Int = Calendar.getInstance().apply { timeInMillis = millis }
        .let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

    private fun dayOf(millis: Long): Int = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_YEAR)

    private val settings = InspirationReminders.Settings(perDay = 4, fromMinutes = 8 * 60, toMinutes = 20 * 60)

    @Test
    fun beforeTheHours_theDaysRemindersFallWithinThem_inOrder() {
        repeat(50) { seed ->
            val times = InspirationReminders.plan(at(6), settings, Random(seed))
            assertEquals(4, times.size)
            assertEquals(times.sorted(), times)
            assertTrue(times.all { minuteOfDay(it) in 8 * 60 until 20 * 60 && dayOf(it) == dayOf(at(6).timeInMillis) })
        }
    }

    @Test
    fun theReminders_areSpread_oneInEachSliceOfTheHours() {
        val times = InspirationReminders.plan(at(6), settings, Random(7)).map(::minuteOfDay)
        // Twelve hours, four reminders: one in each three hours.
        times.forEachIndexed { i, minute -> assertTrue(minute in (8 + 3 * i) * 60 until (8 + 3 * (i + 1)) * 60) }
    }

    @Test
    fun duringTheHours_onlyWhatIsLeftOfThem_andTheirShareOfTheReminders() {
        val now = at(15)
        val times = InspirationReminders.plan(now, settings, Random(3))
        assertTrue(times.all { it > now.timeInMillis && minuteOfDay(it) < 20 * 60 })
        // Five of the twelve hours left (from 15:05): two of the four reminders.
        assertEquals(2, times.size)
    }

    /**
     * The whole day as the hours, eight a day, days on end: each reminder fires, then the next are
     * armed as on the phone. Eight a day, one in each three hours — not crowded before midnight
     * (the plan made after the day's last one used to fill the little left of the day again).
     */
    @Test
    fun daysOfReminders_stayEightADay_spreadOverTheDay() {
        val wholeDay = InspirationReminders.Settings(perDay = 8, fromMinutes = 0, toMinutes = 24 * 60)
        val random = Random(11)
        val start = at(6)
        var planned = InspirationReminders.upcoming(start.timeInMillis, null, wholeDay, replan = false, random = random)
        val fired = mutableListOf<Long>()
        while (fired.size < 40) {
            val now = planned.first()
            fired += now
            planned = InspirationReminders.upcoming(now + 1, planned, wholeDay, replan = false, random = random)
        }
        val firstDay = dayOf(start.timeInMillis)
        val byDay = fired.groupBy { dayOf(it) }
        // The first day from 06:00: its share (six of eight); every later day all eight.
        assertEquals(6, byDay.getValue(firstDay).size)
        byDay.filterKeys { it in (firstDay + 1)..(firstDay + 3) }.values.forEach { day ->
            assertEquals(8, day.size)
            day.map(::minuteOfDay).forEachIndexed { i, minute -> assertTrue(minute in (3 * i) * 60 until (3 * (i + 1)) * 60) }
        }
        // At most one in the last hour before midnight.
        byDay.values.forEach { day -> assertTrue(day.count { minuteOfDay(it) >= 23 * 60 } <= 1) }
    }

    @Test
    fun afterTheHours_theNextDaysAreUsed() {
        val now = at(21)
        val times = InspirationReminders.plan(now, settings, Random(3))
        assertTrue(times.all { dayOf(it) == dayOf(now.timeInMillis) + 1 && minuteOfDay(it) in 8 * 60 until 20 * 60 })
    }
}
