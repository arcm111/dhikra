package io.github.arcm111.dhikra.ui.today

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.data.HijriDate
import io.github.arcm111.dhikra.data.IslamicEvent
import io.github.arcm111.dhikra.data.IslamicEvents
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.prayer.rememberSecondOfDay
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.OrangeLight
import io.github.arcm111.dhikra.ui.uiDigits

/** The main view's cards: their distance from the screen's edge and their content's from theirs, the icon they start with and the gap after it. */
internal val CardSide = 16.dp
internal val CardIcon = 40.dp
internal val CardGap = 12.dp

/** Today's occasions (the fasts too), and the next ones (not today's), as the calendar has them. */
internal data class DayEvents(val today: List<IslamicEvent>, val next: HijriDate.Coming?)

/** [DayEvents] of the program's day ([daysBack] before today's date in [timeZone]). */
@Composable
internal fun rememberDayEvents(timeZone: String?, daysBack: Int): DayEvents {
    val context = LocalContext.current
    val offset = HijriDate.offsetDays(context)
    val optional = HijriDate.showOptional(context)
    return remember(timeZone, daysBack, offset, optional) {
        val zone = java.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id)
        val now = System.currentTimeMillis() - daysBack * HijriDate.DAY_MS
        val hijri = HijriDate.ummAlQura(zone).apply { timeInMillis = now + HijriDate.shift(offset) }
        val weekday = java.util.Calendar.getInstance(zone).apply { timeInMillis = now }.get(java.util.Calendar.DAY_OF_WEEK)
        val today = IslamicEvents.on(hijri.get(android.icu.util.Calendar.MONTH) + 1, hijri.get(android.icu.util.Calendar.DAY_OF_MONTH), weekday, optional)
        val next = HijriDate.coming(now, zone, offset, optional, count = 4).firstOrNull { it.daysAway > 0 && it.event !in today }
        DayEvents(today, next)
    }
}

/** The day's Hijri date («١٥ رجب ١٤٤٨ هـ»), its day of the month (1–30), and the weekday. */
internal data class DayDates(val hijri: String, val hijriDayOfMonth: Int, val weekday: String)

/** [DayDates] of the program's day ([daysBack] before today in [timeZone]), the Hijri one adjusted by [hijriOffset] days. */
@Composable
internal fun rememberDayDates(timeZone: String?, daysBack: Int, hijriOffset: Int): DayDates = remember(timeZone, daysBack, hijriOffset, AppLanguage.current) {
    val zone = android.icu.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id)
    val now = java.util.Date(System.currentTimeMillis() - daysBack * HijriDate.DAY_MS)
    val hijriNow = java.util.Date(now.time + HijriDate.shift(hijriOffset))
    val arabic = AppLanguage.current == AppLanguage.AR
    fun hijri(skeleton: String) = runCatching {
        android.icu.text.DateFormat.getInstanceForSkeleton(
            skeleton,
            android.icu.util.ULocale(if (arabic) "ar@calendar=islamic-umalqura;numbers=arab" else "en@calendar=islamic-umalqura"),
        ).apply { this.timeZone = zone }.format(hijriNow)
    }.getOrDefault("")
    val weekday = runCatching {
        android.icu.text.DateFormat.getInstanceForSkeleton("EEEE", android.icu.util.ULocale(if (arabic) "ar" else "en"))
            .apply { this.timeZone = zone }.format(now)
    }.getOrDefault("")
    val day = HijriDate.ummAlQura(java.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id))
        .apply { timeInMillis = hijriNow.time }.get(android.icu.util.Calendar.DAY_OF_MONTH)
    DayDates(hijri("dMMMMyG"), day, weekday)
}

/**
 * The day, in the main view's header, on its glass. On top, the prayer going on, large, over the time
 * left of it, counting down (with a city chosen), across from the Hijri date over the weekday, and the
 * moon in its phase; then how far through its time it is, on a bar as wide as the card
 * ([PrayerBar]), and today's occasions and the next one, in turn ([EventsLine]). Opens the calendar.
 */
@Composable
internal fun DateEventsCard(
    dates: DayDates,
    events: DayEvents,
    /** The real time of day, in the prayer times' city. */
    clockMinutes: Int,
    /** The day's prayer times at [clockMinutes]; null without a city. */
    prayers: DayTimeline?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The prayer times' city's time zone, for the countdown's seconds. */
    timeZone: String? = null,
) {
    val soft = Color.White.copy(alpha = 0.72f)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = HeaderGlass,
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = CardSide, vertical = 8.dp)) {
            val period = prayers?.let { it.prayers.getOrNull(it.prayerIndex) }
            val prayer = period?.prayer
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (prayer != null) {
                    Column(Modifier.semantics(mergeDescendants = true) {}) {
                        Text(
                            stringResource(prayer.label),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        PrayerCountdown(prayers, timeZone)
                    }
                }
                // Alone, without a city: the date from the card's start.
                Column(
                    Modifier.weight(1f).padding(start = if (prayer != null) CardGap else 0.dp, end = 10.dp),
                    horizontalAlignment = if (prayer != null) Alignment.End else Alignment.Start,
                ) {
                    Text(
                        dates.hijri,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(dates.weekday, style = MaterialTheme.typography.labelMedium, color = soft, maxLines = 1)
                }
                // The moon as it is on this night of the month.
                MoonPhase(dates.hijriDayOfMonth, Modifier.size(28.dp))
            }
            if (prayers != null) PrayerBar(prayers, clockMinutes, Modifier.padding(top = 8.dp))
            EventsLine(events, Modifier.padding(top = 6.dp))
        }
    }
}

/** An occasion on the day's card: when it is, and its name; [today]'s in gold. */
private data class EventSlide(val whenText: String, val title: String, val today: Boolean)

/**
 * Today's occasions, then the next one coming, on one line: when there are several, one at a time, each
 * fading softly into the place of the one before it, nothing moving; a dot for each at the line's end.
 * Read aloud all together.
 */
@Composable
private fun EventsLine(events: DayEvents, modifier: Modifier = Modifier) {
    val soft = Color.White.copy(alpha = 0.72f)
    val slides = events.today.map { EventSlide(stringResource(R.string.events_today), stringResource(it.title), today = true) } +
        listOfNotNull(
            events.next?.let {
                EventSlide(
                    if (it.daysAway == 1) stringResource(R.string.events_tomorrow) else pluralStringResource(R.plurals.events_in_days, it.daysAway, uiDigits(it.daysAway)),
                    stringResource(it.event.title),
                    today = false,
                )
            },
        ).ifEmpty { if (events.today.isEmpty()) listOf(EventSlide(stringResource(R.string.events_none_soon), "", today = false)) else emptyList() }
    var at by remember(slides.size) { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(slides.size, lifecycle) {
        if (slides.size > 1) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(EVENT_MILLIS)
                at = (at + 1) % slides.size
            }
        }
    }
    val spoken = slides.joinToString("، ".takeIf { AppLanguage.current == AppLanguage.AR } ?: ", ") { "${it.whenText} ${it.title}".trim() }
    Row(modifier.clearAndSetSemantics { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        val shown = slides[at.coerceIn(slides.indices)]
        // (The star stays where it is: only its colour turns.)
        val star by animateColorAsState(if (shown.today) MustardLight else soft.copy(alpha = 0.55f), tween(EVENT_FADE_MILLIS * 2), label = "star")
        Icon(Icons.Filled.Star, null, tint = star, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        AnimatedContent(
            targetState = shown,
            // One gone before the other comes: the two are never read over each other.
            transitionSpec = {
                fadeIn(tween(EVENT_FADE_MILLIS, delayMillis = EVENT_FADE_MILLIS, easing = LinearOutSlowInEasing)) togetherWith
                    fadeOut(tween(EVENT_FADE_MILLIS, easing = FastOutLinearInEasing)) using null
            },
            label = "events",
            modifier = Modifier.weight(1f),
        ) { slide ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(slide.whenText, style = MaterialTheme.typography.labelMedium, color = soft, maxLines = 1)
                if (slide.title.isNotEmpty()) {
                    VerticalDivider(Modifier.height(14.dp).padding(horizontal = 8.dp), color = Color.White.copy(alpha = 0.2f))
                    Text(
                        slide.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (slide.today) MustardLight else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (slides.size > 1) {
            Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(slides.size) { i ->
                    val alpha by animateFloatAsState(if (i == at) 0.8f else 0.3f, tween(EVENT_FADE_MILLIS * 2), label = "dot")
                    Box(Modifier.size(4.dp).background(Color.White.copy(alpha = alpha), CircleShape))
                }
            }
        }
    }
}

/** How long an occasion stays before the next one takes its place. */
private const val EVENT_MILLIS = 8_000L

/** How long one takes to fade out, and the next to fade in after it. */
private const val EVENT_FADE_MILLIS = 600

/** The accent of the prayer going on with [left] minutes to the next: gold, in the last hour orange, as on the prayer tab. */
private fun prayerAccent(left: Int): Color = if (left < 60) OrangeLight else MustardLight

/** The time left until the next prayer, to the second ([countdownText]); read aloud with that prayer's name, in minutes. */
@Composable
private fun PrayerCountdown(timeline: DayTimeline, timeZone: String?) {
    val periods = timeline.prayers
    val period = periods.getOrNull(timeline.prayerIndex) ?: return
    val nextPrayer = stringResource((periods[(timeline.prayerIndex + 1) % periods.size].prayer ?: return).label)
    val secondsLeft = Math.floorMod(period.end * 60 - rememberSecondOfDay(timeZone), 24 * 3600)
    val left = secondsLeft / 60
    val spoken = nextPrayer + " " +
        if (left < 60) stringResource(R.string.prayer_in_minutes, uiDigits(left))
        else stringResource(R.string.prayer_in_hours, uiDigits(left / 60), uiDigits(left % 60))
    SteadyDigits(
        countdownText(secondsLeft),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = prayerAccent(left),
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/**
 * A running time, its digits each in a place as wide as the widest of them, so that nothing moves as
 * it counts (the font has figures of one width for the Latin digits only, not the Arabic ones). Left
 * to right in either language, as times are.
 */
@Composable
internal fun SteadyDigits(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val place = remember(measurer, style, density, AppLanguage.current) {
        with(density) { (0..9).maxOf { measurer.measure(uiDigits(it), style).size.width }.toDp() }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier) {
            text.forEach { char ->
                Text(
                    char.toString(),
                    style = style,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = if (char.isDigit()) Modifier.width(place) else Modifier,
                )
            }
        }
    }
}

/** How far through its time the prayer going on is, the card's whole width, filling from its start to the next prayer. */
@Composable
private fun PrayerBar(timeline: DayTimeline, nowMinutes: Int, modifier: Modifier = Modifier) {
    val period = timeline.prayers.getOrNull(timeline.prayerIndex) ?: return
    // (The countdown says it.)
    Box(modifier.fillMaxWidth().height(6.dp).background(Color.White.copy(alpha = 0.16f), CircleShape).clearAndSetSemantics {}) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(periodShare(period.start, period.end, nowMinutes))
                .background(prayerAccent(Math.floorMod(period.end - nowMinutes, 24 * 60)), CircleShape),
        )
    }
}

/**
 * The program followed, at the top of the main view, as its card in editing: its icon on a pale
 * disc, its name, its sections and steps and about how long a day of it takes; opens the program.
 */
@Composable
internal fun ProgramEntryCard(program: io.github.arcm111.dhikra.data.Program, minutes: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val green = scheme.primary
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = green.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, green.copy(alpha = 0.22f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = CardSide, end = 10.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(CardIcon).background(green.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(io.github.arcm111.dhikra.ui.components.ProgramIcon, null, tint = green, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(CardGap))
            Column(Modifier.weight(1f)) {
                Text(
                    program.name.ifBlank { stringResource(R.string.default_program_name) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        stringResource(R.string.program_summary, uiDigits(program.sections.size), uiDigits(program.itemCount)),
                        if (minutes > 0) androidx.compose.ui.res.pluralStringResource(R.plurals.program_minutes, minutes, uiDigits(minutes)) else null,
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
        }
    }
}

/**
 * The moon on the Hijri month's [day] (1–30): lit in gold, from a thin crescent on the right growing
 * to full in the middle of the month, then waning from the right, on a faint disc with a soft halo.
 */
@Composable
private fun MoonPhase(day: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2 * 0.78f
        val c = center
        drawCircle(MustardLight.copy(alpha = 0.10f), size.minDimension / 2, c)
        drawCircle(Color.White.copy(alpha = 0.14f), r, c)
        val phase = ((day - 1).coerceIn(0, 29) + 0.5f) / 29.53f
        val waxing = phase < 0.5f
        // The terminator: an ellipse as wide as the cosine of the phase.
        val a = r * kotlin.math.abs(kotlin.math.cos(2 * Math.PI * phase)).toFloat()
        val half = Path().apply {
            addArc(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r), if (waxing) -90f else 90f, 180f)
            close()
        }
        val oval = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c.x - a, c.y - r, c.x + a, c.y + r)) }
        val crescent = (phase < 0.25f || phase > 0.75f)
        val lit = Path().apply { op(half, oval, if (crescent) PathOperation.Difference else PathOperation.Union) }
        drawPath(lit, MustardLight)
    }
}

/**
 * The progress in detail, over the main view: the progress card with its spans (the day, the week,
 * the month, the year), then today's sections by prayer time, each with its steps done (gold once
 * finished); a section opens it.
 */
@Composable
internal fun ProgressDetailsScreen(
    state: UiState,
    timeline: DayTimeline,
    ordered: List<ProgramSection>,
    message: String?,
    onLoadPeriod: suspend (io.github.arcm111.dhikra.data.ProgressPeriod) -> io.github.arcm111.dhikra.data.PeriodProgress?,
    onOpenSection: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val scheme = MaterialTheme.colorScheme
    val groups = remember(timeline) {
        timeline.periods.map { it.prayer to it.sections } + listOf(null to timeline.untimed)
    }.map { (prayer, sections) -> prayer to sections.filter { it.trackableItems.isNotEmpty() } }.filter { it.second.isNotEmpty() }
    Surface(color = scheme.background, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = { PageHeader(title = stringResource(R.string.progress_details_title), onBack = onBack) },
            containerColor = scheme.background,
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "card") {
                    ProgressCard(
                        timeline = timeline,
                        ordered = ordered,
                        state = state,
                        message = message,
                        onClick = {},
                        light = true,
                        onLoadPeriod = onLoadPeriod,
                    )
                }
                item(key = "sectionsTitle") {
                    Text(
                        stringResource(R.string.progress_details_sections),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp).semantics { heading() },
                    )
                }
                groups.forEach { (prayer, sections) ->
                    item(key = "group/${prayer?.name ?: "untimed"}") {
                        Text(
                            prayer?.let { stringResource(it.label) } ?: stringResource(R.string.untimed_group),
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }
                    items(sections, key = { "section/" + it.id }) { section ->
                        SectionProgressRow(section, done = state.completedIn(section).coerceAtMost(section.trackableItems.size), onClick = { onOpenSection(section.id) })
                    }
                }
            }
        }
    }
}

/** A section's progress: its icon, title and time, its steps done of all, on a bar; gold once finished. */
@Composable
private fun SectionProgressRow(section: ProgramSection, done: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val total = section.trackableItems.size
    val finished = total > 0 && done >= total
    val tone = if (finished) MustardDeep else scheme.primary
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (finished) tone.copy(alpha = 0.45f) else scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).background(tone.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                if (finished) Icon(Icons.Filled.Check, null, tint = tone, modifier = Modifier.size(18.dp))
                else Icon(sectionIcon(section.icon), null, tint = tone, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    section.reminderMinutes?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(formatClock(it), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else done.toFloat() / total },
                    color = tone,
                    trackColor = scheme.onSurface.copy(alpha = 0.08f),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.progress_of, uiDigits(done), uiDigits(total)),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = tone,
                modifier = Modifier.widthIn(min = 36.dp),
            )
        }
    }
}
