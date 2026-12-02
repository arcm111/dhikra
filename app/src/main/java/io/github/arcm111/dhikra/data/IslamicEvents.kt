package io.github.arcm111.dhikra.data

import androidx.annotation.StringRes
import io.github.arcm111.dhikra.R
import java.util.Calendar

/** How an occasion is shown: a major one (agreed), one observed by some, or a recommended fast. */
enum class EventKind { MAJOR, OBSERVED_BY_SOME, FAST }

/**
 * The Sunni occasions of the Hijri year and its recommended fasts, each with a [title] and a short
 * [note]; the rules that place them are in [IslamicEvents.on].
 */
enum class IslamicEvent(val kind: EventKind, @StringRes val title: Int, @StringRes val note: Int) {
    NEW_YEAR(EventKind.MAJOR, R.string.event_new_year, R.string.event_new_year_note),
    ASHURA(EventKind.MAJOR, R.string.event_ashura, R.string.event_ashura_note),
    MAWLID(EventKind.OBSERVED_BY_SOME, R.string.event_mawlid, R.string.event_mawlid_note),
    ISRA_MIRAJ(EventKind.OBSERVED_BY_SOME, R.string.event_isra, R.string.event_isra_note),
    MID_SHABAN(EventKind.OBSERVED_BY_SOME, R.string.event_mid_shaban, R.string.event_mid_shaban_note),
    RAMADAN(EventKind.MAJOR, R.string.event_ramadan, R.string.event_ramadan_note),
    ODD_NIGHT(EventKind.MAJOR, R.string.event_odd_night, R.string.event_odd_night_note),
    EID_FITR(EventKind.MAJOR, R.string.event_eid_fitr, R.string.event_eid_fitr_note),
    FIRST_TEN(EventKind.MAJOR, R.string.event_first_ten, R.string.event_first_ten_note),
    TARWIYAH(EventKind.MAJOR, R.string.event_tarwiyah, R.string.event_tarwiyah_note),
    ARAFAH(EventKind.MAJOR, R.string.event_arafah, R.string.event_arafah_note),
    EID_ADHA(EventKind.MAJOR, R.string.event_eid_adha, R.string.event_eid_adha_note),
    TASHRIQ(EventKind.MAJOR, R.string.event_tashriq, R.string.event_tashriq_note),

    FAST_TASUA(EventKind.FAST, R.string.fast_tasua, R.string.fast_tasua_note),
    FAST_ASHURA(EventKind.FAST, R.string.fast_ashura, R.string.fast_ashura_note),
    FAST_ARAFAH(EventKind.FAST, R.string.fast_arafah, R.string.fast_arafah_note),
    FAST_SHAWWAL(EventKind.FAST, R.string.fast_shawwal, R.string.fast_shawwal_note),
    FAST_WHITE_DAYS(EventKind.FAST, R.string.fast_white_days, R.string.fast_white_days_note),
    FAST_MONDAY_THURSDAY(EventKind.FAST, R.string.fast_monday_thursday, R.string.fast_monday_thursday_note),
}

/** Where the occasions fall: by the Hijri month (1 to 12) and day, and the weekday for some fasts. */
object IslamicEvents {
    const val MUHARRAM = 1
    const val RABI_AWWAL = 3
    const val RAJAB = 7
    const val SHABAN = 8
    const val RAMADAN = 9
    const val SHAWWAL = 10
    const val DHU_HIJJAH = 12

    /**
     * The occasions of the Hijri [month]'s [day] (that day's [weekday], as [Calendar.DAY_OF_WEEK]),
     * major first, then those observed by some ([withOptional]), then the fasts. No fast is marked
     * where fasting is not done (the Eids, the days of Tashriq) or is due anyway (Ramadan).
     */
    fun on(month: Int, day: Int, weekday: Int, withOptional: Boolean = true): List<IslamicEvent> = buildList {
        when (month) {
            MUHARRAM -> {
                if (day == 1) add(IslamicEvent.NEW_YEAR)
                if (day == 10) add(IslamicEvent.ASHURA)
            }
            RABI_AWWAL -> if (day == 12 && withOptional) add(IslamicEvent.MAWLID)
            RAJAB -> if (day == 27 && withOptional) add(IslamicEvent.ISRA_MIRAJ)
            SHABAN -> if (day == 15 && withOptional) add(IslamicEvent.MID_SHABAN)
            RAMADAN -> {
                if (day == 1) add(IslamicEvent.RAMADAN)
                if (day in 21..29 && day % 2 == 1) add(IslamicEvent.ODD_NIGHT)
            }
            SHAWWAL -> if (day == 1) add(IslamicEvent.EID_FITR)
            DHU_HIJJAH -> when (day) {
                8 -> add(IslamicEvent.TARWIYAH)
                9 -> add(IslamicEvent.ARAFAH)
                10 -> add(IslamicEvent.EID_ADHA)
                11, 12, 13 -> add(IslamicEvent.TASHRIQ)
            }
        }
        if (month == DHU_HIJJAH && day in 1..9) add(IslamicEvent.FIRST_TEN)
        // The fasts: none in Ramadan (all of it is fasted), on an Eid or in the days of Tashriq.
        val noFast = month == RAMADAN || (month == SHAWWAL && day == 1) || (month == DHU_HIJJAH && day in 10..13)
        if (!noFast) {
            if (month == MUHARRAM && day == 9) add(IslamicEvent.FAST_TASUA)
            if (month == MUHARRAM && day == 10) add(IslamicEvent.FAST_ASHURA)
            if (month == DHU_HIJJAH && day == 9) add(IslamicEvent.FAST_ARAFAH)
            if (month == SHAWWAL && day in 2..7) add(IslamicEvent.FAST_SHAWWAL)
            if (day in 13..15) add(IslamicEvent.FAST_WHITE_DAYS)
            if (weekday == Calendar.MONDAY || weekday == Calendar.THURSDAY) add(IslamicEvent.FAST_MONDAY_THURSDAY)
        }
    }

    /** The occasions shown large (not the fasts). */
    fun occasions(events: List<IslamicEvent>): List<IslamicEvent> = events.filter { it.kind != EventKind.FAST }
}
