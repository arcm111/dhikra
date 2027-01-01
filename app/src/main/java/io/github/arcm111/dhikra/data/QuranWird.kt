package io.github.arcm111.dhikra.data

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * What was read of the Quran on a [day] (the program's, `yyyy-MM-dd`): the ayat [read] in the app
 * (their places in the whole Quran, see [QuranPages]; ranges in order, apart from each other, so an
 * ayah read twice counts once), and the pages added by hand, read elsewhere ([byHand]).
 */
data class DayReading(val day: String = "", val read: List<IntRange> = emptyList(), val byHand: Int = 0) {
    /** How many of the mushaf's pages that makes. */
    val pages: Float get() = QuranPages.count(read) + byHand

    /** The same in tenths of a page (what rounding took off a full page given back). */
    val tenths: Int get() = ((pages + ROUNDING) * 10).toInt()

    /** With the ayat [more] read too. */
    fun with(more: IntRange): DayReading {
        if (more.isEmpty()) return this
        val merged = mutableListOf<IntRange>()
        (read + listOf(more)).sortedBy { it.first }.forEach { range ->
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            else merged += range
        }
        return copy(read = merged)
    }

    fun encode(): JSONObject = JSONObject().put("day", day).put("byHand", byHand)
        .put("read", JSONArray().also { all -> read.forEach { all.put(JSONArray().put(it.first).put(it.last)) } })

    companion object {
        internal const val ROUNDING = 0.001f

        fun decode(json: JSONObject): DayReading {
            val read = json.optJSONArray("read") ?: JSONArray()
            val all = 0 until Quran.AYAH_COUNT
            val ranges = (0 until read.length()).mapNotNull { i ->
                read.optJSONArray(i)?.let { it.optInt(0, -1)..it.optInt(1, -1) }?.takeIf { !it.isEmpty() && it.first in all && it.last in all }
            }
            return ranges.fold(DayReading(json.optString("day"), byHand = json.optInt("byHand").coerceAtLeast(0))) { day, range -> day.with(range) }
        }
    }
}

/** The daily Quran target ([target] pages of the mushaf a day; 0: none set), and the last day's [reading]. */
data class WirdState(val target: Int = 0, val reading: DayReading = DayReading()) {
    /** What was read on [day]: a new day starts from nothing. */
    fun on(day: String): DayReading = if (reading.day == day) reading else DayReading(day)
}

/** Whether [target] pages were read (never without a target). */
fun DayReading.reaches(target: Int): Boolean = target > 0 && pages + DayReading.ROUNDING >= target

/**
 * The user's daily reading of the Quran (الوِرد): the target they set, and what they have read of it
 * today — the reader's pages stayed on long enough to be read, the ayat of a recitation followed, and
 * what they add by hand. Kept on the phone, with the reader's own memory.
 */
object QuranWird {
    private const val TAG = "QuranWird"
    private const val PREFS = "quran_reader"
    private const val KEY_TARGET = "daily_target"
    private const val KEY_READING = "day_reading"

    private val lock = Any()
    @Volatile private var current: MutableStateFlow<WirdState>? = null

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun flow(context: Context): MutableStateFlow<WirdState> = current ?: synchronized(lock) {
        current ?: MutableStateFlow(load(context)).also { current = it }
    }

    private fun load(context: Context): WirdState {
        val prefs = prefs(context)
        val reading = prefs.getString(KEY_READING, null)?.let { json ->
            runCatching { DayReading.decode(JSONObject(json)) }.onFailure { Log.w(TAG, "Unable to read the day's reading", it) }.getOrNull()
        }
        return WirdState(prefs.getInt(KEY_TARGET, 0).coerceIn(0, QuranPages.COUNT), reading ?: DayReading())
    }

    fun state(context: Context): StateFlow<WirdState> = flow(context)

    /** The target set to [pages] a day; 0: none any more. */
    fun setTarget(context: Context, pages: Int) = change(context) { it.copy(target = pages.coerceIn(0, QuranPages.COUNT)) }

    /** The pages read elsewhere on [day], as the user tells them. */
    fun setByHand(context: Context, day: String, pages: Int) =
        change(context) { it.copy(reading = it.on(day).copy(byHand = pages.coerceIn(0, QuranPages.COUNT))) }

    /** The [ayat] of [sura] read now. Blocking (it asks which day it is): call it off the main thread. */
    fun read(context: Context, sura: Int, ayat: IntRange) {
        if (sura !in 1..Quran.SURAH_COUNT) return
        val from = ayat.first.coerceAtLeast(1)
        val to = ayat.last.coerceAtMost(Quran.ayahCount(sura))
        if (from > to) return
        val day = ProgramDay.today(context)
        change(context) { it.copy(reading = it.on(day).with(QuranPages.indexOf(sura, from)..QuranPages.indexOf(sura, to))) }
    }

    private fun change(context: Context, transform: (WirdState) -> WirdState) = synchronized(lock) {
        val flow = flow(context)
        val after = transform(flow.value)
        if (after == flow.value) return@synchronized
        flow.value = after
        prefs(context).edit {
            putInt(KEY_TARGET, after.target)
            putString(KEY_READING, after.reading.encode().toString())
        }
    }
}
