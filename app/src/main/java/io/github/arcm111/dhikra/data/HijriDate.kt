package io.github.arcm111.dhikra.data

import android.content.Context
import androidx.core.content.edit

/**
 * The Hijri date as the app shows it: Umm al-Qura, moved by the user's adjustment (moon sighting
 * where they live can begin a month a day earlier or later). A moment's Hijri date is Umm al-Qura's
 * for that moment shifted by [offsetDays] days. Also the occasions' own settings.
 */
object HijriDate {
    private const val PREFS = "hijri"
    private const val KEY_OFFSET = "offset_days"
    private const val KEY_OPTIONAL = "show_optional"
    private const val KEY_REMINDERS = "event_reminders"
    const val MAX_OFFSET = 2
    const val DAY_MS = 86_400_000L

    @Volatile
    private var cached = 0

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The adjustment (−2 to 2 days), read (and kept for [offsetDays] without a context). */
    fun offsetDays(context: Context): Int =
        prefs(context).getInt(KEY_OFFSET, 0).coerceIn(-MAX_OFFSET, MAX_OFFSET).also { cached = it }

    /** The adjustment last read (0 until it has been). */
    fun offsetDays(): Int = cached

    fun setOffsetDays(context: Context, days: Int) {
        val value = days.coerceIn(-MAX_OFFSET, MAX_OFFSET)
        prefs(context).edit { putInt(KEY_OFFSET, value) }
        cached = value
    }

    /** What to add to a moment to read its Hijri date from Umm al-Qura (ms). */
    fun shift(days: Int): Long = days * DAY_MS

    /** Umm al-Qura, in [zone]. */
    fun ummAlQura(zone: java.util.TimeZone): android.icu.util.IslamicCalendar =
        android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone(zone.id), android.icu.util.ULocale("ar")).apply {
            calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        }

    /** Whether the occasions not all observe are shown. */
    fun showOptional(context: Context): Boolean = prefs(context).getBoolean(KEY_OPTIONAL, true)

    fun setShowOptional(context: Context, value: Boolean) = prefs(context).edit { putBoolean(KEY_OPTIONAL, value) }

    /** Whether the occasions are reminded of, the evening before. */
    fun remindersOn(context: Context): Boolean = prefs(context).getBoolean(KEY_REMINDERS, true)

    fun setRemindersOn(context: Context, value: Boolean) = prefs(context).edit { putBoolean(KEY_REMINDERS, value) }

    /** An occasion coming: [event], [daysAway] from today, on the Hijri [month] (1–12) [day] of [year], at [millis]. */
    data class Coming(val event: IslamicEvent, val daysAway: Int, val year: Int, val month: Int, val day: Int, val millis: Long)

    /**
     * The next occasions (not the fasts) from [now], in [zone]: each once (one of several days in a
     * row — the first ten, Tashriq, the odd nights — only the first), up to [count] of them.
     */
    fun coming(now: Long, zone: java.util.TimeZone, offsetDays: Int, withOptional: Boolean, count: Int = 4): List<Coming> {
        val hijri = ummAlQura(zone)
        val local = java.util.Calendar.getInstance(zone).apply {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            set(java.util.Calendar.MINUTE, 0)
        }
        val lastSeen = HashMap<IslamicEvent, Int>()
        val out = mutableListOf<Coming>()
        for (i in 0..400) {
            val millis = local.timeInMillis
            hijri.timeInMillis = millis + shift(offsetDays)
            val month = hijri.get(android.icu.util.Calendar.MONTH) + 1
            val day = hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)
            val year = hijri.get(android.icu.util.Calendar.EXTENDED_YEAR)
            IslamicEvents.occasions(IslamicEvents.on(month, day, local.get(java.util.Calendar.DAY_OF_WEEK), withOptional)).forEach { event ->
                val seen = lastSeen[event]
                lastSeen[event] = i
                if (seen == null || i - seen > 12) out += Coming(event, i, year, month, day, millis)
            }
            if (out.size >= count) break
            local.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return out.take(count)
    }
}
