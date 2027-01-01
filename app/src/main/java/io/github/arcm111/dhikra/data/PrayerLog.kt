package io.github.arcm111.dhikra.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * A day's prayers: those the program followed had as tasks ([tracked]), those checked off ([done])
 * and when ([timing]: kept only for those seen being checked off), and those made up later (قضاء,
 * [madeUp]).
 */
data class DayPrayers(
    val tracked: Set<Prayer> = emptySet(),
    val done: Set<Prayer> = emptySet(),
    val madeUp: Set<Prayer> = emptySet(),
    val timing: Map<Prayer, Timing> = emptyMap(),
)

/** A prayer that was missed, and whether it has been made up since. */
data class MissedPrayer(val prayer: Prayer, val madeUp: Boolean)

/**
 * The prayers of each day since the app began to keep them ([start]), to tell the missed ones: those
 * left unchecked in the program when their time ended. The prayers whose time had already ended when
 * it began ([skipped], on the first day) are not held against the user. Days are the program's
 * (الفجر to الفجر, see [ProgramDay]), as `yyyy-MM-dd`.
 */
data class PrayerLog(
    val start: String? = null,
    val skipped: Set<Prayer> = emptySet(),
    val days: Map<String, DayPrayers> = emptyMap(),
) {
    /** The log, begun on [today] at [nowMinutes] if it was not yet. */
    fun begun(today: String, times: PrayerTimetable, nowMinutes: Int): PrayerLog =
        if (start != null) this else copy(start = today, skipped = Prayer.entries.filterTo(mutableSetOf()) { it.isPrayer && times.hasEnded(it, nowMinutes) })

    /** The days before [today] without a record since the last one: the app was not opened on them. */
    fun unrecorded(today: String): List<String> {
        val start = start ?: return emptyList()
        return generateSequence(ProgramRepository.dayBefore(today), ProgramRepository::dayBefore)
            .take(MAX_UNRECORDED)
            .takeWhile { it >= start && it !in days }
            .toList()
    }

    /**
     * [day]'s record: the program's prayers ([tracked]) and those checked off. One unchecked again is
     * no longer made up either, nor its time kept. One checked off since the day's record was last
     * kept gets its [timing] (null: none to tell, as on a day filled in afterwards).
     */
    fun with(day: String, tracked: Set<Prayer>, done: Set<Prayer>, timing: (Prayer) -> Timing? = { null }): PrayerLog {
        if (start == null || day < start) return this
        val kept = days[day]
        val before = kept ?: DayPrayers()
        val unchecked = before.done - done
        // Those already checked off when the day was first recorded: when is not known.
        val checked = if (kept == null) emptySet() else done - before.done
        val times = before.timing - unchecked + checked.mapNotNull { prayer -> timing(prayer)?.let { prayer to it } }
        val record = DayPrayers(if (day == start) tracked - skipped else tracked, done, before.madeUp - unchecked, times)
        return if (record == days[day]) this else copy(days = days + (day to record))
    }

    /**
     * [prayer] of [day] prayed in its time, as the user tells it afterwards: checked off, no longer
     * missed or made up, and when ([timing]; null: not known) in place of what was kept.
     */
    fun prayed(day: String, prayer: Prayer, timing: Timing?): PrayerLog {
        if (start == null || day < start || !prayer.isPrayer) return this
        val record = days[day] ?: DayPrayers()
        val times = if (timing == null) record.timing - prayer else record.timing + (prayer to timing)
        return copy(days = days + (day to record.copy(done = record.done + prayer, madeUp = record.madeUp - prayer, timing = times)))
    }

    /** [prayer] of [day] made up, or not after all. */
    fun madeUp(day: String, prayer: Prayer, made: Boolean): PrayerLog {
        val record = days[day] ?: return this
        return copy(days = days + (day to record.copy(madeUp = if (made) record.madeUp + prayer else record.madeUp - prayer)))
    }

    /**
     * The prayers missed on [day], the made up ones too, in the day's order; on [today] only those
     * whose time has ended at [nowMinutes] (none told without the prayer [times]).
     */
    fun missed(day: String, today: String, times: PrayerTimetable?, nowMinutes: Int): List<MissedPrayer> {
        val record = days[day] ?: return emptyList()
        if (day > today) return emptyList()
        return Prayer.entries.filter { prayer ->
            prayer in record.madeUp ||
                prayer in record.tracked - record.done && (day < today || times != null && times.hasEnded(prayer, nowMinutes))
        }.map { MissedPrayer(it, it in record.madeUp) }
    }

    /** How many prayers are left to make up on each day that has some. */
    fun toMakeUp(today: String, times: PrayerTimetable?, nowMinutes: Int): Map<String, Int> =
        days.keys.associateWith { day -> missed(day, today, times, nowMinutes).count { !it.madeUp } }.filterValues { it > 0 }

    fun encode(): JSONObject = JSONObject()
        .put("start", start)
        .put("skipped", skipped.encoded())
        .put("days", JSONObject().also { all ->
            days.forEach { (day, record) ->
                all.put(day, JSONObject().put("tracked", record.tracked.encoded()).put("done", record.done.encoded()).put("madeUp", record.madeUp.encoded()).apply {
                    // Each as [minutes into its time, its length].
                    if (record.timing.isNotEmpty()) put("timing", JSONObject().also { t -> record.timing.forEach { (p, v) -> t.put(p.name.lowercase(), JSONArray().put(v.elapsed).put(v.length)) } })
                })
            }
        })

    companion object {
        /** A year's days at most are filled in after the app was left unopened. */
        private const val MAX_UNRECORDED = 366

        fun decode(json: JSONObject): PrayerLog {
            val days = json.optJSONObject("days") ?: JSONObject()
            return PrayerLog(
                start = json.optString("start").ifEmpty { null },
                skipped = prayers(json.optJSONArray("skipped")),
                days = days.keys().asSequence().associateWith { day ->
                    days.getJSONObject(day).let { DayPrayers(prayers(it.optJSONArray("tracked")), prayers(it.optJSONArray("done")), prayers(it.optJSONArray("madeUp")), timing(it.optJSONObject("timing"))) }
                },
            )
        }

        private fun Set<Prayer>.encoded() = JSONArray(sorted().map { it.name.lowercase() })

        private fun timing(json: JSONObject?): Map<Prayer, Timing> =
            json?.keys()?.asSequence()?.mapNotNull { key ->
                val prayer = Prayer.entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: return@mapNotNull null
                val value = json.optJSONArray(key) ?: return@mapNotNull null
                if (value.length() < 2) null else prayer to Timing(value.optInt(0), value.optInt(1).coerceAtLeast(1))
            }?.toMap().orEmpty()

        private fun prayers(array: JSONArray?): Set<Prayer> =
            if (array == null) emptySet()
            else (0 until array.length()).mapNotNullTo(mutableSetOf()) { i -> Prayer.entries.firstOrNull { it.name.equals(array.optString(i), ignoreCase = true) } }
    }
}

/**
 * Whether [prayer]'s time has ended at [nowMinutes] of the program's day of these times: الفجر at
 * sunrise, the others at the next prayer. Before الفجر it is still the day before, so after
 * midnight all have ended but العشاء, which lasts until the day does.
 */
fun PrayerTimetable.hasEnded(prayer: Prayer, nowMinutes: Int): Boolean {
    val fajr = at(Prayer.FAJR)
    fun sinceFajr(minutes: Int) = Math.floorMod(minutes - fajr, 24 * 60)
    return when {
        !prayer.isPrayer || prayer == Prayer.ISHA -> false
        else -> sinceFajr(nowMinutes) >= sinceFajr(at(Prayer.entries[prayer.ordinal + 1]))
    }
}

/** The prayers [program]'s sections (resolved) have as tasks. */
fun trackedPrayers(sections: List<ProgramSection>): Set<Prayer> =
    Prayer.entries.filterTo(mutableSetOf()) { prayerTasks(sections, it).isNotEmpty() }

/** The prayers checked off in [progress], their tasks in [sections] all done ([strict]: only the tasks that name them, see [prayerTasks]). */
fun prayersDone(sections: List<ProgramSection>, progress: Map<String, Int>, strict: Boolean = false): Set<Prayer> =
    Prayer.entries.filterTo(mutableSetOf()) { prayer ->
        prayerTasks(sections, prayer, strict).let { tasks -> tasks.isNotEmpty() && tasks.all { it.step.isCompleteIn(progress) } }
    }

/**
 * [progress] with each prayer checked off in [programs]' sections (each resolved) checked off in all
 * of them, and one [unchecked] in all of them: a prayer is the same whatever the program. Only the
 * tasks that name the prayer are shared, not the others of its section.
 */
fun sharedPrayers(programs: List<List<ProgramSection>>, progress: Map<String, Int>, unchecked: Set<Prayer> = emptySet()): Map<String, Int> {
    val done = programs.fold(emptySet<Prayer>()) { done, sections -> done + prayersDone(sections, progress, strict = true) } - unchecked
    val out = progress.toMutableMap()
    programs.forEach { sections ->
        Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
            prayerTasks(sections, prayer, strict = true).forEach { task ->
                when (prayer) {
                    in done -> out[task.step.id] = task.step.target
                    in unchecked -> out.remove(task.step.id)
                    else -> Unit
                }
            }
        }
    }
    return out
}
