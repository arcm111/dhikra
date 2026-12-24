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

    @Test
    fun theTaskTitledAsThePrayer_notOneAroundIt() {
        val sections = listOf(
            section("asr", Prayer.ASR, task("wird", "ورد بعد صلاة العصر"), task("sunnah", "سنة صلاة العصر"), task("asr", "صلاة العصر")),
            section("isha", Prayer.ISHA, task("isha", "الصلاة"), task("quran", "ورد القرآن")),
        )
        assertEquals(listOf("asr"), prayerTasks(sections, Prayer.ASR).map { it.step.id })
        assertEquals(listOf("isha"), prayerTasks(sections, Prayer.ISHA).map { it.step.id })
    }

    @Test
    fun thePrayerIsAdded_whereItIsMissing_andEverythingElseKept() {
        val notice = ProgramItem(id = "n", type = ItemType.NOTICE, text = "تنبيه")
        val program = Program(
            name = "mine",
            sections = listOf(
                section("qiyam", null, task("witr", "صلاة الوتر")).copy(anchor = SectionAnchor(Prayer.FAJR, -60)),
                section("أوراد الفجر", Prayer.FAJR, task("fajr", "صلاة الفجر"), task("w", "ورد")),
                section("أذكار المساء", Prayer.ASR, task("m", "أذكار")),
                section("بعد صلاة العصر", Prayer.ASR, notice, task("a", "ورد بعد صلاة العصر")),
                section("After Maghrib", Prayer.MAGHRIB, task("d", "Read")),
                section("أوراد", Prayer.DHUHR).copy(anchor = SectionAnchor(Prayer.DHUHR, 30)),
                section("free", null, task("f", "ورد")),
            ),
        )
        val with = program.withPrayerTasks(Library())
        fun titles(id: String) = with.section(id)!!.items.map { it.title.ifEmpty { it.text } }
        // Under the section's message, in the section that names the prayer.
        assertEquals(listOf("تنبيه", "صلاة العصر", "ورد بعد صلاة العصر"), titles("بعد صلاة العصر"))
        assertEquals(listOf("Maghrib prayer", "Read"), titles("After Maghrib"))
        // Already there, not after a prayer, or half an hour later: as they were.
        listOf("qiyam", "أوراد الفجر", "أذكار المساء", "أوراد", "free").forEach { assertEquals(program.section(it), with.section(it)) }
        assertEquals(program.sections.map { it.id }, with.sections.map { it.id })
        assertEquals(with, with.withPrayerTasks(Library()))
        assertEquals(listOf("صلاة العصر"), prayerTasks(with.sections, Prayer.ASR).map { it.step.title })
        assertEquals(program, program.withPrayerTasks(Library()) { it.id == "free" })
    }

    @Test
    fun aPrayerInASubsection_isNotAddedAgain() {
        val library = Library(blocks = listOf(LibraryBlock(id = "b", title = "الفجر", items = listOf(task("t", "صلاة الفجر")))))
        val program = Program(name = "p", sections = listOf(section("بعد صلاة الفجر", Prayer.FAJR, ProgramItem(id = "s", type = ItemType.HEADING, blockId = "b"))))
        assertEquals(program, program.withPrayerTasks(library))
    }

    @Test
    fun aNewProgram_hasASectionAfterEachPrayer_withOnlyThePrayer() {
        listOf(true, false).forEach { arabic ->
            val program = Program(name = "new", sections = afterPrayerSections(arabic))
            assertEquals(Prayer.entries.filter { it.isPrayer }, program.sections.map { it.anchor?.prayer })
            program.sections.forEach { section ->
                assertEquals(section.items, prayerTasks(program.sections, section.anchor!!.prayer).map { it.step })
                assertEquals(1, section.items.size)
            }
            assertEquals(program, program.withPrayerTasks(Library()))
            assertEquals(10, program.ids.size)
        }
        assertEquals("بعد صلاة الفجر", afterPrayerSections(true).first().title)
        assertEquals("After Isha prayer" to "Isha prayer", afterPrayerSections(false).last().let { it.title to it.items.single().title })
    }
}
