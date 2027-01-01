package io.github.arcm111.dhikra.ui.today

import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.MockPrayerTimes
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.SectionAnchor
import io.github.arcm111.dhikra.ui.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerToPrayTest {

    // Makkah: الفجر 05:12, الشروق 06:30, الظهر 12:10, العصر 15:16, المغرب 17:44, العشاء 19:14.
    private val timetable = MockPrayerTimes.timetable("makkah", "2026-12-30")!!

    private fun after(prayer: Prayer, name: String, offset: Int = 0) = ProgramSection(
        id = prayer.name,
        title = "بعد صلاة $name",
        reminderMinutes = timetable.at(prayer) + offset,
        anchor = SectionAnchor(prayer, offset),
        items = listOf(ProgramItem(id = "salat_" + prayer.name, type = ItemType.TASK, title = "صلاة $name")),
    )

    private val evening = ProgramSection(id = "evening", title = "أذكار المساء", reminderMinutes = 16 * 60)
    private val day = listOf(after(Prayer.FAJR, "الفجر"), after(Prayer.ASR, "العصر", 20), evening, after(Prayer.ISHA, "العشاء"))

    private fun at(minutes: Int, done: Set<String> = emptySet()) =
        buildDayTimeline(day, timetable, minutes).prayerToPray(day) { it.id in done }.map { it.id }

    @Test
    fun staysFromThePrayersTimeUntilItEnds() {
        assertEquals(emptyList<String>(), at(15 * 60 + 15))
        // Before its own section's time, and after another section came due.
        assertEquals(listOf("ASR"), at(15 * 60 + 16))
        assertEquals(listOf("ASR"), at(17 * 60 + 43))
        assertEquals(emptyList<String>(), at(17 * 60 + 44))
    }

    @Test
    fun goesOnceItIsPrayed() {
        assertEquals(emptyList<String>(), at(16 * 60, done = setOf("salat_ASR")))
    }

    @Test
    fun fajrEndsAtSunrise_ishaAtTheNextFajr() {
        assertEquals(listOf("FAJR"), at(6 * 60 + 29))
        assertEquals(emptyList<String>(), at(6 * 60 + 30))
        assertEquals(listOf("ISHA"), at(3 * 60))
    }

    @Test
    fun noneWithoutACity() {
        assertEquals(emptyList<ProgramSection>(), buildDayTimeline(day, null, 16 * 60).prayerToPray(day) { false })
    }

    @Test
    fun whatIsLeft_beforeTheNextPrayerThenInTheDay() {
        fun left(minutes: Int, done: Set<String>) = buildDayTimeline(day, timetable, minutes).sectionsLeft(day) { it.id !in done }
        assertEquals(SectionsLeft(2, Prayer.MAGHRIB), left(16 * 60, setOf("FAJR")))
        assertEquals(SectionsLeft(1, null), left(16 * 60, setOf("FAJR", "ASR", "evening")))
        assertEquals(SectionsLeft(0, null), left(16 * 60, day.mapTo(mutableSetOf()) { it.id }))
    }

    @Test
    fun theCountdown() {
        val before = AppLanguage.current
        try {
            AppLanguage.current = AppLanguage.EN
            assertEquals("1:04:09", countdownText(3849))
            assertEquals("1:00:00", countdownText(3600))
            // A unit is gone once there is none of it left.
            assertEquals("59:59", countdownText(3599))
            assertEquals("4:34", countdownText(274))
            assertEquals("1:00", countdownText(60))
            assertEquals("59", countdownText(59))
            assertEquals("7", countdownText(7))
            assertEquals("0", countdownText(0))
        } finally {
            AppLanguage.current = before
        }
    }
}
