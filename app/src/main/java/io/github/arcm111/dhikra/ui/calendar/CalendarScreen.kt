package io.github.arcm111.dhikra.ui.calendar

import androidx.compose.foundation.border
import androidx.compose.animation.togetherWith
import io.github.arcm111.dhikra.data.EventKind
import io.github.arcm111.dhikra.data.HijriDate
import io.github.arcm111.dhikra.data.IslamicEvent
import io.github.arcm111.dhikra.data.IslamicEvents
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.layout.offset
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
 * The calendar: a Hijri month (Umm al-Qura, moved by the user's adjustment) at a time in one fixed
 * card — its name, the year's twelve months as a strip (where the month shown is; the sacred four in
 * gold), the weekdays — whose days alone slide from month to month. The occasions are marked (major
 * ones filled gold, those not all observe dashed, a month not begun yet's with a crescent: expected,
 * by the moon's sighting), recommended fasts as a green dot; under the card, what each mark means
 * and the month's own occasions. The days gone by are faded, and those with prayers missed red
 * ([prayers]). A day tapped says what it holds. The adjustment and the optional occasions from the
 * ⋮ menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarScreen(onBack: () -> Unit, timeZone: String?, prayers: CalendarPrayers = CalendarPrayers()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val zone = remember(timeZone) { TimeZone.getTimeZone(timeZone ?: TimeZone.getDefault().id) }
    val pager = rememberPagerState(initialPage = TODAY_PAGE) { PAGES }
    val scope = rememberCoroutineScope()
    var offsetDays by remember { mutableIntStateOf(HijriDate.offsetDays(context)) }
    var showOptional by remember { mutableStateOf(HijriDate.showOptional(context)) }
    var menu by remember { mutableStateOf(false) }
    var adjusting by remember { mutableStateOf(false) }
    // The day whose occasions are shown: its page and Hijri day.
    var opened by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // The month picker, from the month's title: the page of the month shown when it opened.
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }
    picking?.let { page ->
        MonthPickerDialog(
            offset = page - TODAY_PAGE,
            zone = zone,
            offsetDays = offsetDays,
            onPick = { offset ->
                picking = null
                scope.launch { pager.scrollToPage((TODAY_PAGE + offset).coerceIn(0, PAGES - 1)) }
            },
            onDismiss = { picking = null },
        )
    }
    if (adjusting) {
        HijriAdjustDialog(
            days = offsetDays,
            onChange = { days ->
                offsetDays = days
                HijriDate.setOffsetDays(context, days)
                // The widgets and the reminders follow the new dates.
                runCatching { io.github.arcm111.dhikra.widget.Widgets.updateAll(context) }
                io.github.arcm111.dhikra.reminder.EventReminders.schedule(context)
            },
            onDismiss = { adjusting = false },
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
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more)) }
                        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.hijri_adjust)) },
                                onClick = { menu = false; adjusting = true },
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.events_show_optional)) },
                                trailingIcon = { androidx.compose.material3.Checkbox(checked = showOptional, onCheckedChange = null) },
                                onClick = {
                                    showOptional = !showOptional
                                    HijriDate.setShowOptional(context, showOptional)
                                    io.github.arcm111.dhikra.reminder.EventReminders.schedule(context)
                                },
                            )
                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        // The month shown: the page the pager is on (it turns half way through a swipe).
        val shown = pager.currentPage
        val month = remember(shown, zone, offsetDays, showOptional) { hijriMonth(shown - TODAY_PAGE, zone, offsetDays, showOptional) }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MonthFrame(
                month = month,
                page = shown,
                onPickMonth = { picking = shown },
                onStep = { by -> scope.launch { pager.animateScrollToPage((shown + by).coerceIn(0, PAGES - 1)) } },
                modifier = Modifier.widthIn(max = 560.dp),
            ) { gridHeight ->
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxWidth().height(gridHeight),
                    beyondViewportPageCount = 1,
                ) { page ->
                    val pageMonth = remember(page, zone, offsetDays, showOptional) { hijriMonth(page - TODAY_PAGE, zone, offsetDays, showOptional) }
                    MonthGrid(pageMonth, prayers, onDay = { day -> opened = page to day.hijri })
                }
            }
            Spacer(Modifier.height(12.dp))
            Legend(Modifier.widthIn(max = 560.dp), missed = prayers.toMakeUp.isNotEmpty())
            Spacer(Modifier.height(12.dp))
            MonthOccasions(month, onOpen = { day -> opened = shown to day }, modifier = Modifier.widthIn(max = 560.dp))
        }
    }
    opened?.let { (page, hijriDay) ->
        val month = remember(page, zone, offsetDays, showOptional) { hijriMonth(page - TODAY_PAGE, zone, offsetDays, showOptional) }
        month.days.firstOrNull { it?.hijri == hijriDay }?.let { day -> DaySheet(day, prayers, onDismiss = { opened = null }) }
    }
}

/** The sacred months (الأشهر الحرم): Muharram, Rajab, Dhu al-Qa'dah and Dhu al-Hijjah. */
private val SACRED_MONTHS = setOf(1, 7, 11, 12)

/**
 * The month's card, fixed while its days slide: on the header's dark green its name (sliding in the
 * way the month changed, a badge when sacred, tapped to pick another), its Gregorian span and the
 * year's twelve months as a strip (the one shown white, the sacred ones gold; tapped to go to one),
 * between the steps to the month before and after; the weekdays; then the days ([days], given the
 * height they take). A sacred month's card has a gold edge.
 */
@Composable
private fun MonthFrame(
    month: HijriMonth,
    page: Int,
    onPickMonth: () -> Unit,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    days: @Composable (androidx.compose.ui.unit.Dp) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(if (month.sacred) 2.dp else 1.5.dp, if (month.sacred) palette.done else scheme.primary.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    .starLattice(Color.White.copy(alpha = 0.05f), spacing = 46.dp, starRadius = 12.dp)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onStep(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous), tint = Color.White)
                    }
                    MonthTitle(month, page, onPickMonth, Modifier.weight(1f))
                    IconButton(onClick = { onStep(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next), tint = Color.White)
                    }
                }
                YearStrip(month, onStep, Modifier.padding(horizontal = 16.dp).padding(top = 8.dp))
            }
            WeekdayRow(month)
            // The days: six weeks' room, whatever the month (so nothing moves as they slide).
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cell = (maxWidth - 16.dp) / 7
                days(cell / CELL_ASPECT * 6 + 8.dp)
            }
        }
    }
}

/** The month's name (tapped to pick another) over its Gregorian span, sliding in the way the month changed; a sacred month's badge ([compact]: smaller, the badge's star beside the span, so every month takes the same room). */
@Composable
internal fun MonthTitle(month: HijriMonth, page: Int, onPickMonth: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    androidx.compose.animation.AnimatedContent(
        targetState = page to month,
        transitionSpec = {
            val forward = targetState.first > initialState.first
            val rtl = AppLanguage.current.isRtl
            val sign = if (forward != rtl) 1 else -1
            (androidx.compose.animation.slideInHorizontally { it / 3 * sign } + androidx.compose.animation.fadeIn()) togetherWith
                (androidx.compose.animation.slideOutHorizontally { -it / 3 * sign } + androidx.compose.animation.fadeOut())
        },
        contentKey = { it.first },
        label = "monthTitle",
        modifier = modifier,
    ) { (_, shownMonth) ->
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = stringResource(R.string.widget_pick_month), onClick = onPickMonth)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shownMonth.title, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, maxLines = 1, fontWeight = FontWeight.SemiBold, color = MustardLight)
                Icon(Icons.Filled.ArrowDropDown, null, tint = MustardLight)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (compact && shownMonth.sacred) {
                    Icon(io.github.arcm111.dhikra.ui.components.StarOrnamentIcon, stringResource(R.string.sacred_month), tint = MustardLight, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(shownMonth.span, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!compact && shownMonth.sacred) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(MustardLight.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(io.github.arcm111.dhikra.ui.components.StarOrnamentIcon, null, tint = MustardLight, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sacred_month), style = MaterialTheme.typography.labelSmall, color = MustardLight)
                }
            }
        }
    }
}

/** The year's months: where [month] is among them (white), the sacred four gold; tapped to go to one. */
@Composable
internal fun YearStrip(month: HijriMonth, onStep: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..12).forEach { m ->
            val current = m == month.monthNumber
            val sacred = m in SACRED_MONTHS
            Box(
                Modifier
                    .weight(1f)
                    .height(if (current) 6.dp else 4.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(
                        when {
                            current -> Color.White
                            sacred -> MustardLight.copy(alpha = 0.75f)
                            else -> Color.White.copy(alpha = 0.22f)
                        },
                    )
                    .clickable { onStep(m - month.monthNumber) },
            )
        }
    }
}

/** The weekdays over a month's days (Friday in gold). */
@Composable
internal fun WeekdayRow(month: HijriMonth) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    Row(Modifier.fillMaxWidth().background(scheme.primary.copy(alpha = 0.07f)).padding(horizontal = 8.dp, vertical = 5.dp)) {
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
}

/** A day cell's width to its height. */
internal const val CELL_ASPECT = 0.9f

/** A month's days, week by week (six weeks' room). */
@Composable
internal fun MonthGrid(month: HijriMonth, prayers: CalendarPrayers, onDay: (CalendarDay) -> Unit, selected: Int? = null) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        val weeks = month.days.chunked(7)
        (0 until 6).forEach { w ->
            val week = weeks.getOrNull(w)
            Row {
                (0 until 7).forEach { d ->
                    val day = week?.getOrNull(d)
                    Box(Modifier.weight(1f).aspectRatio(CELL_ASPECT).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (day != null) DayCell(day, onClick = { onDay(day) }, selected = day.hijri == selected, missed = prayers.toMakeUp[day.date] ?: 0)
                    }
                }
            }
        }
    }
}

/** What the marks mean: an occasion, one not all observe, an expected date, a recommended fast. */
@Composable
private fun Legend(modifier: Modifier = Modifier, missed: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    @Composable
    fun item(label: String, mark: @Composable () -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { mark() }
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
    }
    androidx.compose.foundation.layout.FlowRow(
        modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(stringResource(R.string.legend_occasion)) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(palette.done.copy(alpha = MAJOR_FILL)).drawBehind {
                drawRoundRect(palette.done, cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            })
        }
        if (missed) item(stringResource(R.string.legend_missed)) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(scheme.error.copy(alpha = MISSED_FILL)).border(1.5.dp, scheme.error, RoundedCornerShape(4.dp)))
        }
        item(stringResource(R.string.legend_optional)) {
            Box(Modifier.fillMaxSize().drawBehind {
                drawRoundRect(
                    palette.done,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
                )
            })
        }
        item(stringResource(R.string.legend_expected)) {
            Icon(io.github.arcm111.dhikra.ui.components.CrescentIcon, null, tint = palette.doneText, modifier = Modifier.size(14.dp))
        }
        item(stringResource(R.string.events_fasting)) {
            Box(Modifier.size(7.dp).clip(androidx.compose.foundation.shape.CircleShape).background(FastGreen))
        }
    }
}

/** An occasion of a month: [event] from Hijri day [from] to [to] (one or several days running). */
private data class MonthOccasion(val event: IslamicEvent, val from: CalendarDay, val to: CalendarDay)

/**
 * The month's own occasions, in order: each with its day (or days), how far away (or past), and —
 * in a month not begun yet — marked expected, with what that means under them.
 */
@Composable
private fun MonthOccasions(month: HijriMonth, onOpen: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val occasions = remember(month) {
        val out = mutableListOf<MonthOccasion>()
        month.days.filterNotNull().forEach { day ->
            IslamicEvents.occasions(day.events).forEach { event ->
                val last = out.lastOrNull { it.event == event }
                if (last != null && last.to.hijri == day.hijri - 1) out[out.indexOf(last)] = last.copy(to = day) else out += MonthOccasion(event, day, day)
            }
        }
        out.sortedBy { it.from.hijri }
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                stringResource(R.string.events_this_month),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            if (occasions.isEmpty()) {
                Text(
                    stringResource(R.string.events_none_month),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            occasions.forEach { o ->
                val past = o.to.daysAway < 0
                val ink = if (past) scheme.onSurfaceVariant.copy(alpha = 0.6f) else scheme.onSurface
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(o.from.hijri) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Its day (or days), as on the calendar.
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (o.event.kind == EventKind.MAJOR) palette.done.copy(alpha = if (past) 0.12f else MAJOR_FILL) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (o.from.hijri == o.to.hijri) uiDigits(o.from.hijri) else uiDigits(o.from.hijri) + "–" + uiDigits(o.to.hijri),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (past) ink else palette.doneText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(o.event.title), style = MaterialTheme.typography.bodyLarge, color = ink)
                        if (o.from.expected && !past) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(io.github.arcm111.dhikra.ui.components.CrescentIcon, null, tint = palette.doneText, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.events_expected), style = MaterialTheme.typography.labelSmall, color = palette.doneText)
                            }
                        }
                    }
                    Text(
                        when {
                            o.from.daysAway <= 0 && o.to.daysAway >= 0 -> stringResource(R.string.events_today)
                            past -> stringResource(R.string.events_past)
                            o.from.daysAway == 1 -> stringResource(R.string.events_tomorrow)
                            else -> stringResource(R.string.events_in_days, uiDigits(o.from.daysAway))
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (o.from.daysAway in 0..1 || (o.from.daysAway <= 0 && o.to.daysAway >= 0)) palette.doneText else scheme.onSurfaceVariant,
                    )
                }
            }
            // Expected dates: what that means.
            if (occasions.any { it.from.expected && it.to.daysAway >= 0 }) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
                    Icon(io.github.arcm111.dhikra.ui.components.CrescentIcon, null, tint = palette.doneText, modifier = Modifier.padding(top = 2.dp).size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.events_expected_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** How strongly a major occasion's day is tinted gold. */
private const val MAJOR_FILL = 0.3f

/** How strongly a day with missed prayers is tinted red. */
private const val MISSED_FILL = 0.14f

/** How faded the days gone by are. */
private const val PAST_ALPHA = 0.45f

/** A day's occasions: its dates, then each occasion and its note; the fasts under their heading; the prayers missed on it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaySheet(day: CalendarDay, prayers: CalendarPrayers, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = scheme.surface) {
        DayDetails(day, Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp))
        val missed = prayers.missedOn(day.date)
        if (missed.isNotEmpty()) {
            MissedPrayers(missed, onMadeUp = { prayer, made -> prayers.onMadeUp(day.date, prayer, made) }, modifier = Modifier.padding(horizontal = 24.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** A day's dates and what it holds: its occasions (an expected date said so) and recommended fasts. */
@Composable
internal fun DayDetails(day: CalendarDay, modifier: Modifier = Modifier, dates: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (dates) {
                Text(day.hijriText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = scheme.primary)
                Text(day.gregorianText, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            val occasions = IslamicEvents.occasions(day.events)
            val fasts = day.events.filter { it.kind == EventKind.FAST }
            if (day.expected && occasions.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(palette.done.copy(alpha = 0.12f)).padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(io.github.arcm111.dhikra.ui.components.CrescentIcon, null, tint = palette.doneText, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.events_expected_note), style = MaterialTheme.typography.bodyMedium, color = palette.doneText)
                }
            }
            if (occasions.isEmpty() && fasts.isEmpty()) {
                Text(stringResource(R.string.events_none), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            occasions.forEach { event ->
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .size(12.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (event.kind == EventKind.MAJOR) palette.done else palette.done.copy(alpha = 0.45f)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(event.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(event.note), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        if (event.kind == EventKind.OBSERVED_BY_SOME) {
                            Text(stringResource(R.string.events_observed_by_some), style = MaterialTheme.typography.bodySmall, color = palette.doneText)
                        }
                    }
                }
            }
            if (fasts.isNotEmpty()) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                Text(stringResource(R.string.events_fasting), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = FastGreen)
                fasts.forEach { event ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 7.dp).size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(FastGreen))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(event.title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(stringResource(event.note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
}

/** The recommended fasts' green, a soft one. */
private val FastGreen = Color(0xFF3C9A6B)

/** The Hijri date moved by up to two days either way (moon sighting where the user lives). */
@Composable
private fun HijriAdjustDialog(days: Int, onChange: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hijri_adjust)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.hijri_adjust_note), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.OutlinedButton(onClick = { onChange(days - 1) }, enabled = days > -HijriDate.MAX_OFFSET) { Text("−") }
                    Text(
                        stringResource(R.string.hijri_adjust_value, (if (days > 0) "+" else if (days < 0) "−" else "") + uiDigits(kotlin.math.abs(days))),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 96.dp),
                    )
                    androidx.compose.material3.OutlinedButton(onClick = { onChange(days + 1) }, enabled = days < HijriDate.MAX_OFFSET) { Text("+") }
                }
                Text(
                    hijriToday(days),
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Today's Hijri date with [offsetDays] applied, in the app's language. */
private fun hijriToday(offsetDays: Int): String = runCatching {
    val arabic = AppLanguage.current == AppLanguage.AR
    android.icu.text.DateFormat.getDateInstance(
        android.icu.text.DateFormat.LONG,
        android.icu.util.ULocale(if (arabic) "ar@calendar=islamic-umalqura;numbers=arab" else "en@calendar=islamic-umalqura"),
    ).format(Date(System.currentTimeMillis() + HijriDate.shift(offsetDays)))
}.getOrDefault("")

/**
 * The months to go to: a Hijri year's twelve (stepped from year to year), the one shown and
 * today's marked. Picks the chosen month's [offset] from today's.
 */
@Composable
internal fun MonthPickerDialog(offset: Int, zone: TimeZone, offsetDays: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val today = remember(zone, offsetDays) { hijriYearMonth(0, zone, offsetDays) }
    val shown = remember(offset, zone, offsetDays) { hijriYearMonth(offset, zone, offsetDays) }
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
                                    isToday -> palette.done.copy(alpha = 0.25f)
                                    else -> scheme.surfaceContainerLowest
                                },
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isToday) palette.done else scheme.primary.copy(alpha = 0.3f)),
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

/**
 * A day: its Hijri date large, its Gregorian date small under it (a Gregorian month's first in
 * gold); today on gold. A major occasion is tinted gold with a gold edge, one not all observe has a
 * dashed gold edge, and a recommended fast a small green dot. A day gone by is faded, and one with
 * [missed] prayers left to make up is red, their number in its corner. Tapped, it says what it holds.
 */
@Composable
private fun DayCell(day: CalendarDay, onClick: () -> Unit, selected: Boolean = false, missed: Int = 0) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val spoken = if (missed == 0) day.description else day.description + " · " + androidx.compose.ui.res.pluralStringResource(R.plurals.missed_prayers, missed, uiDigits(missed))
    // Gone by: what is on it faded, but for the red of the prayers left to make up.
    val fade = if (day.daysAway < 0) PAST_ALPHA else 1f
    val major = day.events.any { it.kind == EventKind.MAJOR }
    val optional = !major && day.events.any { it.kind == EventKind.OBSERVED_BY_SOME }
    val fast = day.events.any { it.kind == EventKind.FAST }
    // An occasion in a month not begun yet: its date expected (the month's moon not sighted yet).
    val expected = day.expected && (major || optional)
    val gold = palette.done
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .then(if (selected) Modifier.border(2.dp, scheme.primary, RoundedCornerShape(10.dp)) else Modifier)
            .background(
                when {
                    day.today -> gold
                    missed > 0 -> scheme.error.copy(alpha = MISSED_FILL)
                    major -> gold.copy(alpha = MAJOR_FILL * fade)
                    optional -> gold.copy(alpha = 0.08f * fade)
                    else -> Color.Transparent
                },
            )
            .drawBehind {
                if (day.today && missed == 0) return@drawBehind
                val radius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                val inset = 0.75.dp.toPx()
                if (missed > 0 || major || optional) {
                    drawRoundRect(
                        color = if (missed > 0) scheme.error else if (major) gold.copy(alpha = fade) else gold.copy(alpha = 0.8f * fade),
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
                        cornerRadius = radius,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = if (optional && missed == 0) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null,
                        ),
                    )
                }
            }
            .clickable(onClick = onClick)
            .semantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            uiDigits(day.hijri),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (day.today || major) FontWeight.Bold else FontWeight.Medium,
            color = when {
                day.today -> GoldInk
                missed > 0 -> scheme.error
                major -> palette.doneText.copy(alpha = fade)
                else -> scheme.onSurface.copy(alpha = fade)
            },
        )
        Text(
            uiDigits(day.gregorian),
            style = MaterialTheme.typography.labelSmall,
            color = when {
                day.today -> GoldInk.copy(alpha = 0.8f)
                missed > 0 -> scheme.error.copy(alpha = 0.8f)
                day.gregorian == 1 -> palette.doneText.copy(alpha = fade)
                else -> scheme.onSurfaceVariant.copy(alpha = fade)
            },
        )
        // A recommended fast: a small green dot (its room kept, so the numbers do not move).
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(5.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (fast) (if (day.today) GoldInk else FastGreen.copy(alpha = fade)) else Color.Transparent),
        )
    }
    // The prayers left to make up: their number, in the other top corner.
    if (missed > 0) {
        Box(
            Modifier.align(Alignment.TopStart).offset((-3).dp, (-3).dp).size(14.dp).clip(androidx.compose.foundation.shape.CircleShape).background(scheme.error),
            contentAlignment = Alignment.Center,
        ) {
            Text(uiDigits(missed), style = MaterialTheme.typography.labelSmall.copy(fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp)), color = scheme.onError)
        }
    }
    // Expected: a small crescent in the top corner.
    if (expected) {
        Icon(
            io.github.arcm111.dhikra.ui.components.CrescentIcon,
            null,
            tint = if (day.today) GoldInk else palette.doneText,
            modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(10.dp),
        )
    }
    }
}

internal data class CalendarDay(
    val hijri: Int,
    val gregorian: Int,
    val today: Boolean,
    val description: String,
    val hijriText: String = "",
    val gregorianText: String = "",
    val events: List<IslamicEvent> = emptyList(),
    /** In a month not begun yet: its date expected, set by that month's moon sighting. */
    val expected: Boolean = false,
    /** Its date (`yyyy-MM-dd`), as the program's days are named. */
    val date: String = "",
    /** Days from today (negative: past). */
    val daysAway: Int = 0,
)

/** A Hijri month laid out by weeks: [days] has a null for each empty cell before its first day. */
internal data class HijriMonth(
    val title: String,
    val span: String,
    val weekdays: List<String>,
    val fridayColumn: Int,
    val days: List<CalendarDay?>,
    /** Its number in the year (1 to 12), and whether it is one of the sacred four. */
    val monthNumber: Int = 1,
    val sacred: Boolean = false,
)

private fun islamicCalendar(zone: TimeZone) =
    android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone(zone.id), android.icu.util.ULocale("ar")).apply {
        calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    }

/** The Hijri year and month (0 to 11) [offset] months from today's, in [zone] (dates moved by [offsetDays]). */
private fun hijriYearMonth(offset: Int, zone: TimeZone, offsetDays: Int): Pair<Int, Int> {
    val calendar = islamicCalendar(zone).apply {
        timeInMillis = System.currentTimeMillis() + HijriDate.shift(offsetDays)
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
internal const val PAGES = 2401
internal const val TODAY_PAGE = 1200

/**
 * The Hijri month [offset] months from today's (Umm al-Qura, moved by [offsetDays]: a Hijri day's
 * own date is its Umm al-Qura moment less the adjustment), in [zone], with each day's occasions.
 */
internal fun hijriMonth(offset: Int, zone: TimeZone, offsetDays: Int, withOptional: Boolean): HijriMonth {
    val shift = HijriDate.shift(offsetDays)
    val arabic = AppLanguage.current == AppLanguage.AR
    val icuZone = android.icu.util.TimeZone.getTimeZone(zone.id)
    fun islamic() = android.icu.util.IslamicCalendar(icuZone, android.icu.util.ULocale("ar")).apply {
        calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    }
    val now = islamic().apply { timeInMillis = System.currentTimeMillis() + shift }
    val todayKey = now.get(android.icu.util.Calendar.EXTENDED_YEAR) * 100 + now.get(android.icu.util.Calendar.MONTH)
    val todayDay = now.get(android.icu.util.Calendar.DAY_OF_MONTH)
    val calendar = islamic().apply {
        timeInMillis = System.currentTimeMillis() + shift
        set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
        add(android.icu.util.Calendar.MONTH, offset)
    }
    val hijriMonthNumber = calendar.get(android.icu.util.Calendar.MONTH) + 1
    val isTodayMonth = calendar.get(android.icu.util.Calendar.EXTENDED_YEAR) * 100 + calendar.get(android.icu.util.Calendar.MONTH) == todayKey
    val count = calendar.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH)
    // Each Hijri day's moment in Umm al-Qura, and its own date (the adjustment taken off).
    val hijriMoments = (1..count).map { day ->
        calendar.set(android.icu.util.Calendar.DAY_OF_MONTH, day)
        calendar.timeInMillis
    }
    val dates = hijriMoments.map { it - shift }
    val firstWeekday = Calendar.getInstance(zone).apply { timeInMillis = dates.first() }.get(Calendar.DAY_OF_WEEK)
    val locale = if (arabic) "ar@numbers=arab" else "en"
    val islamicLocale = if (arabic) "ar@calendar=islamic-umalqura;numbers=arab" else "en@calendar=islamic-umalqura"
    fun format(skeleton: String, loc: String, millis: Long) =
        android.icu.text.DateFormat.getInstanceForSkeleton(skeleton, android.icu.util.ULocale(loc)).apply { timeZone = icuZone }.format(Date(millis))
    val first = dates.first()
    val last = dates.last()
    val hijriFirst = hijriMoments.first()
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
    // Days from today: by the local date (whole days, whatever the hour).
    fun epochDay(millis: Long) = Math.floorDiv(millis + zone.getOffset(millis), HijriDate.DAY_MS)
    val todayEpoch = epochDay(System.currentTimeMillis())
    val days = dates.mapIndexed { index, millis ->
        val day = index + 1
        val hijriText = format("yMMMMd", islamicLocale, hijriMoments[index])
        val gregorianText = format("EEEEyMMMMd", locale, millis)
        gregorian.timeInMillis = millis
        CalendarDay(
            hijri = day,
            gregorian = gregorian.get(Calendar.DAY_OF_MONTH),
            today = isTodayMonth && day == todayDay,
            description = "$hijriText · $gregorianText",
            hijriText = hijriText,
            gregorianText = gregorianText,
            date = "%04d-%02d-%02d".format(java.util.Locale.US, gregorian.get(Calendar.YEAR), gregorian.get(Calendar.MONTH) + 1, gregorian.get(Calendar.DAY_OF_MONTH)),
            events = IslamicEvents.on(hijriMonthNumber, day, gregorian.get(Calendar.DAY_OF_WEEK), withOptional),
            // A month after today's has not begun: its dates wait on its moon.
            expected = offset > 0,
            daysAway = (epochDay(millis) - todayEpoch).toInt(),
        )
    }
    val blanks = Math.floorMod(firstWeekday - weekStart, 7)
    val cells: List<CalendarDay?> = List(blanks) { null } + days
    return HijriMonth(
        title = format("yMMMM", islamicLocale, hijriFirst),
        span = span,
        weekdays = weekdays,
        fridayColumn = fridayColumn,
        days = cells + List((7 - cells.size % 7) % 7) { null },
        monthNumber = hijriMonthNumber,
        sacred = hijriMonthNumber in SACRED_MONTHS,
    )
}
