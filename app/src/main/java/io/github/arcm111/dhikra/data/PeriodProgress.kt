package io.github.arcm111.dhikra.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The spans the overall progress is read over. */
enum class ProgressPeriod { DAY, WEEK, MONTH, YEAR }

/**
 * A program's progress over a [ProgressPeriod]: its steps [done] of [total] on the days it has a
 * record for ([days]), and each part of the period's share done — a day each in a week or a month,
 * a month each in a year — null for a part with no record (to come, or not followed).
 */
data class PeriodProgress(val done: Int, val total: Int, val days: Int, val parts: List<Float?>) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

/**
 * The progress over the [period] that holds [today] (`yyyy-MM-dd`): the calendar week (from
 * [weekStart]), month or year, up to today, from each day's summary of the program ([summaryOf];
 * null for a day without one). A day: [today] alone.
 */
fun periodProgress(
    period: ProgressPeriod,
    today: String,
    weekStart: Int = Calendar.SATURDAY,
    summaryOf: (String) -> ProgramSummary?,
): PeriodProgress {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val now = Calendar.getInstance().apply { time = format.parse(today) ?: return PeriodProgress(0, 0, 0, emptyList()) }
    val start = (now.clone() as Calendar).apply {
        when (period) {
            ProgressPeriod.DAY -> Unit
            ProgressPeriod.WEEK -> while (get(Calendar.DAY_OF_WEEK) != weekStart) add(Calendar.DAY_OF_YEAR, -1)
            ProgressPeriod.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
            ProgressPeriod.YEAR -> set(Calendar.DAY_OF_YEAR, 1)
        }
    }
    // The days of the period up to today, each with its record (if any).
    val days = generateSequence(start) { (it.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) } }
        .takeWhile { !it.after(now) }
        .map { day -> day.clone() as Calendar to summaryOf(format.format(day.time)) }
        .toList()
    val recorded = days.mapNotNull { it.second }.filter { it.total > 0 }
    fun share(summaries: List<ProgramSummary>): Float? =
        summaries.filter { it.total > 0 }.takeIf { it.isNotEmpty() }?.let { list -> list.sumOf { it.done }.toFloat() / list.sumOf { it.total } }
    val parts: List<Float?> = when (period) {
        ProgressPeriod.DAY -> listOf(share(days.mapNotNull { it.second }))
        ProgressPeriod.WEEK -> List(7) { i -> days.getOrNull(i)?.second?.let { share(listOf(it)) } }
        ProgressPeriod.MONTH -> List(now.getActualMaximum(Calendar.DAY_OF_MONTH)) { i -> days.getOrNull(i)?.second?.let { share(listOf(it)) } }
        ProgressPeriod.YEAR -> List(12) { month -> share(days.filter { it.first.get(Calendar.MONTH) == month }.mapNotNull { it.second }) }
    }
    return PeriodProgress(recorded.sumOf { it.done }, recorded.sumOf { it.total }, recorded.size, parts)
}
