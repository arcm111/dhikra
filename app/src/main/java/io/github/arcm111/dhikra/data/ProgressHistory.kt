package io.github.arcm111.dhikra.data

import android.content.Context
import android.util.Log
import androidx.core.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The progress of past days, kept on the phone only, for an overall view of progress (by day, month
 * and year) to read later. Each day has two small files in `files/history/`:
 *
 * - `<day>.progress.json`: the day's progress as counted (step id → repetitions, daily counter
 *   counts), so a day can be taken up again (see [ProgramRepository.loadProgress]);
 * - `<day>.summary.json`: per program followed that day, each section's steps done and to do, and
 *   the daily counter's counts — what the overall view reads.
 *
 * One file per day keeps each save small however long the history grows. All methods do blocking
 * I/O: call them off the main thread.
 */
class ProgressHistory(context: Context) {

    private val dir = File(context.applicationContext.filesDir, DIR)

    /** The days with a record, oldest first (`yyyy-MM-dd`). */
    fun days(): List<String> =
        dir.list().orEmpty()
            .filter { it.endsWith(SUMMARY) || it.endsWith(PROGRESS) }
            .map { it.substringBefore('.') }
            .filter { DAY.matches(it) }
            .distinct()
            .sorted()

    fun saveProgress(day: String, progress: Map<String, Int>) {
        if (!DAY.matches(day)) return
        write(file(day, PROGRESS), JSONObject(progress.filterValues { it > 0 }).toString())
    }

    /** The progress counted on [day], or null when none was kept. */
    fun loadProgress(day: String): Map<String, Int>? {
        if (!DAY.matches(day)) return null
        val json = read(file(day, PROGRESS)) ?: return null
        return runCatching {
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { obj.getInt(it) }
        }.getOrNull()
    }

    /** Keeps [program]'s summary for [day] (replacing an earlier one), with the day's counter counts. */
    fun saveSummary(day: String, program: ProgramSummary, counters: Map<String, Int>) {
        if (!DAY.matches(day)) return
        val current = loadSummary(day) ?: DaySummary(day)
        val updated = current.copy(
            programs = current.programs.filterNot { it.programId == program.programId } + program,
            counters = counters,
        )
        write(file(day, SUMMARY), updated.encode().toString())
    }

    fun loadSummary(day: String): DaySummary? {
        if (!DAY.matches(day)) return null
        val json = read(file(day, SUMMARY)) ?: return null
        return runCatching { DaySummary.decode(JSONObject(json)) }
            .onFailure { Log.w(TAG, "Unreadable summary of $day", it) }
            .getOrNull()
    }

    private fun file(day: String, suffix: String) = AtomicFile(File(dir, day + suffix))

    private fun read(file: AtomicFile): String? =
        if (!file.baseFile.exists()) null else runCatching { file.readFully().decodeToString() }.getOrNull()

    private fun write(file: AtomicFile, text: String) {
        dir.mkdirs()
        val out = runCatching { file.startWrite() }.getOrElse {
            Log.w(TAG, "Unable to write ${file.baseFile}", it)
            return
        }
        try {
            out.write(text.encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            Log.w(TAG, "Unable to write ${file.baseFile}", e)
        }
    }

    companion object {
        private const val TAG = "ProgressHistory"
        private const val DIR = "history"
        private const val PROGRESS = ".progress.json"
        private const val SUMMARY = ".summary.json"
        private val DAY = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}

/** A section of a program on one day: its steps done of those to do. */
data class SectionSummary(
    val id: String,
    val title: String,
    /** Its time that day (minutes after midnight), or null for a section with no time. */
    val minutes: Int?,
    val done: Int,
    val total: Int,
) {
    val complete: Boolean get() = total > 0 && done >= total
}

/** A program followed on one day, section by section. */
data class ProgramSummary(
    val programId: String,
    val name: String,
    val sections: List<SectionSummary>,
) {
    val done: Int get() = sections.sumOf { it.done }
    val total: Int get() = sections.sumOf { it.total }

    companion object {
        /**
         * [schedule] (the program as resolved for the day: groups' texts filled in) summed up from
         * the day's [progress], as the screens count it: a step is done when its repetitions are
         * all read; a group's, when the texts it needs are read.
         */
        fun of(programId: String, schedule: Program, progress: Map<String, Int>): ProgramSummary =
            ProgramSummary(
                programId = programId,
                name = schedule.name,
                sections = schedule.sections.map { section ->
                    val steps = section.trackableItems
                    SectionSummary(
                        id = section.id,
                        title = section.title,
                        minutes = section.reminderMinutes,
                        done = steps.count { it.isCompleteIn(progress) },
                        total = steps.size,
                    )
                },
            )
    }
}

/** Whether this step is done in [progress]: all its repetitions, or the texts of its group it needs. */
fun ProgramItem.isCompleteIn(progress: Map<String, Int>): Boolean {
    if (target <= 0) return false
    val done = if (isGroup) members.count { it.isCompleteIn(progress) }.coerceAtMost(target)
    else (progress[id] ?: 0).coerceAtMost(target)
    return done >= target
}

/** One day's record: the programs followed and the daily counter's counts (entry id → count). */
data class DaySummary(
    val day: String,
    val programs: List<ProgramSummary> = emptyList(),
    val counters: Map<String, Int> = emptyMap(),
) {
    fun encode(): JSONObject = JSONObject().apply {
        put("day", day)
        put("programs", JSONArray().apply {
            programs.forEach { program ->
                put(JSONObject().apply {
                    put("id", program.programId)
                    put("name", program.name)
                    put("sections", JSONArray().apply {
                        program.sections.forEach { s ->
                            put(JSONObject().apply {
                                put("id", s.id)
                                put("title", s.title)
                                s.minutes?.let { put("time", formatTime24(it)) }
                                put("done", s.done)
                                put("total", s.total)
                            })
                        }
                    })
                })
            }
        })
        put("counters", JSONObject(counters))
    }

    companion object {
        fun decode(json: JSONObject): DaySummary {
            val programs = json.optJSONArray("programs") ?: JSONArray()
            val counters = json.optJSONObject("counters") ?: JSONObject()
            return DaySummary(
                day = json.optString("day"),
                programs = (0 until programs.length()).map { i ->
                    val p = programs.getJSONObject(i)
                    val sections = p.optJSONArray("sections") ?: JSONArray()
                    ProgramSummary(
                        programId = p.optString("id"),
                        name = p.optString("name"),
                        sections = (0 until sections.length()).map { j ->
                            val s = sections.getJSONObject(j)
                            SectionSummary(
                                id = s.optString("id"),
                                title = s.optString("title"),
                                minutes = parseTime24(s.optString("time").ifEmpty { null }),
                                done = s.optInt("done"),
                                total = s.optInt("total"),
                            )
                        },
                    )
                },
                counters = counters.keys().asSequence().associateWith { counters.optInt(it) },
            )
        }
    }
}
