package io.github.arcm111.dhikra.ui.today

import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.prayerTasks
import io.github.arcm111.dhikra.ui.uiDigits

private const val MINUTES_PER_DAY = 24 * 60

/** Something placed inside a [DayPeriod], at [minutes] after midnight. */
sealed interface PeriodEntry {
    val minutes: Int

    /**
     * A section of the program, at its reminder time; [passed] once a later section of the
     * current period has started, or its period is over.
     */
    data class Section(val section: ProgramSection, override val minutes: Int, val passed: Boolean = false) : PeriodEntry

    /** The current time. */
    data class Now(override val minutes: Int) : PeriodEntry
}

/**
 * A stretch of the day from one prayer time ([start]) to the next ([end]), holding the sections
 * whose time falls inside it and, when it is the [current] one, the current time. The schedule runs
 * from الفجر: العشاء lasts until the next الفجر, the night's sections (قيام الليل...) at its end.
 *
 * Without a city there are no prayer times: one period with no [prayer] holds the whole day.
 */
data class DayPeriod(
    val prayer: Prayer?,
    val start: Int,
    val end: Int,
    val current: Boolean,
    /** Minutes until [prayer] when it is the coming prayer, else null. */
    val untilPrayer: Int?,
    val entries: List<PeriodEntry>,
    /** The period ended earlier today. */
    val passed: Boolean = false,
) {
    /** Tells the periods apart. */
    val key: String get() = prayer?.name ?: "day"
}

/** The sections of a period, in their order. */
val DayPeriod.sections: List<ProgramSection> get() = entries.filterIsInstance<PeriodEntry.Section>().map { it.section }

/**
 * The day at a glance: its [periods] from الفجر to the next, in order, and the sections with no
 * time ([untimed]). [prayers] are the prayer times themselves, each running until the next prayer
 * (العشاء until the next الفجر): what the prayer-time card counts down; empty without a city.
 */
data class DayTimeline(
    val periods: List<DayPeriod>,
    val untimed: List<ProgramSection>,
    val prayers: List<DayPeriod> = emptyList(),
) {
    /** Position of the prayer time going on in [prayers]. */
    val prayerIndex: Int get() = prayers.indexOfFirst { it.current }

    /** Position of the period the current time falls in. */
    val currentIndex: Int get() = periods.indexOfFirst { it.current }

    /**
     * The period to show as "now": the one going on if a section of it is still to do ([finished]
     * tells), else the next one that has such a section; the one going on when nothing is left.
     */
    fun periodAtHand(finished: (ProgramSection) -> Boolean): DayPeriod? {
        val from = currentIndex.coerceAtLeast(0)
        return periods.drop(from).firstOrNull { period -> period.sections.any { !finished(it) } }
            ?: periods.getOrNull(currentIndex)
    }

    /**
     * The section whose time it is: the last one to have started in the current period, read on
     * the city's clock like the periods (so it always agrees with them). Null before the period's
     * first section.
     */
    val nowSectionId: String?
        get() = periods.firstOrNull { it.current }?.entries
            ?.takeWhile { it !is PeriodEntry.Now }
            ?.filterIsInstance<PeriodEntry.Section>()
            ?.lastOrNull()?.section?.id
}

/** Marks what the current time has left behind: the sections before the current one, and [period]'s
 * own sections when the whole period is over. */
private fun markPassed(period: DayPeriod): DayPeriod {
    if (period.passed) {
        return period.copy(entries = period.entries.map { if (it is PeriodEntry.Section) it.copy(passed = true) else it })
    }
    if (!period.current) return period
    val nowAt = period.entries.indexOfFirst { it is PeriodEntry.Now }
    val lastStarted = period.entries.subList(0, nowAt.coerceAtLeast(0)).indexOfLast { it is PeriodEntry.Section }
    return period.copy(
        entries = period.entries.mapIndexed { index, entry ->
            if (entry is PeriodEntry.Section && index < lastStarted) entry.copy(passed = true) else entry
        }
    )
}

/**
 * Splits the day into the periods of [timetable]'s prayers, from الفجر (الفجر → الشروق → الظهر →
 * العصر → المغرب → العشاء → the next الفجر), and places each timed section of [sections] in the
 * period its reminder time falls in, in time order; sections of the same minute keep the program's
 * order, and the current time [nowMinutes] comes after what starts that minute. العشاء's period
 * holds the evening's sections then the night's (after midnight). The day is the program's (see
 * [io.github.arcm111.dhikra.data.ProgramDay]): before الفجر it is still the night of the day that
 * began at the last الفجر, everything before العشاء over.
 * Without a [timetable], one period holds every timed section. The timeline's
 * [DayTimeline.prayers] are the same periods.
 */
fun buildDayTimeline(
    sections: List<ProgramSection>,
    timetable: PrayerTimetable?,
    nowMinutes: Int,
): DayTimeline {
    val timed = sections.mapNotNull { section -> section.reminderMinutes?.let { PeriodEntry.Section(section, it) } }
    val untimed = sections.filter { it.reminderMinutes == null }
    val now = PeriodEntry.Now(nowMinutes)

    // Minutes from a period's start; the night period wraps past midnight.
    fun offset(minutes: Int, start: Int) = Math.floorMod(minutes - start, MINUTES_PER_DAY)
    // sortedWith is stable: sections of the same minute stay in program order.
    fun ordered(entries: List<PeriodEntry>, start: Int) = entries.sortedWith(
        compareBy<PeriodEntry> { offset(it.minutes, start) }.thenBy { if (it is PeriodEntry.Now) 1 else 0 }
    )

    if (timetable == null) {
        return DayTimeline(
            listOf(markPassed(DayPeriod(null, 0, MINUTES_PER_DAY, current = true, untilPrayer = null, ordered(timed + now, 0)))),
            untimed,
        )
    }
    val next = timetable.next(nowMinutes)
    val prayers = Prayer.entries
    val fajr = timetable.at(Prayer.FAJR)
    val isha = timetable.at(Prayer.ISHA)
    // Before الفجر (when العشاء starts before midnight): the night of the day begun at the last
    // الفجر, after its midnight.
    val dayMinutes = if (isha > fajr && nowMinutes < fajr) nowMinutes + MINUTES_PER_DAY else nowMinutes
    val periods = prayers.mapIndexed { index, prayer ->
        val start = timetable.at(prayer)
        val end = timetable.at(prayers[(index + 1) % prayers.size])
        fun within(minutes: Int) = offset(minutes, start) < offset(end, start)
        val current = within(nowMinutes)
        markPassed(
            DayPeriod(
                prayer = prayer,
                start = start,
                end = end,
                current = current,
                untilPrayer = next.inMinutes.takeIf { prayer == next.prayer },
                entries = ordered(timed.filter { within(it.minutes) } + listOfNotNull(now.takeIf { current }), start),
                // Over earlier in the day: it ended before now (العشاء's, which runs past midnight, never is).
                passed = !current && start < end && end <= dayMinutes,
            )
        )
    }
    return DayTimeline(periods, untimed, periods)
}

// ---------------------------------------------------------------- The prayer-time card

/** Minutes before the next prayer from which the time going on is shown as closing (red). */
const val CLOSING_MINUTES = 15

/**
 * The share (0 to 1) of the period from [start] to [end] (minutes of the day) that has passed at
 * [now]; the period may run past midnight (Isha to Fajr).
 */
fun periodShare(start: Int, end: Int, now: Int): Float {
    val length = Math.floorMod(end - start, MINUTES_PER_DAY).let { if (it == 0) MINUTES_PER_DAY else it }
    val passed = Math.floorMod(now - start, MINUTES_PER_DAY)
    return (passed.toFloat() / length).coerceIn(0f, 1f)
}

/** Minutes from [now] until [end] (minutes of the day), across midnight if need be. */
fun minutesLeft(end: Int, now: Int): Int = Math.floorMod(end - now, MINUTES_PER_DAY)

/** Whether so few minutes are left of the time going on that it is shown as closing. */
fun isClosing(minutesLeft: Int): Boolean = minutesLeft <= CLOSING_MINUTES

/**
 * The row (0 or 1) of each label at [positions] along a line, so that two labels on one row are
 * at least [minGap] apart: in order along the line, a label takes the first row with room, and
 * the second of two that would clash drops to the next row (row 0 if neither has room).
 */
fun labelRows(positions: List<Float>, minGap: Float): List<Int> {
    val rows = IntArray(positions.size)
    val lastOnRow = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
    positions.indices.sortedBy { positions[it] }.forEach { i ->
        val p = positions[i]
        val row = when {
            p - lastOnRow[0] >= minGap -> 0
            p - lastOnRow[1] >= minGap -> 1
            else -> 0
        }
        rows[i] = row
        lastOnRow[row] = p
    }
    return rows.toList()
}

/** The sections of «الآن» and those coming up next, see [nowAndNext]. */
data class NowAndNext(val now: List<ProgramSection>, val next: List<ProgramSection>)

/**
 * [NowAndNext.now]: within the prayer time from [periodStart] to [periodEnd] (minutes of the day; it
 * may run past midnight), the timed sections whose time came last at [nowMinutes] — all of them when
 * several share that time. [NowAndNext.next]: the sections whose time comes first after [nowMinutes],
 * whatever prayer time they belong to (past midnight, tomorrow's first) — all of them when several
 * share it. Sections without a time are left out.
 */
fun nowAndNext(sections: List<ProgramSection>, periodStart: Int, periodEnd: Int, nowMinutes: Int): NowAndNext {
    fun offset(minutes: Int) = Math.floorMod(minutes - periodStart, MINUTES_PER_DAY)
    val now = offset(nowMinutes)
    val timed = sections.filter { it.reminderMinutes != null }.map { it to offset(it.reminderMinutes!!) }
    val due = timed.filter { (_, at) -> at <= now }
    val latest = due.maxOfOrNull { it.second }
    val current = due.filter { it.second == latest }.map { it.first }
    // The next to do, across the whole day: the soonest after now that is not already «now».
    val ahead = sections
        .filter { it.reminderMinutes != null && it !in current }
        .map { it to Math.floorMod(it.reminderMinutes!! - nowMinutes, MINUTES_PER_DAY) }
        .filter { (_, inMinutes) -> inMinutes > 0 }
    val soonest = ahead.minOfOrNull { it.second }
    return NowAndNext(now = current, next = ahead.filter { it.second == soonest }.map { it.first })
}

/**
 * The sections holding the prayer going on ([prayers]) while it is not prayed: its tasks
 * ([prayerTasks]) that are not all [done]. From the prayer's time until it ends, whatever other
 * sections come due meanwhile; empty once it is prayed, outside a prayer's time, or without a city.
 */
fun DayTimeline.prayerToPray(sections: List<ProgramSection>, done: (ProgramItem) -> Boolean): List<ProgramSection> {
    val prayer = prayers.getOrNull(prayerIndex)?.prayer ?: return emptyList()
    return prayerTasks(sections, prayer).filterNot { done(it.step) }.map { it.section }.distinctBy { it.id }
}

/** The sections left to do: [count] of them, [before] the next prayer, or (null) in the rest of the day. */
data class SectionsLeft(val count: Int, val before: Prayer?)

/**
 * How many of [sections] still have a step to do ([open] tells): those of the period going on while
 * it has some and a prayer follows it, else the whole day's.
 */
fun DayTimeline.sectionsLeft(sections: List<ProgramSection>, open: (ProgramSection) -> Boolean): SectionsLeft {
    val now = periods.getOrNull(currentIndex)?.sections?.count(open) ?: 0
    val next = periods.getOrNull(currentIndex + 1)?.prayer
    return if (now > 0 && next != null) SectionsLeft(now, next) else SectionsLeft(sections.count(open), null)
}

/** The time left as a countdown: «١:٠٤:٠٩» (h:mm:ss), then without the hours «٤:٣٤», then the seconds alone «٥٩». */
fun countdownText(seconds: Int): String {
    val units = listOf(seconds / 3600, seconds % 3600 / 60, seconds % 60).dropWhile { it == 0 }.ifEmpty { listOf(0) }
    return uiDigits(units.mapIndexed { i, unit -> if (i == 0) "$unit" else "$unit".padStart(2, '0') }.joinToString(":"))
}

/**
 * The day's sections with a step left to do ([open] tells) whose time has passed, in the day's
 * order, then the ones with no time (theirs is the whole day); without those due now ([due], ids).
 * The ones still to come are left out: they show when their time does.
 */
fun DayTimeline.stillToDo(due: Set<String>, open: (ProgramSection) -> Boolean): List<ProgramSection> {
    val unfinished = mutableListOf<ProgramSection>()
    periods.forEach { period ->
        var started = period.passed || period.current
        period.entries.forEach { entry ->
            when (entry) {
                is PeriodEntry.Now -> started = false
                is PeriodEntry.Section -> if (started) unfinished += entry.section
            }
        }
    }
    return (unfinished + untimed).filter { it.id !in due && open(it) }
}
