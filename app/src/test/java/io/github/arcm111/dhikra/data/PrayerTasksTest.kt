package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTasksTest {

    private fun task(id: String, text: String) = ProgramItem(id = id, type = ItemType.TASK, text = text)

    private fun section(id: String, prayer: Prayer?, vararg items: ProgramItem) =
        ProgramSection(id = id, title = id, anchor = prayer?.let { SectionAnchor(it) }, items = items.toList())

    @Test
    fun theTaskNamingThePrayer_notTheOthersTiedToIt() {
        val sections = listOf(
            section("before", Prayer.FAJR, task("sunnah", "صلاة سنة الفجر")),
            section("after", Prayer.FAJR, task("fajr", "صَلاةُ الفَجْر"), task("wird", "ورد")),
            section("dhuhr", Prayer.DHUHR, task("dhuhr", "صلاة الظهر")),
        )
        assertEquals(listOf("fajr"), prayerTasks(sections, Prayer.FAJR).map { it.step.id })
        assertEquals(listOf("after"), prayerTasks(sections, Prayer.FAJR).map { it.section.id })
    }

    @Test
    fun withoutOneNamingIt_allTheTasksTiedToIt() {
        val sections = listOf(section("asr", Prayer.ASR, task("a", "أربع ركعات"), task("b", "ورد")), section("free", null, task("c", "صلاة العصر")))
        assertEquals(listOf("a", "b"), prayerTasks(sections, Prayer.ASR).map { it.step.id })
    }

    @Test
    fun theSectionBeforeThePrayer_isNotIt_unlessItNamesIt() {
        val qiyam = section("qiyam", null, task("witr", "صلاة الوتر")).copy(anchor = SectionAnchor(Prayer.FAJR, -60))
        assertEquals(emptyList<PrayerTask>(), prayerTasks(listOf(qiyam), Prayer.FAJR))
        val named = qiyam.copy(items = qiyam.items + task("fajr", "صلاة الفجر"))
        assertEquals(listOf("fajr"), prayerTasks(listOf(named), Prayer.FAJR).map { it.step.id })
    }

    @Test
    fun noTasks_nothing() {
        assertEquals(emptyList<PrayerTask>(), prayerTasks(listOf(section("isha", Prayer.ISHA)), Prayer.ISHA))
        assertEquals(emptyList<PrayerTask>(), prayerTasks(listOf(section("duha", Prayer.SUNRISE, task("d", "صلاة الضحى"))), Prayer.SUNRISE))
    }
}
