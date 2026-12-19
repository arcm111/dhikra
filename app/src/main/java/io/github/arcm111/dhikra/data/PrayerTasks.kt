package io.github.arcm111.dhikra.data

/** A task step that is a prayer itself («صلاة العصر»), with the section it is in. */
data class PrayerTask(val section: ProgramSection, val step: ProgramItem)

/**
 * The steps that are [prayer] itself in a program's [sections] (resolved, their subsections'
 * steps in them): the tasks of the sections tied to the prayer that name it («صلاة العصر», "Asr
 * prayer") — not the others there («صلاة سنة الفجر»); when none names it, all their tasks, but for
 * the sections set before the prayer («قيام الليل» before الفجر): what comes before it is not it.
 */
fun prayerTasks(sections: List<ProgramSection>, prayer: Prayer): List<PrayerTask> {
    if (!prayer.isPrayer) return emptyList()
    val tasks = sections.filter { it.anchor?.prayer == prayer }.flatMap { section ->
        section.items.flatMap { listOf(it) + it.members }
            .filter { it.type == ItemType.TASK }
            .map { PrayerTask(section, it) }
    }
    val names = prayerNames.getValue(prayer).map(ArabicText::searchKey)
    val named = tasks.filter { task ->
        val words = ArabicText.searchKey(task.step.title + " " + task.step.text)
        names.any { it in words }
    }
    return named.ifEmpty { tasks.filterNot { it.section.isBeforeItsPrayer } }
}

/** Whether the section is set before the prayer its time follows (the night prayer, an hour before الفجر). */
val ProgramSection.isBeforeItsPrayer: Boolean get() = (anchor?.offsetMinutes ?: 0) < 0

/** How a task names each prayer, in Arabic and in English. */
private val prayerNames = mapOf(
    Prayer.FAJR to listOf("صلاة الفجر", "صلاة الصبح", "fajr prayer", "pray fajr"),
    Prayer.DHUHR to listOf("صلاة الظهر", "dhuhr prayer", "pray dhuhr", "zuhr prayer"),
    Prayer.ASR to listOf("صلاة العصر", "asr prayer", "pray asr"),
    Prayer.MAGHRIB to listOf("صلاة المغرب", "maghrib prayer", "pray maghrib"),
    Prayer.ISHA to listOf("صلاة العشاء", "isha prayer", "pray isha"),
    Prayer.SUNRISE to emptyList(),
)
