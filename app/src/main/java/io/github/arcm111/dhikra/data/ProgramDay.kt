package io.github.arcm111.dhikra.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * The program's day: a program runs from الفجر to the next الفجر (its night prayers, its
 * sections after midnight, are still its day's). Its progress is kept under the date it began on,
 * so before الفجر the day is still the date before. Without a city (no الفجر known), the day
 * turns at midnight.
 */
object ProgramDay {

    /** The program's day now (`yyyy-MM-dd`), on the prayer city's clock. */
    fun today(context: Context): String {
        val app = context.applicationContext
        val cityId = ProgramRepository(app).loadPrayerCity()
        val source = cityId?.let { appPrayerTimes(app) }
        val zone = cityId?.let { source?.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        val now = Calendar.getInstance(zone)
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(now.time)
        val minutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val fajr = if (cityId == null || source == null) null else fajrOf(cityId, date) { source.timetable(cityId, date)?.at(Prayer.FAJR) }
        return of(date, minutes, fajr)
    }

    /** The program's day at [minutes] after midnight of [date], when الفجر is at [fajr]. */
    fun of(date: String, minutes: Int, fajr: Int?): String =
        if (fajr != null && minutes < fajr) ProgramRepository.dayBefore(date) else date

    /** The day's الفجر, worked out once per city and date (the day is asked for at every count). */
    @Volatile private var cached: Triple<String, String, Int?>? = null

    private fun fajrOf(cityId: String, date: String, compute: () -> Int?): Int? {
        cached?.let { (city, day, fajr) -> if (city == cityId && day == date) return fajr }
        return compute().also { cached = Triple(cityId, date, it) }
    }
}
