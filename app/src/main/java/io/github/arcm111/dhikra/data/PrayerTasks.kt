package io.github.arcm111.dhikra.data

/** A task step that is a prayer itself («صلاة العصر»), with the section it is in. */
data class PrayerTask(val section: ProgramSection, val step: ProgramItem)

/**
 * The steps that are [prayer] itself in a program's [sections] (resolved, their subsections'
 * steps in them): the tasks of the sections tied to the prayer whose title is it («صلاة العصر», "Asr
 * prayer"), else those that name it at all — not the others there («صلاة سنة الفجر»); when none
 * names it, all their tasks, but for the sections set before the prayer («قيام الليل» before
 * الفجر): what comes before it is not it — unless [strict], when only those naming it are.
 */
fun prayerTasks(sections: List<ProgramSection>, prayer: Prayer, strict: Boolean = false): List<PrayerTask> {
    if (!prayer.isPrayer) return emptyList()
    val tasks = sections.filter { it.anchor?.prayer == prayer }.flatMap { section ->
        section.items.flatMap { listOf(it) + it.members }
            .filter { it.type == ItemType.TASK }
            .map { PrayerTask(section, it) }
    }
    val titled = tasks.filter { it.step.isPrayerByTitle(prayer) }
    if (titled.isNotEmpty()) return titled
    val names = prayerNames.getValue(prayer).map(ArabicText::searchKey)
    val named = tasks.filter { task ->
        val words = ArabicText.searchKey(task.step.title + " " + task.step.text)
        names.any { it in words }
    }
    return if (strict) named else named.ifEmpty { tasks.filterNot { it.section.isBeforeItsPrayer } }
}

/** Whether the section is set before the prayer its time follows (the night prayer, an hour before الفجر). */
val ProgramSection.isBeforeItsPrayer: Boolean get() = (anchor?.offsetMinutes ?: 0) < 0

/** Whether the step's title (its text, without one) is [prayer] itself, not something around it («سنة الفجر», «بعد صلاة الفجر»). */
private fun ProgramItem.isPrayerByTitle(prayer: Prayer): Boolean {
    val title = ArabicText.searchKey(title.ifBlank { text }).trim()
    if (title in prayerAlone || title == ArabicText.searchKey(shortNames.getValue(prayer).first) || title == shortNames.getValue(prayer).second) return true
    val words = title.split(Regex("[^\\p{L}]+"))
    return prayerNames.getValue(prayer).any { ArabicText.searchKey(it) in title } && words.none { it in aroundThePrayer }
}

/** A task that is simply «الصلاة», in a section after a prayer. */
private val prayerAlone = listOf("الصلاة", "صلاة الفريضة", "الفريضة", "prayer", "the prayer", "pray").map(ArabicText::searchKey).toSet()

/** Words of a task that goes with a prayer, rather than being it. */
private val aroundThePrayer =
    listOf("سنة", "السنة", "راتبة", "الراتبة", "نافلة", "قبل", "بعد", "أذكار", "sunnah", "before", "after", "adhkar").map(ArabicText::searchKey).toSet()

/** How a task names each prayer, in Arabic and in English. */
private val prayerNames = mapOf(
    Prayer.FAJR to listOf("صلاة الفجر", "صلاة الصبح", "fajr prayer", "pray fajr"),
    Prayer.DHUHR to listOf("صلاة الظهر", "dhuhr prayer", "pray dhuhr", "zuhr prayer"),
    Prayer.ASR to listOf("صلاة العصر", "asr prayer", "pray asr"),
    Prayer.MAGHRIB to listOf("صلاة المغرب", "maghrib prayer", "pray maghrib"),
    Prayer.ISHA to listOf("صلاة العشاء", "isha prayer", "pray isha"),
    Prayer.SUNRISE to emptyList(),
)

/** Each prayer's own name, in Arabic and in English (as [ArabicText.searchKey] has it). */
private val shortNames = mapOf(
    Prayer.FAJR to ("الفجر" to "fajr"),
    Prayer.DHUHR to ("الظهر" to "dhuhr"),
    Prayer.ASR to ("العصر" to "asr"),
    Prayer.MAGHRIB to ("المغرب" to "maghrib"),
    Prayer.ISHA to ("العشاء" to "isha"),
    Prayer.SUNRISE to ("الشروق" to "sunrise"),
)

/** The task that is [prayer] itself: «صلاة الفجر», or "Fajr prayer". */
private fun prayerTask(prayer: Prayer, id: String, arabic: Boolean): ProgramItem {
    val (ar, en) = shortNames.getValue(prayer)
    return ProgramItem(id = id, type = ItemType.TASK, title = if (arabic) "صلاة $ar" else en.replaceFirstChar(Char::uppercase) + " prayer")
}

/**
 * This program with each of the five prayers as a task in the section after it: added at the top
 * (under its messages) of the first section after the prayer, unless the program has the prayer as
 * a task already. Nothing else is touched. The section after a prayer is one tied to it that names
 * it («بعد صلاة الفجر»), or whose time is the prayer's own; a prayer without one gets no task. The
 * task is in the section's language. [library] is the program's, for the tasks in its subsections.
 * Only looked at: the prayers of the sections [inSections] accepts (every one, unless told).
 */
fun Program.withPrayerTasks(library: Library, inSections: (ProgramSection) -> Boolean = { true }): Program {
    val shown = resolvedWith(library).sections
    val taken = ids.toMutableSet()
    return Prayer.entries.filter { it.isPrayer }.fold(this) { program, prayer ->
        val has = shown.any { section ->
            section.anchor?.prayer == prayer && section.items.any { it.type == ItemType.TASK && it.isPrayerByTitle(prayer) }
        }
        val (ar, en) = shortNames.getValue(prayer)
        val after = program.sections.filter { it.anchor?.prayer == prayer && !it.isBeforeItsPrayer }.sortedBy { it.anchor?.offsetMinutes }
        val section = after.firstOrNull { section -> ArabicText.searchKey(section.title).let { ArabicText.searchKey(ar) in it || en in it } }
            ?: after.firstOrNull { it.anchor?.offsetMinutes == 0 }
        if (has || section == null || !inSections(section)) return@fold program
        // The same id every time, so the built-in programs' is the one a stored copy of them gets.
        val id = (section.id + PRAYER_TASK_SUFFIX).takeIf(taken::add) ?: newId()
        val task = prayerTask(prayer, id, arabic = section.title.none { it in 'a'..'z' || it in 'A'..'Z' })
        val top = section.items.indexOfFirst { it.type != ItemType.NOTICE }.let { if (it < 0) section.items.size else it }
        program.updateSection(section.id) { it.copy(items = it.items.take(top) + task + it.items.drop(top)) }
    }
}

/** Every program with its prayers as tasks ([Program.withPrayerTasks]). */
fun ProgramStore.withPrayerTasks(): ProgramStore = copy(programs = programs.map { it.withPrayerTasks(libraryOf(it.id)) })

/** A new program's sections: one after each of the five prayers, tied to it, with only the prayer as its task. */
fun afterPrayerSections(arabic: Boolean): List<ProgramSection> =
    // The times are the ones shown until a city is chosen; then each follows its prayer.
    listOf(Prayer.FAJR to 5 * 60, Prayer.DHUHR to 12 * 60, Prayer.ASR to 15 * 60 + 30, Prayer.MAGHRIB to 18 * 60, Prayer.ISHA to 19 * 60 + 30).map { (prayer, minutes) ->
        val (ar, en) = shortNames.getValue(prayer)
        val id = newId()
        ProgramSection(
            id = id,
            title = if (arabic) "بعد صلاة $ar" else "After " + en.replaceFirstChar(Char::uppercase) + " prayer",
            reminderMinutes = minutes,
            anchor = SectionAnchor(prayer),
            items = listOf(prayerTask(prayer, id + PRAYER_TASK_SUFFIX, arabic)),
        )
    }

/**
 * A prayer template's steps with the prayer first: the task that is the prayer itself («الصلاة»),
 * moved there, or added (in the template's language); any other template as it is.
 */
fun SectionTemplate.withPrayerFirst(): SectionTemplate {
    if (!forPrayer) return this
    val items = section.items
    val at = items.indexOfFirst { it.isPrayerItself() }
    if (at == 0) return this
    val task = items.getOrNull(at) ?: ProgramItem(
        type = ItemType.TASK,
        title = if (section.title.any { it in 'a'..'z' || it in 'A'..'Z' }) "Prayer" else "الصلاة",
    )
    return copy(section = section.copy(items = listOf(task) + items.filterNot { it.id == task.id }))
}

/** Whether the step is a prayer itself: «الصلاة», or one of the five by name («صلاة العصر»). */
fun ProgramItem.isPrayerItself(): Boolean =
    type == ItemType.TASK && !isBlock && Prayer.entries.any { it.isPrayer && isPrayerByTitle(it) }

/**
 * A new section from the template, in place of [blank] (a new section at its place: its time): the
 * template's title, icon, description and steps (each with an id of its own), a prayer template's
 * first step the task of [blank]'s prayer («صلاة العصر»), when it has one.
 */
fun SectionTemplate.startSection(blank: ProgramSection): ProgramSection {
    val prayer = blank.anchor?.prayer?.takeIf { it.isPrayer }
    val items = withPrayerFirst().section.items.mapIndexed { i, item ->
        if (i == 0 && forPrayer && prayer != null) {
            // In the language of the template's own «الصلاة».
            prayerTask(prayer, newId(), arabic = item.title.none { it in 'a'..'z' || it in 'A'..'Z' })
        } else {
            item.copy(id = newId())
        }
    }
    return blank.copy(title = section.title, icon = section.icon, note = section.note, items = items)
}

/** The end of the id of a prayer's task, after its section's. */
private const val PRAYER_TASK_SUFFIX = "_salat"
