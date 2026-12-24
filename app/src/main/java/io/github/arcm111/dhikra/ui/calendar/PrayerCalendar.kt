package io.github.arcm111.dhikra.ui.calendar

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocationOn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.HijriDate
import io.github.arcm111.dhikra.data.MissedPrayer
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.CompassIcon
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.prayer.rememberMinuteOfDay
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.launch
import java.util.TimeZone

/** What the calendars know of the prayers missed: how many are left to make up by day (`yyyy-MM-dd`), and a day's. */
internal class CalendarPrayers(
    val toMakeUp: Map<String, Int> = emptyMap(),
    val missedOn: (String) -> List<MissedPrayer> = { emptyList() },
    val onMadeUp: (String, Prayer, Boolean) -> Unit = { _, _, _ -> },
)

/** The prayers missed, as of now: a prayer of today is one once its time has ended. */
@Composable
internal fun rememberCalendarPrayers(state: UiState, onMadeUp: (String, Prayer, Boolean) -> Unit): CalendarPrayers {
    val now = rememberMinuteOfDay(state.prayerTimes?.city?.timeZone)
    return remember(state.prayerLog, state.today, state.prayerTimes, now) {
        CalendarPrayers(
            toMakeUp = state.prayerLog.toMakeUp(state.today, state.prayerTimes, now),
            missedOn = { day -> state.prayerLog.missed(day, state.today, state.prayerTimes, now) },
            onMadeUp = onMadeUp,
        )
    }
}

/**
 * The prayer tab's calendar, shared by its two halves: the month's card in the header
 * ([MonthHeaderCard]) and the days on the page ([CalendarDays]). Swiping either turns the month.
 */
@Stable
internal class PrayerCalendarState(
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

    /** The day selected, today at first. */
    val selected: CalendarDay?
        get() {
            val (page, hijri) = selectedDay ?: (TODAY_PAGE to (todayHijri ?: return null))
            return (if (page == TODAY_PAGE) todayMonth else month(page)).days.firstOrNull { it?.hijri == hijri }
        }

    /** Whether a day was tapped, rather than today selected by itself. */
    val picked: Boolean get() = selectedDay != null

    /** The Hijri day selected on [page], if it is there. */
    internal fun selectedOn(page: Int): Int? = selectedDay.let { if (it == null) todayHijri.takeIf { page == TODAY_PAGE } else it.second.takeIf { _ -> it.first == page } }

    internal fun select(page: Int, hijri: Int) {
        selectedDay = page to hijri
    }

    internal suspend fun step(by: Int) = pager.animateScrollToPage((pager.currentPage + by).coerceIn(0, PAGES - 1))

    /** Back to today, for the next time the tab is opened. */
    fun reset() {
        if (selectedDay == null && pager.currentPage == TODAY_PAGE) return
        selectedDay = null
        pager.requestScrollToPage(TODAY_PAGE)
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
internal fun rememberPrayerCalendar(timeZone: String?): PrayerCalendarState {
    val context = LocalContext.current
    val pager = rememberPagerState(initialPage = TODAY_PAGE) { PAGES }
    val selected = rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    val offsetDays = HijriDate.offsetDays(context)
    val showOptional = HijriDate.showOptional(context)
    val zone = remember(timeZone) { TimeZone.getTimeZone(timeZone ?: TimeZone.getDefault().id) }
    // Another day since: today is elsewhere on it.
    val now = System.currentTimeMillis()
    val today = Math.floorDiv(now + zone.getOffset(now), HijriDate.DAY_MS)
    return remember(pager, zone, offsetDays, showOptional, today) {
        PrayerCalendarState(pager, zone, offsetDays, showOptional, selected)
    }
}

/**
 * The calendar's month on the header's glass: its name (tapped to pick another), between the steps
 * to the month before and after, and the year's months; under them the city the times are for (tapped to
 * change it) and the compass, to the qibla. Swiped sideways, it turns the month with the days.
 */
@Composable
internal fun MonthHeaderCard(
    calendar: PrayerCalendarState,
    color: Color,
    /** The prayer times' city; null until one is chosen. */
    city: String?,
    onCity: () -> Unit,
    onQibla: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val page = calendar.pager.currentPage
    val month = remember(calendar, page) { calendar.month(page) }
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }
    calendar.PickerDialog(picking, onDone = { picking = null })
    val step: (Int) -> Unit = { by -> scope.launch { calendar.step(by) } }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = color,
        contentColor = Color.White,
        modifier = modifier
            .fillMaxWidth()
            // The pager's own swipe, from here too.
            .scrollable(
                state = calendar.pager,
                orientation = Orientation.Horizontal,
                reverseDirection = ScrollableDefaults.reverseDirection(LocalLayoutDirection.current, Orientation.Horizontal, reverseScrolling = false),
                flingBehavior = PagerDefaults.flingBehavior(calendar.pager),
            ),
    ) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { step(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous), tint = Color.White)
                }
                MonthTitle(month, page, onPickMonth = { picking = page }, Modifier.weight(1f), compact = true)
                IconButton(onClick = { step(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next), tint = Color.White)
                }
            }
            YearStrip(month, step, Modifier.padding(horizontal = 12.dp).padding(top = 2.dp))
            if (city != null) {
                Row(Modifier.padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Row(
                            Modifier.clip(CircleShape).clickable(onClickLabel = stringResource(R.string.prayer_change_city), onClick = onCity).heightIn(min = 44.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.LocationOn, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(city, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onQibla, modifier = Modifier.size(44.dp)) {
                        Surface(shape = CircleShape, color = MustardLight, contentColor = HeaderInk, shadowElevation = 2.dp) {
                            Icon(CompassIcon, stringResource(R.string.qibla_title), modifier = Modifier.padding(7.dp).size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

/** The dark green on the header's gold. */
private val HeaderInk = Color(0xFF14382A)

/** The month's days under their weekdays, swiped to another month's; as tall as its weeks. */
@Composable
internal fun CalendarDays(calendar: PrayerCalendarState, prayers: CalendarPrayers, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val pager = calendar.pager
    val month = remember(calendar, pager.currentPage) { calendar.month(pager.currentPage) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.18f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            WeekdayRow(month)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cell = (maxWidth - 16.dp) / 7
                val height by animateDpAsState(cell / CELL_ASPECT * (month.days.size / 7) + 8.dp, label = "weeks")
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(height).clipToBounds(), beyondViewportPageCount = 1) { page ->
                    val pageMonth = remember(calendar, page) { calendar.month(page) }
                    MonthGrid(pageMonth, prayers, onDay = { day -> calendar.select(page, day.hijri) }, selected = calendar.selectedOn(page))
                }
            }
        }
    }
}

/** A day's prayer times as one row of a table, each under its name: the next one ([nextOf], today) lit in gold, those [missed] red. */
@Composable
internal fun DayTimesRow(timetable: PrayerTimetable, nextOf: Prayer?, missed: List<MissedPrayer>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    Surface(shape = MaterialTheme.shapes.large, color = scheme.surfaceContainerLowest, border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.18f)), modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            Prayer.entries.forEach { prayer ->
                val next = prayer == nextOf
                val isMissed = missed.any { it.prayer == prayer && !it.madeUp }
                val name = stringResource(prayer.label)
                val time = formatClock(timetable.at(prayer))
                val spoken = listOfNotNull(name, time, if (isMissed) stringResource(R.string.prayer_missed) else null).joinToString(" · ")
                Column(
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (next) palette.done.copy(alpha = 0.18f) else Color.Transparent)
                        .padding(vertical = 6.dp)
                        .semantics(mergeDescendants = true) { contentDescription = spoken },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val ink = if (isMissed) scheme.error else if (next) palette.doneText else null
                    // Large text shrinks to its column, rather than being cut.
                    Text(name, style = MaterialTheme.typography.labelMedium, color = ink ?: scheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelMedium.fontSize, 0.5.sp))
                    Spacer(Modifier.height(2.dp))
                    Text(time, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, color = ink ?: scheme.onSurface, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.titleSmall.fontSize, 0.5.sp))
                }
            }
        }
    }
}

/** The prayers missed on a day, to make up (قضاء): each tapped once prayed (or again, if it was not). [date]: the day, told where it is not shown above. */
@Composable
internal fun MissedPrayers(missed: List<MissedPrayer>, onMadeUp: (Prayer, Boolean) -> Unit, modifier: Modifier = Modifier, date: String? = null) {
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
            Text(listOfNotNull(date, stringResource(R.string.missed_hint)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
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
        }
    }
}
