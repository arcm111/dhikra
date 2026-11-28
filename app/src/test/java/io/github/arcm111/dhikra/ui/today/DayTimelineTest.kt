package io.github.arcm111.dhikra.ui.today

import io.github.arcm111.dhikra.data.MockPrayerTimes
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.ProgramSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayTimelineTest {

    // Makkah: Fajr 05:12, sunrise 06:30, Dhuhr 12:10, Asr 15:16, Maghrib 17:44, Isha 19:14.
    private val makkah = MockPrayerTimes.timetable("makkah", "2026-11-06")!!

    private fun section(id: String, minutes: Int?) = ProgramSection(id = id, title = id, reminderMinutes = minutes)

    private val night = section("night", 4 * 60) // after midnight, before Fajr: the end of Isha's night
    private val fajr = section("fajr", 5 * 60 + 12) // the very minute of Fajr
    private val sunrise = section("sunrise", 6 * 60 + 45)
    private val duha = section("duha", 9 * 60)
    private val asr = section("asr", 16 * 60 + 30)
    private val sleep = section("sleep", 22 * 60 + 30)
    private val allDay = section("allDay", null)
    private val sections = listOf(allDay, duha, sleep, asr, fajr, night, sunrise)

    /** Each period's entries as short labels (sections by id, the current time as "now"), by period key. */
    private fun DayTimeline.layout(): Map<String, List<String>> = periods.associate { period ->
        period.key to period.entries.map {
            when (it) {
                is PeriodEntry.Section -> it.section.id
                is PeriodEntry.Now -> "now"
            }
        }
    }

    @Test
    fun theScheduleRunsFromFajrToFajr() {
        val periods = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60).periods
        assertEquals(listOf("FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"), periods.map { it.key })
        assertEquals(5 * 60 + 12, periods.first().start)
        assertEquals(6 * 60 + 30, periods.first().end) // Fajr until sunrise
        val isha = periods.last()
        assertEquals(19 * 60 + 14, isha.start)
        assertEquals(5 * 60 + 12, isha.end) // Isha until the next Fajr
    }

    @Test
    fun thePrayerTimesThemselvesRunFromOnePrayerToTheNext() {
        val prayers = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60).prayers
        assertEquals(Prayer.entries, prayers.map { it.prayer })
        val isha = prayers.last()
        assertEquals(19 * 60 + 14, isha.start)
        assertEquals(5 * 60 + 12, isha.end) // the night runs to the next Fajr
    }

    @Test
    fun sectionsGoInThePeriodTheirTimeFallsIn() {
        val layout = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60).layout()
        assertEquals(listOf("fajr"), layout["FAJR"])
        assertEquals(listOf("sunrise", "duha", "now"), layout["SUNRISE"])
        assertEquals(emptyList<String>(), layout["DHUHR"])
        assertEquals(listOf("asr"), layout["ASR"])
        // The evening, then the night after midnight.
        assertEquals(listOf("sleep", "night"), layout["ISHA"])
    }

    @Test
    fun untimedSectionsAreSetApart() {
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60)
        assertEquals(listOf(allDay), timeline.untimed)
        assertEquals(false, timeline.layout().values.flatten().contains("allDay"))
    }

    @Test
    fun theCurrentPeriodHoldsNow_andTheComingPrayerCarriesItsCountdown() {
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 13 * 60)
        assertEquals(listOf(Prayer.DHUHR), timeline.periods.filter { it.current }.map { it.prayer })
        assertEquals(2, timeline.currentIndex)
        val asr = timeline.periods.first { it.prayer == Prayer.ASR }
        assertEquals(15 * 60 + 16 - 13 * 60, asr.untilPrayer)
        assertNull(timeline.periods.first { it.prayer == Prayer.DHUHR }.untilPrayer)
    }

    @Test
    fun afterMidnight_theDaysNightGoesOn_andFajrIsComing() {
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 2 * 60 + 30)
        assertEquals("ISHA", timeline.periods[timeline.currentIndex].key)
        // Still the day begun at the last Fajr: its evening, then the night.
        assertEquals(listOf("sleep", "now", "night"), timeline.layout()["ISHA"])
        assertEquals(2 * 60 + 42, timeline.periods.first { it.prayer == Prayer.FAJR }.untilPrayer)
        // The prayer time going on is still Isha's, counting down to Fajr.
        assertEquals(Prayer.ISHA, timeline.prayers[timeline.prayerIndex].prayer)
    }

    @Test
    fun theCurrentTimeComesAfterWhatStartsThatMinute() {
        val layout = buildDayTimeline(sections, makkah, nowMinutes = 5 * 60 + 12).layout()
        assertEquals(listOf("fajr", "now"), layout["FAJR"])
    }

    @Test
    fun periodsOverEarlierToday_arePassed() {
        val periods = buildDayTimeline(sections, makkah, nowMinutes = 16 * 60).periods.associateBy { it.key }
        assertEquals(true, periods.getValue("FAJR").passed)
        assertEquals(true, periods.getValue("DHUHR").passed)
        assertEquals(false, periods.getValue("ASR").passed) // the current one
        assertEquals(false, periods.getValue("MAGHRIB").passed)
        assertEquals(false, periods.getValue("ISHA").passed)
        // Its sections are passed with it.
        val sunriseEntries = periods.getValue("SUNRISE").entries.filterIsInstance<PeriodEntry.Section>()
        assertEquals(listOf(true, true), sunriseEntries.map { it.passed })
    }

    @Test
    fun afterMidnight_theDayBeforeIshaIsPassed() {
        val periods = buildDayTimeline(sections, makkah, nowMinutes = 2 * 60).periods
        assertEquals(listOf("FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB"), periods.filter { it.passed }.map { it.key })
    }

    /** The current section is read on the city's clock, like the periods: the last one started. */
    @Test
    fun nowSection_isTheLastStartedInTheCurrentPeriod() {
        // 23:00 in the city: «sleep» (22:30) has started.
        val late = buildDayTimeline(sections, makkah, nowMinutes = 23 * 60)
        assertEquals("sleep", late.nowSectionId)
        // 05:00: the night section (04:00) has started; the evening's is behind it.
        val early = buildDayTimeline(sections, makkah, nowMinutes = 5 * 60)
        assertEquals("night", early.nowSectionId)
        val ishaEntries = early.periods.last().entries.filterIsInstance<PeriodEntry.Section>()
        assertEquals(listOf("sleep" to true, "night" to false), ishaEntries.map { it.section.id to it.passed })
        // 13:00: the Dhuhr period has no section yet.
        assertEquals(null, buildDayTimeline(sections, makkah, nowMinutes = 13 * 60).nowSectionId)
    }

    @Test
    fun withoutCity_onePeriodHoldsTheDay() {
        val timeline = buildDayTimeline(sections, timetable = null, nowMinutes = 5 * 60)
        assertEquals(listOf(null), timeline.periods.map { it.prayer })
        assertEquals(listOf("night", "now", "fajr", "sunrise", "duha", "asr", "sleep"), timeline.layout()["day"])
        assertEquals(0, timeline.currentIndex)
    }

    // ---- "Now" on the home tab

    @Test
    fun periodAtHand_isTheCurrentOne_whileASectionOfItIsLeft() {
        // 10:00 is in the sunrise period, which holds "sunrise" and "duha".
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60)
        val period = timeline.periodAtHand { false }
        assertEquals(Prayer.SUNRISE, period?.prayer)
        assertEquals(listOf("sunrise", "duha"), period?.sections?.map { it.id })
    }

    @Test
    fun periodAtHand_afterMidnight_isTheNight_notTheMorningGoneBy() {
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 2 * 60)
        assertEquals(Prayer.ISHA, timeline.periodAtHand { false }?.prayer)
        assertEquals(Prayer.ISHA, timeline.periodAtHand { it.id in setOf("night", "sleep") }?.prayer)
    }

    @Test
    fun periodAtHand_movesOnToTheNextPeriodWithSomethingLeft() {
        // The sunrise period done, Dhuhr holds nothing: Asr is next.
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60)
        val done = setOf("sunrise", "duha")
        assertEquals(Prayer.ASR, timeline.periodAtHand { it.id in done }?.prayer)
    }

    @Test
    fun periodAtHand_staysOnTheCurrentOne_whenNothingIsLeft() {
        val timeline = buildDayTimeline(sections, makkah, nowMinutes = 10 * 60)
        assertEquals(Prayer.SUNRISE, timeline.periodAtHand { true }?.prayer)
    }
}
