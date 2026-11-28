package io.github.arcm111.dhikra.ui.calendar

import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.components.starLattice
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.components.DhikraHeader
import io.github.arcm111.dhikra.ui.components.GoldInk
import io.github.arcm111.dhikra.ui.components.headerAppBarColors
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * The calendar: a Hijri month (Umm al-Qura) at a time, each day with its Gregorian date under it,
 * today in gold. Swiped or stepped from month to month, and back to today's in one tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(onBack: () -> Unit, timeZone: String?) {
    val zone = remember(timeZone) { TimeZone.getTimeZone(timeZone ?: TimeZone.getDefault().id) }
    val pager = rememberPagerState(initialPage = TODAY_PAGE) { PAGES }
    val scope = rememberCoroutineScope()
    // The month picker, from the month's title: the page of the month shown when it opened.
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }
    picking?.let { page ->
        MonthPickerDialog(
            offset = page - TODAY_PAGE,
            zone = zone,
            onPick = { offset ->
                picking = null
                scope.launch { pager.scrollToPage((TODAY_PAGE + offset).coerceIn(0, PAGES - 1)) }
            },
            onDismiss = { picking = null },
        )
    }
    Scaffold(
        topBar = {
            PageHeader(
                title = stringResource(R.string.calendar_title),
                onBack = onBack,
                actions = {
                    if (pager.currentPage != TODAY_PAGE) {
                        TextButton(onClick = { scope.launch { pager.animateScrollToPage(TODAY_PAGE) } }) {
                            Text(stringResource(R.string.calendar_today))
                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().padding(padding), beyondViewportPageCount = 1) { page ->
            val month = remember(page, zone) { hijriMonth(page - TODAY_PAGE, zone) }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MonthCard(
                    month = month,
                    onPickMonth = { picking = page },
                    onPrevious = { scope.launch { pager.animateScrollToPage((page - 1).coerceAtLeast(0)) } },
                    onNext = { scope.launch { pager.animateScrollToPage((page + 1).coerceAtMost(PAGES - 1)) } },
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            }
        }
    }
}

/**
 * A month of the calendar, as the app's cards: its name and Gregorian span on the header's dark
 * green with the lattice of stars (the name in gold, tapped to pick another month) between the
 * steps to the month before and after; then on white the weekdays (Friday in gold) and its days.
 */
@Composable
private fun MonthCard(month: HijriMonth, onPickMonth: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    .starLattice(Color.White.copy(alpha = 0.05f), spacing = 46.dp, starRadius = 12.dp)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous), tint = Color.White)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClickLabel = stringResource(R.string.widget_pick_month), onClick = onPickMonth)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(month.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MustardLight)
                        Icon(Icons.Filled.ArrowDropDown, null, tint = MustardLight)
                    }
                    Text(month.span, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next), tint = Color.White)
                }
            }
            Row(Modifier.fillMaxWidth().background(scheme.primary.copy(alpha = 0.07f)).padding(horizontal = 8.dp, vertical = 8.dp)) {
                month.weekdays.forEachIndexed { column, name ->
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (month.fridayColumn == column) palette.doneText else scheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(Modifier.padding(8.dp)) {
                month.days.chunked(7).forEach { week ->
                    Row {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).aspectRatio(0.9f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (day != null) DayCell(day)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The months to go to: a Hijri year's twelve (stepped from year to year), the one shown and
 * today's marked. Picks the chosen month's [offset] from today's.
 */
@Composable
private fun MonthPickerDialog(offset: Int, zone: TimeZone, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val today = remember(zone) { hijriYearMonth(0, zone) }
    val shown = remember(offset, zone) { hijriYearMonth(offset, zone) }
    var year by rememberSaveable { mutableIntStateOf(shown.first) }
    val names = remember(year, zone) { hijriMonthNames(year, zone) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { year-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_year), tint = scheme.primary) }
                Text(
                    stringResource(R.string.calendar_year, uiDigits(year)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { year++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_year), tint = scheme.primary) }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                names.chunked(3).forEachIndexed { row, monthNames ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthNames.forEachIndexed { column, name ->
                            val month = row * 3 + column
                            val isShown = year == shown.first && month == shown.second
                            val isToday = year == today.first && month == today.second
                            Surface(
                                onClick = { onPick((year * 12 + month) - (today.first * 12 + today.second)) },
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    isShown -> scheme.primary
                                    isToday -> scheme.primary.copy(alpha = 0.14f)
                                    else -> scheme.surfaceContainerLowest
                                },
                                border = androidx.compose.foundation.BorderStroke(if (isToday) 1.5.dp else 1.dp, if (isToday) scheme.primary else scheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isShown) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isShown) scheme.onPrimary else scheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** A day: its Hijri date large, its Gregorian date small under it (a Gregorian month's first in gold); today on gold. */
@Composable
private fun DayCell(day: CalendarDay) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val spoken = day.description
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (day.today) scheme.primary else Color.Transparent)
            .semantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            uiDigits(day.hijri),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (day.today) FontWeight.Bold else FontWeight.Medium,
            color = if (day.today) scheme.onPrimary else scheme.onSurface,
        )
        Text(
            uiDigits(day.gregorian),
            style = MaterialTheme.typography.labelSmall,
            color = when {
                day.today -> scheme.onPrimary.copy(alpha = 0.85f)
                day.gregorian == 1 -> palette.doneText
                else -> scheme.onSurfaceVariant
            },
        )
    }
}

private data class CalendarDay(val hijri: Int, val gregorian: Int, val today: Boolean, val description: String)

/** A Hijri month laid out by weeks: [days] has a null for each empty cell before its first day. */
private data class HijriMonth(
    val title: String,
    val span: String,
    val weekdays: List<String>,
    val fridayColumn: Int,
    val days: List<CalendarDay?>,
)

private fun islamicCalendar(zone: TimeZone) =
    android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone(zone.id), android.icu.util.ULocale("ar")).apply {
        calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    }

/** The Hijri year and month (0 to 11) [offset] months from today's, in [zone]. */
private fun hijriYearMonth(offset: Int, zone: TimeZone): Pair<Int, Int> {
    val calendar = islamicCalendar(zone).apply {
        timeInMillis = System.currentTimeMillis()
        set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        add(android.icu.util.Calendar.MONTH, offset)
    }
    return calendar.get(android.icu.util.Calendar.EXTENDED_YEAR) to calendar.get(android.icu.util.Calendar.MONTH)
}

/** The names of the twelve Hijri months (of [year], as the language writes them). */
private fun hijriMonthNames(year: Int, zone: TimeZone): List<String> {
    val arabic = AppLanguage.current == AppLanguage.AR
    val locale = android.icu.util.ULocale(if (arabic) "ar@calendar=islamic-umalqura" else "en@calendar=islamic-umalqura")
    val format = android.icu.text.DateFormat.getInstanceForSkeleton("MMMM", locale).apply { timeZone = android.icu.util.TimeZone.getTimeZone(zone.id) }
    val calendar = islamicCalendar(zone).apply {
        set(android.icu.util.Calendar.EXTENDED_YEAR, year)
        set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
    }
    return (0 until 12).map { month ->
        calendar.set(android.icu.util.Calendar.MONTH, month)
        format.format(calendar.time)
    }
}

/** The pages of the months, and today's month among them (half way: years either side). */
private const val PAGES = 2401
private const val TODAY_PAGE = 1200

/** The Hijri month [offset] months from today's (Umm al-Qura), in [zone]. */
private fun hijriMonth(offset: Int, zone: TimeZone): HijriMonth {
    val arabic = AppLanguage.current == AppLanguage.AR
    val icuZone = android.icu.util.TimeZone.getTimeZone(zone.id)
    fun islamic() = android.icu.util.IslamicCalendar(icuZone, android.icu.util.ULocale("ar")).apply {
        calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    }
    val now = islamic().apply { timeInMillis = System.currentTimeMillis() }
    val todayKey = now.get(android.icu.util.Calendar.EXTENDED_YEAR) * 100 + now.get(android.icu.util.Calendar.MONTH)
    val todayDay = now.get(android.icu.util.Calendar.DAY_OF_MONTH)
    val calendar = islamic().apply {
        timeInMillis = System.currentTimeMillis()
        set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
        add(android.icu.util.Calendar.MONTH, offset)
    }
    val isTodayMonth = calendar.get(android.icu.util.Calendar.EXTENDED_YEAR) * 100 + calendar.get(android.icu.util.Calendar.MONTH) == todayKey
    val count = calendar.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH)
    val firstWeekday = calendar.get(android.icu.util.Calendar.DAY_OF_WEEK)
    val dates = (1..count).map { day ->
        calendar.set(android.icu.util.Calendar.DAY_OF_MONTH, day)
        calendar.timeInMillis
    }
    val locale = if (arabic) "ar@numbers=arab" else "en"
    val islamicLocale = if (arabic) "ar@calendar=islamic-umalqura;numbers=arab" else "en@calendar=islamic-umalqura"
    fun format(skeleton: String, loc: String, millis: Long) =
        android.icu.text.DateFormat.getInstanceForSkeleton(skeleton, android.icu.util.ULocale(loc)).apply { timeZone = icuZone }.format(Date(millis))
    val first = dates.first()
    val last = dates.last()
    val span = when {
        format("yM", "en", first) == format("yM", "en", last) -> format("yMMMM", locale, first)
        format("y", "en", first) == format("y", "en", last) -> format("MMMM", locale, first) + " – " + format("yMMMM", locale, last)
        else -> format("yMMMM", locale, first) + " – " + format("yMMMM", locale, last)
    }
    // The week from Saturday in Arabic, as the phone has it otherwise; the days by their names.
    val weekStart = if (arabic) Calendar.SATURDAY else Calendar.getInstance().firstDayOfWeek
    val names = if (arabic) arrayOf("", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    else android.icu.text.DateFormatSymbols(android.icu.util.ULocale("en"))
        .getWeekdays(android.icu.text.DateFormatSymbols.STANDALONE, android.icu.text.DateFormatSymbols.ABBREVIATED)
    val weekdays = (0 until 7).map { names[(weekStart - 1 + it) % 7 + 1] }
    val fridayColumn = Math.floorMod(Calendar.FRIDAY - weekStart, 7)
    val gregorian = Calendar.getInstance(zone)
    val days = dates.mapIndexed { index, millis ->
        val day = index + 1
        CalendarDay(
            hijri = day,
            gregorian = gregorian.apply { timeInMillis = millis }.get(Calendar.DAY_OF_MONTH),
            today = isTodayMonth && day == todayDay,
            description = format("yMMMMd", islamicLocale, millis) + " · " + format("yMMMMd", locale, millis),
        )
    }
    val blanks = Math.floorMod(firstWeekday - weekStart, 7)
    val cells: List<CalendarDay?> = List(blanks) { null } + days
    return HijriMonth(
        title = format("yMMMM", islamicLocale, first),
        span = span,
        weekdays = weekdays,
        fridayColumn = fridayColumn,
        days = cells + List((7 - cells.size % 7) % 7) { null },
    )
}
