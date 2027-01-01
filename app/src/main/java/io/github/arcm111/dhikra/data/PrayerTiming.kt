package io.github.arcm111.dhikra.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** When a prayer was checked off: [elapsed] minutes into its time, of [length] (up to the next prayer). */
data class Timing(val elapsed: Int, val length: Int) {
    /** How far into its time: 0 at its start, 1 at its end (or after it). */
    val fraction: Float get() = (elapsed.toFloat() / length.coerceAtLeast(1)).coerceIn(0f, 1f)

    val third: PrayerThird get() = PrayerThird.of(fraction)
}

/**
 * The third of its time a prayer was prayed in, by when it was checked off: the first, the second,
 * or the last. Its colour the less light the later («less noor»): a light green, a darker one, the
 * darkest.
 */
enum class PrayerThird(val argb: Int) {
    FIRST(0xFFA6DFC0.toInt()),
    SECOND(0xFF4FA67A.toInt()),
    LAST(0xFF1F6446.toInt());

    companion object {
        fun of(fraction: Float): PrayerThird = when {
            fraction <= 1f / 3 -> FIRST
            fraction <= 2f / 3 -> SECOND
            else -> LAST
        }
    }
}

/**
 * When [prayer] would be checked off at [nowMinutes] of the program's day of these times: minutes
 * into its time, of its length (الفجر up to sunrise, العشاء up to the next الفجر). Null for sunrise.
 */
fun PrayerTimetable.timingAt(prayer: Prayer, nowMinutes: Int): Timing? {
    if (!prayer.isPrayer) return null
    val fajr = at(Prayer.FAJR)
    fun sinceFajr(minutes: Int) = Math.floorMod(minutes - fajr, 24 * 60)
    val start = sinceFajr(at(prayer))
    val end = if (prayer == Prayer.ISHA) 24 * 60 else sinceFajr(at(Prayer.entries[prayer.ordinal + 1]))
    val length = (end - start).coerceAtLeast(1)
    return Timing((sinceFajr(nowMinutes) - start).coerceAtLeast(0), length)
}

/**
 * How many minutes of [prayer]'s time have gone by at [nowMinutes] of the program's day of these
 * times, up to its last one: the latest it can have been prayed in its time. Null before it began
 * (and for sunrise).
 */
fun PrayerTimetable.latestTiming(prayer: Prayer, nowMinutes: Int): Timing? {
    val timing = timingAt(prayer, nowMinutes) ?: return null
    val fajr = at(Prayer.FAJR)
    if (Math.floorMod(nowMinutes - fajr, 24 * 60) < Math.floorMod(at(prayer) - fajr, 24 * 60)) return null
    return timing.copy(elapsed = timing.elapsed.coerceAtMost(timing.length - 1))
}

/** The periods the prayers' timing is shown over. */
enum class TimingPeriod { DAY, WEEK, MONTH, YEAR }

/**
 * The prayers' timing over a period: its [points] — the day's prayers, a day each in a week or a
 * month, a month each in a year — each with its [keys] (the prayer's name, `yyyy-MM-dd` or
 * `yyyy-MM`), how far into their time its prayers were checked off on average (0 at the start, 1
 * at the end; null: none to tell) and how many were [missed]; over the whole period, how many fell
 * in each third ([thirds]), the [overall] average, and the prayers missed in all.
 */
data class TimingChart(
    val keys: List<String>,
    val points: List<Float?>,
    val missed: List<Int>,
    val thirds: Map<PrayerThird, Int>,
    val overall: Float?,
) {
    val prayers: Int get() = thirds.values.sum()
    val missedTotal: Int get() = missed.sum()
    val isEmpty: Boolean get() = prayers == 0 && missedTotal == 0
}

/** [day]'s prayers: how far into its time each checked off one was (those with no time kept left out), and how many were missed. */
private class DayTimings(val fractions: List<Float>, val missed: Int)

/**
 * [day]'s prayers: those checked off with their time kept, and those missed — made up or not; on
 * [today] only the missed ones whose time has ended (by [times] at [nowMinutes]). [only]: one prayer.
 */
private fun PrayerLog.timings(day: String, today: String, times: PrayerTimetable?, nowMinutes: Int, only: Prayer? = null): DayTimings {
    val record = days[day] ?: return DayTimings(emptyList(), 0)
    val missed = missed(day, today, times, nowMinutes).map { it.prayer }.filter { only == null || it == only }
    val fractions = Prayer.entries.filter { (only == null || it == only) && it !in missed && it in record.done }
        .mapNotNull { record.timing[it]?.fraction }
    return DayTimings(fractions, missed.size)
}

/** The timing chart of [period], to [today] (the program's day) and now ([times], [nowMinutes]). */
fun PrayerLog.timingChart(period: TimingPeriod, today: String, times: PrayerTimetable?, nowMinutes: Int): TimingChart {
    fun daysBack(count: Int): List<String> = generateSequence(today, ProgramRepository::dayBefore).take(count).toList().reversed()
    return when (period) {
        TimingPeriod.DAY -> {
            val prayers = Prayer.entries.filter { it.isPrayer }
            chart(prayers.map { it.name }, prayers.map { listOf(timings(today, today, times, nowMinutes, only = it)) })
        }
        TimingPeriod.WEEK, TimingPeriod.MONTH -> {
            val dates = daysBack(if (period == TimingPeriod.WEEK) 7 else 30)
            chart(dates, dates.map { listOf(timings(it, today, times, nowMinutes)) })
        }
        TimingPeriod.YEAR -> {
            val months = monthsBack(today, 12)
            chart(months, months.map { month -> days.keys.filter { it.startsWith(month) }.map { timings(it, today, times, nowMinutes) } })
        }
    }
}

private fun chart(keys: List<String>, points: List<List<DayTimings>>): TimingChart {
    val fractions = points.map { days -> days.flatMap { it.fractions } }
    val all = fractions.flatten()
    return TimingChart(
        keys = keys,
        points = fractions.map { if (it.isEmpty()) null else it.average().toFloat() },
        missed = points.map { days -> days.sumOf { it.missed } },
        thirds = PrayerThird.entries.associateWith { third -> all.count { PrayerThird.of(it) == third } },
        overall = if (all.isEmpty()) null else all.average().toFloat(),
    )
}

/** The [count] months to [today]'s (`yyyy-MM`), the oldest first. */
private fun monthsBack(today: String, count: Int): List<String> {
    val format = SimpleDateFormat("yyyy-MM", Locale.US)
    val calendar = Calendar.getInstance().apply {
        time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(today) ?: time
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return (0 until count).map {
        format.format(calendar.time).also { calendar.add(Calendar.MONTH, -1) }
    }.reversed()
}
