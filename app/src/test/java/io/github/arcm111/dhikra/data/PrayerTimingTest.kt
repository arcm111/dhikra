package io.github.arcm111.dhikra.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** When the prayers were checked off, and how early in their time that was. */
class PrayerTimingTest {

    private val five = Prayer.entries.filter { it.isPrayer }.toSet()
    private val day = "2026-12-20"

    // 5:00, 6:30, 12:00, 15:00, 17:30, 19:00
    private val times = PrayerTimetable(PrayerCity(id = "c", name = "c", country = "c"), Prayer.entries.zip(listOf(300, 390, 720, 900, 1050, 1140)).toMap())

    @Test
    fun theThirdsOfItsTime() {
        // Dhuhr: three hours.
        assertEquals(PrayerThird.FIRST, Timing(0, 180).third)
        assertEquals(PrayerThird.FIRST, Timing(60, 180).third)
        assertEquals(PrayerThird.SECOND, Timing(61, 180).third)
        assertEquals(PrayerThird.SECOND, Timing(120, 180).third)
        assertEquals(PrayerThird.LAST, Timing(121, 180).third)
        // After its time had ended: at its end.
        assertEquals(1f, Timing(200, 180).fraction)
        assertEquals(PrayerThird.LAST, Timing(1, 1).third)
    }

    @Test
    fun intoItsTime_upToTheNextPrayer() {
        assertEquals(Timing(10, 90), times.timingAt(Prayer.FAJR, 310))
        assertEquals(Timing(0, 180), times.timingAt(Prayer.DHUHR, 700))
        assertEquals(Timing(60, 150), times.timingAt(Prayer.ASR, 960))
        // العشاء up to the next الفجر, after midnight too.
        assertEquals(Timing(330, 600), times.timingAt(Prayer.ISHA, 30))
        assertNull(times.timingAt(Prayer.SUNRISE, 400))
    }

    @Test
    fun theTimeIsKept_forAPrayerSeenBeingCheckedOff_andGoesWhenUnchecked() {
        val timing: (Prayer) -> Timing? = { times.timingAt(it, 740) }
        // Already checked off when the day is first recorded: when is not known.
        val first = PrayerLog().begun(day, times, 0).with(day, five, setOf(Prayer.FAJR), timing)
        assertEquals(emptyMap<Prayer, Timing>(), first.days.getValue(day).timing)
        val dhuhr = first.with(day, five, setOf(Prayer.FAJR, Prayer.DHUHR), timing)
        assertEquals(mapOf(Prayer.DHUHR to Timing(20, 180)), dhuhr.days.getValue(day).timing)
        // Recorded again later: kept as it was.
        assertEquals(dhuhr, dhuhr.with(day, five, setOf(Prayer.FAJR, Prayer.DHUHR)) { times.timingAt(it, 900) })
        assertEquals(first, dhuhr.with(day, five, setOf(Prayer.FAJR), timing))
        assertEquals(dhuhr, PrayerLog.decode(JSONObject(dhuhr.encode().toString())))
    }

    @Test
    fun theChart_ofTheDay_placesEachPrayerInItsTime_andCountsTheMissed() {
        val log = PrayerLog(start = "2026-12-01").with(day, five, emptySet())
            .with(day, five, setOf(Prayer.FAJR)) { Timing(9, 90) }
            .with(day, five, setOf(Prayer.FAJR, Prayer.ASR)) { Timing(120, 150) }
        val chart = log.timingChart(TimingPeriod.DAY, day, times, 1000)
        assertEquals(listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"), chart.keys)
        // Dhuhr's time ended unchecked; Maghrib's and Isha's to come.
        assertEquals(listOf(0.1f, null, 0.8f, null, null), chart.points)
        assertEquals(listOf(0, 1, 0, 0, 0), chart.missed)
        assertEquals(mapOf(PrayerThird.FIRST to 1, PrayerThird.SECOND to 0, PrayerThird.LAST to 1), chart.thirds)
        assertEquals(0.45f, chart.overall!!, 0.001f)
        assertEquals(2, chart.prayers)
        assertEquals(1, chart.missedTotal)
    }

    @Test
    fun theWeek_theMonth_andTheYear_averageTheDays() {
        val log = PrayerLog(start = "2026-11-01", days = mapOf(
            "2026-11-30" to DayPrayers(five, five, timing = five.associateWith { Timing(5, 100) }),
            "2026-12-18" to DayPrayers(five, five, timing = five.associateWith { Timing(40, 100) }),
            "2026-12-19" to DayPrayers(five, five - Prayer.ISHA, madeUp = setOf(Prayer.ISHA), timing = (five - Prayer.ISHA).associateWith { Timing(80, 100) }),
            // Checked off before the time was kept: left out.
            "2026-12-20" to DayPrayers(five, setOf(Prayer.FAJR)),
        ))
        val week = log.timingChart(TimingPeriod.WEEK, day, times, 400)
        assertEquals((14..20).map { "2026-12-$it" }, week.keys)
        assertEquals(listOf(null, null, null, null, 0.4f, 0.8f, null), week.points)
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 0), week.missed)
        assertEquals(mapOf(PrayerThird.FIRST to 0, PrayerThird.SECOND to 5, PrayerThird.LAST to 4), week.thirds)
        val month = log.timingChart(TimingPeriod.MONTH, day, times, 400)
        assertEquals(30, month.keys.size)
        assertEquals("2026-11-21", month.keys.first())
        assertEquals(0.05f, month.points[9]!!, 0.001f)
        val year = log.timingChart(TimingPeriod.YEAR, day, times, 400)
        assertEquals((1..12).map { "2026-%02d".format(it) }, year.keys)
        assertEquals(0.05f, year.points[10]!!, 0.001f)
        assertEquals(null, year.points[0])
        assertEquals(null, PrayerLog().timingChart(TimingPeriod.WEEK, day, times, 400).overall)
        assertEquals(true, PrayerLog().timingChart(TimingPeriod.WEEK, day, times, 400).isEmpty)
    }

    @Test
    fun aPrayerCheckedOffInOneProgram_isInAll_andUncheckedFromAll() {
        val a = afterPrayerSections(arabic = true)
        val b = afterPrayerSections(arabic = false) + ProgramSection(title = "عصر", anchor = SectionAnchor(Prayer.ASR), items = listOf(ProgramItem(id = "w", type = ItemType.TASK, title = "ورد")))
        val asrA = a[2].items.single().id
        val asrB = b[2].items.single().id
        val shared = sharedPrayers(listOf(a, b), mapOf(asrA to 1, "other" to 3))
        assertEquals(mapOf(asrA to 1, asrB to 1, "other" to 3), shared)
        // Not the other tasks of the prayer's sections.
        assertEquals(shared, sharedPrayers(listOf(b, a), shared))
        assertEquals(mapOf("other" to 3), sharedPrayers(listOf(a, b), shared - asrA, unchecked = setOf(Prayer.ASR)))
        assertEquals(mapOf<String, Int>(), sharedPrayers(listOf(a, b), emptyMap()))
    }
}
