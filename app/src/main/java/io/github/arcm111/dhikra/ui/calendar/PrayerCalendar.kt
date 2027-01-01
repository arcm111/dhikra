package io.github.arcm111.dhikra.ui.calendar

import androidx.compose.material3.HorizontalDivider
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.HijriDate
import io.github.arcm111.dhikra.data.MissedPrayer
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.prayer.rememberMinuteOfDay
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.launch
import java.util.TimeZone

/** What the calendars know of the prayers missed: how many are left to make up by day (`yyyy-MM-dd`), and a day's. */
internal class CalendarPrayers(
    val toMakeUp: Map<String, Int> = emptyMap(),
    val missedOn: (String) -> List<MissedPrayer> = { emptyList() },
    val onMadeUp: (String, Prayer, Boolean) -> Unit = { _, _, _ -> },
    /** A missed one prayed in its time after all, at these minutes of the day. */
    val onPrayed: (String, Prayer, Int) -> Unit = { _, _, _ -> },
    /** A day's prayer times in the user's city. */
    val timesOn: suspend (String) -> PrayerTimetable? = { null },
)

/** The prayers missed, as of now: a prayer of today is one once its time has ended. */
@Composable
internal fun rememberCalendarPrayers(
    state: UiState,
    onMadeUp: (String, Prayer, Boolean) -> Unit,
    onPrayed: (String, Prayer, Int) -> Unit = { _, _, _ -> },
    timesOn: suspend (String) -> PrayerTimetable? = { null },
): CalendarPrayers {
    val now = rememberMinuteOfDay(state.prayerTimes?.city?.timeZone)
    return remember(state.prayerLog, state.today, state.prayerTimes, now) {
        CalendarPrayers(
            toMakeUp = state.prayerLog.toMakeUp(state.today, state.prayerTimes, now),
            missedOn = { day -> state.prayerLog.missed(day, state.today, state.prayerTimes, now) },
            onMadeUp = onMadeUp,
            onPrayed = onPrayed,
            timesOn = timesOn,
        )
    }
}

/**
 * The calendar's state: the month its pager is on and the day picked (today at first), over the Hijri
 * months ([hijriMonth]).
 */
@Stable
internal class CalendarState(
    val pager: PagerState,
    private val zone: TimeZone,
    private val offsetDays: Int,
    private val showOptional: Boolean,
    selectedDay: MutableState<Pair<Int, Int>?>,
) {
    /** The day selected: its page and Hijri day (null: today). */
    private var selectedDay by selectedDay

    internal val todayMonth by lazy { month(TODAY_PAGE) }
    private val todayHijri by lazy { todayMonth.days.firstOrNull { it?.today == true }?.hijri }

    internal fun month(page: Int): HijriMonth = hijriMonth(page - TODAY_PAGE, zone, offsetDays, showOptional)

    /** The day selected on [page], if it is there. */
    internal fun selectedDayOn(page: Int): CalendarDay? =
        selectedOn(page)?.let { hijri -> (if (page == TODAY_PAGE) todayMonth else month(page)).days.firstOrNull { it?.hijri == hijri } }

    /** Whether a day was tapped, rather than today selected by itself. */
    val picked: Boolean get() = selectedDay != null

    /** The Hijri day selected on [page], if it is there. */
    internal fun selectedOn(page: Int): Int? = selectedDay.let { if (it == null) todayHijri.takeIf { page == TODAY_PAGE } else it.second.takeIf { _ -> it.first == page } }

    internal fun select(page: Int, hijri: Int) {
        selectedDay = page to hijri
    }

    internal suspend fun step(by: Int) = pager.animateScrollToPage((pager.currentPage + by).coerceIn(0, PAGES - 1))

    /** Back to today and its month. */
    internal suspend fun today() {
        selectedDay = null
        pager.animateScrollToPage(TODAY_PAGE)
    }

    @Composable
    internal fun PickerDialog(picking: Int?, onDone: () -> Unit) {
        val scope = rememberCoroutineScope()
        if (picking == null) return
        MonthPickerDialog(
            offset = picking - TODAY_PAGE,
            zone = zone,
            offsetDays = offsetDays,
            onPick = { offset ->
                onDone()
                scope.launch { pager.scrollToPage((TODAY_PAGE + offset).coerceIn(0, PAGES - 1)) }
            },
            onDismiss = onDone,
        )
    }
}

@Composable
internal fun rememberCalendarState(timeZone: String?, offsetDays: Int, showOptional: Boolean): CalendarState {
    val pager = rememberPagerState(initialPage = TODAY_PAGE) { PAGES }
    val selected = rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    val zone = remember(timeZone) { TimeZone.getTimeZone(timeZone ?: TimeZone.getDefault().id) }
    // Another day since: today is elsewhere on it.
    val now = System.currentTimeMillis()
    val today = Math.floorDiv(now + zone.getOffset(now), HijriDate.DAY_MS)
    return remember(pager, zone, offsetDays, showOptional, today) {
        CalendarState(pager, zone, offsetDays, showOptional, selected)
    }
}

/**
 * The month in one card: its name between the steps to the ones before and after, its days under
 * their weekdays (swiped to another month's; as tall as its weeks), and what the dots mean.
 */
@Composable
internal fun MonthCard(calendar: CalendarState, prayers: CalendarPrayers, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val pager = calendar.pager
    val shown = pager.currentPage
    val month = remember(calendar, shown) { calendar.month(shown) }
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }
    calendar.PickerDialog(picking, onDone = { picking = null })
    PlainCard(modifier) {
        Column {
            Row(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { scope.launch { calendar.step(-1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous), tint = scheme.primary)
                }
                MonthTitle(month, shown, onPickMonth = { picking = shown }, Modifier.weight(1f))
                IconButton(onClick = { scope.launch { calendar.step(1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next), tint = scheme.primary)
                }
            }
            WeekdayRow(month)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cell = (maxWidth - 16.dp) / 7
                val height by animateDpAsState(cell / CELL_ASPECT * (month.days.size / 7) + 8.dp, label = "weeks")
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(height).clipToBounds(), beyondViewportPageCount = 1) { page ->
                    val pageMonth = remember(calendar, page) { calendar.month(page) }
                    MonthGrid(pageMonth, prayers, onDay = { day -> calendar.select(page, day.hijri) }, selected = calendar.selectedOn(page))
                }
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
            DotsKey(missed = prayers.toMakeUp.isNotEmpty(), Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        }
    }
}

/** A card of the calendar and the prayer tab: the page's white, faintly outlined in green. */
@Composable
internal fun PlainCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)),
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

/**
 * The prayers missed on a day, to make up (قضاء): each tapped once prayed (or again, if it was not).
 * One that was prayed in its time and only not checked off is said so with [onForgot], if given.
 */
@Composable
internal fun MissedPrayers(missed: List<MissedPrayer>, onMadeUp: (Prayer, Boolean) -> Unit, modifier: Modifier = Modifier, onForgot: ((Prayer) -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val left = missed.count { !it.madeUp }
    val ink = if (left > 0) scheme.error else scheme.primary
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, ink.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.background(ink.copy(alpha = 0.06f)).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp)) {
            Text(
                if (left > 0) pluralStringResource(R.plurals.missed_prayers, left, uiDigits(left)) else stringResource(R.string.missed_all_made_up),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = ink,
            )
            Text(stringResource(R.string.missed_hint), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                missed.forEach { (prayer, made) ->
                    FilterChip(
                        selected = made,
                        onClick = { onMadeUp(prayer, !made) },
                        label = { Text(stringResource(prayer.label)) },
                        leadingIcon = if (made) ({ Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                    )
                }
            }
            if (onForgot != null) {
                var choosing by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { missed.singleOrNull()?.let { onForgot(it.prayer) } ?: run { choosing = true } }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.prayed_forgot))
                    }
                    DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                        missed.forEach { (prayer, _) ->
                            DropdownMenuItem(text = { Text(stringResource(prayer.label)) }, onClick = { choosing = false; onForgot(prayer) })
                        }
                    }
                }
            }
        }
    }
}
