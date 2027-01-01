package io.github.arcm111.dhikra.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The prayers kept by day, and the missed ones told from them. */
class PrayerLogTest {

    private val five = Prayer.entries.filter { it.isPrayer }.toSet()
    private val day = "2026-12-20"

    private fun times(vararg minutes: Int) = PrayerTimetable(PrayerCity(id = "c", name = "c", country = "c"), Prayer.entries.zip(minutes.toList()).toMap())

    // 5:00, 6:30, 12:00, 15:00, 17:30, 19:00
    private val times = times(300, 390, 720, 900, 1050, 1140)

    @Test
    fun aPrayerEnds_atTheNext_fajrAtSunrise_andIshaWithTheDay() {
        fun ended(now: Int) = five.filter { times.hasEnded(it, now) }
        assertEquals(emptyList<Prayer>(), ended(389))
        assertEquals(listOf(Prayer.FAJR), ended(390))
        assertEquals(listOf(Prayer.FAJR), ended(899))
        assertEquals(listOf(Prayer.FAJR, Prayer.DHUHR), ended(900))
        assertEquals(five.toList() - Prayer.ISHA, ended(1140))
        // After midnight, still the day before: until الفجر.
        assertEquals(five.toList() - Prayer.ISHA, ended(0))
        assertEquals(five.toList() - Prayer.ISHA, ended(299))
        assertEquals(emptyList<Prayer>(), ended(300))
    }

    @Test
    fun farNorth_ishaAfterMidnight() {
        val north = times(150, 240, 780, 1080, 1320, 30)
        assertFalse(north.hasEnded(Prayer.MAGHRIB, 1430))
        assertFalse(north.hasEnded(Prayer.MAGHRIB, 10))
        assertTrue(north.hasEnded(Prayer.MAGHRIB, 30))
        assertFalse(north.hasEnded(Prayer.ISHA, 100))
    }

    @Test
    fun today_aPrayerIsMissed_onlyOnceItsTimeHasEnded() {
        val log = PrayerLog().begun(day, times, 300).with(day, five, setOf(Prayer.DHUHR))
        assertEquals(emptyList<MissedPrayer>(), log.missed(day, day, times, 380))
        assertEquals(listOf(MissedPrayer(Prayer.FAJR, false)), log.missed(day, day, times, 1000))
        assertEquals(listOf(Prayer.FAJR, Prayer.ASR), log.missed(day, day, times, 1060).map { it.prayer })
        // The day over, العشاء too; and nothing told of a day not come.
        assertEquals(listOf(Prayer.FAJR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), log.missed(day, "2026-12-21", times, 0).map { it.prayer })
        assertEquals(emptyList<MissedPrayer>(), log.missed(day, "2026-12-19", times, 1060))
        assertEquals(mapOf(day to 2), log.toMakeUp(day, times, 1060))
    }

    @Test
    fun theFirstDay_countsFromWhenItBegan() {
        val log = PrayerLog().begun(day, times, 1000).with(day, five, emptySet())
        assertEquals(listOf(Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), log.missed(day, "2026-12-21", times, 400).map { it.prayer })
        assertEquals(log, log.begun("2026-12-25", times, 0))
        // The days before it are not recorded, nor any before it has begun.
        assertEquals(log, log.with("2026-12-19", five, emptySet()))
        assertEquals(PrayerLog(), PrayerLog().with(day, five, emptySet()))
    }

    @Test
    fun theDaysTheAppWasNotOpened_areFilledIn() {
        val log = PrayerLog().begun(day, times, 0).with(day, five, five)
        assertEquals(listOf("2026-12-23", "2026-12-22", "2026-12-21"), log.unrecorded("2026-12-24"))
        assertEquals(emptyList<String>(), log.unrecorded("2026-12-21"))
        assertEquals(emptyList<String>(), PrayerLog().unrecorded("2026-12-24"))
        assertEquals(366, log.unrecorded("2030-01-01").size)
    }

    @Test
    fun aMissedPrayerMadeUp_isNoLongerCounted_untilItIsUndone() {
        val missed = PrayerLog().begun(day, times, 300).with(day, five, five - Prayer.ASR)
        val made = missed.madeUp(day, Prayer.ASR, true)
        assertEquals(listOf(MissedPrayer(Prayer.ASR, true)), made.missed(day, "2026-12-21", times, 0))
        assertEquals(emptyMap<String, Int>(), made.toMakeUp("2026-12-21", times, 0))
        // Kept when the day is recorded again as it was.
        assertEquals(made, made.with(day, five, five - Prayer.ASR))
        assertEquals(missed, made.madeUp(day, Prayer.ASR, false))
        // On the day followed its task is checked too: unchecked in the program, it is missed again.
        val checked = made.with(day, five, five)
        assertEquals(listOf(MissedPrayer(Prayer.ASR, true)), checked.missed(day, "2026-12-21", times, 0))
        assertEquals(missed, checked.with(day, five, five - Prayer.ASR))
    }

    @Test
    fun aProgramWithoutAPrayer_doesNotMissIt() {
        val log = PrayerLog().begun(day, times, 300).with(day, setOf(Prayer.FAJR), emptySet())
        assertEquals(listOf(Prayer.FAJR), log.missed(day, "2026-12-21", times, 0).map { it.prayer })
    }

    @Test
    fun theLog_isKeptAsItIs() {
        val log = PrayerLog().begun(day, times, 1000).with(day, five, setOf(Prayer.MAGHRIB)).madeUp(day, Prayer.ASR, true).with("2026-12-21", five, five)
        assertEquals(log, PrayerLog.decode(JSONObject(log.encode().toString())))
        assertEquals(PrayerLog(), PrayerLog.decode(JSONObject("{}")))
        assertEquals(PrayerLog(), PrayerLog.decode(JSONObject(PrayerLog().encode().toString())))
    }

    @Test
    fun whatAProgramHasAndWhatIsDone() {
        val sections = afterPrayerSections(arabic = true)
        assertEquals(five, trackedPrayers(sections))
        assertEquals(setOf(Prayer.ASR), prayersDone(sections, mapOf(sections[2].items.single().id to 1)))
        assertEquals(emptySet<Prayer>(), trackedPrayers(emptyList()))
    }

    @Test
    fun aMissedPrayer_toldPrayedInItsTime_isMissedNoMore_andKeepsThatTime() {
        val log = PrayerLog().begun(day, times, 300).with(day, five, emptySet())
        val now = 1060
        assertEquals(listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR), log.missed(day, day, times, now).map { it.prayer })
        // At 12:20, of a time from 12:00 to 15:00.
        val told = log.prayed(day, Prayer.DHUHR, times.timingAt(Prayer.DHUHR, 740))
        assertEquals(listOf(Prayer.FAJR, Prayer.ASR), told.missed(day, day, times, now).map { it.prayer })
        assertEquals(Timing(20, 180), told.days.getValue(day).timing[Prayer.DHUHR])
        // The program's record kept again right after: the time told is not replaced by now's.
        assertEquals(told, told.with(day, five, setOf(Prayer.DHUHR)) { times.timingAt(it, now) })
        // Told again, otherwise; and one made up is not so any more.
        assertEquals(Timing(0, 180), told.prayed(day, Prayer.DHUHR, Timing(0, 180)).days.getValue(day).timing[Prayer.DHUHR])
        assertEquals(emptySet<Prayer>(), log.madeUp(day, Prayer.ASR, true).prayed(day, Prayer.ASR, null).days.getValue(day).madeUp)
        // Unchecked after all: missed again, its time forgotten.
        val undone = told.with(day, five, emptySet())
        assertEquals(emptyMap<Prayer, Timing>(), undone.days.getValue(day).timing)
        // Not before the prayers began to be kept.
        assertEquals(log, log.prayed("2026-12-01", Prayer.ASR, null))
    }

    @Test
    fun theLatestAPrayerCanHaveBeenPrayed_isNow_orItsLastMinute() {
        assertEquals(null, times.latestTiming(Prayer.ASR, 899))
        assertEquals(Timing(0, 150), times.latestTiming(Prayer.ASR, 900))
        assertEquals(Timing(149, 150), times.latestTiming(Prayer.ASR, 1200))
        assertEquals(null, times.latestTiming(Prayer.SUNRISE, 500))
        // After midnight, العشاء of the day before goes on; at الفجر, a new day.
        assertEquals(Timing(300 + 59, 600), times.latestTiming(Prayer.ISHA, 59))
        assertEquals(null, times.latestTiming(Prayer.ISHA, 300))
    }
}
