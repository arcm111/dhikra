package io.github.arcm111.dhikra.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerLog
import io.github.arcm111.dhikra.data.PrayerThird
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.timingAt
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.prayer.icon
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.prayer.rememberSecondOfDay
import io.github.arcm111.dhikra.ui.theme.Orange
import io.github.arcm111.dhikra.ui.uiDigits

/** How one of the day's prayers stands, on the card's thirds. */
private sealed interface PrayerMark {
    /** Checked off this far into its time (0 its start, 1 its end). */
    data class Prayed(val fraction: Float) : PrayerMark
    /** Checked off, when not known. */
    data object PrayedUnknown : PrayerMark
    /** Its time going on, this far through. */
    data class Now(val fraction: Float) : PrayerMark
    data object Missed : PrayerMark
    /** Its time to come. */
    data object Later : PrayerMark
}

/**
 * The prayer at a glance, over the program's sections, in two rows. On top, the prayer time going on
 * — its name large, when it ends — and the time left to the next prayer (in its last hour in minutes
 * and seconds, in orange, as the prayer tab's card). Under a rule, three cells: the prayers left to
 * make up (a check on green when none, the number on red when some), how early today's prayers were
 * on average (the third they fell in, on a meter of the three), and today's five prayers each on its
 * time split in thirds — its start at the top — a dot where it was prayed, in the green of its third:
 * the lighter the earlier. Opens the prayer tab.
 */
@Composable
internal fun PrayerNowCard(
    /** The prayer times as such (each until the next), as the day's timeline has them. */
    timeline: DayTimeline,
    timetable: PrayerTimetable,
    log: PrayerLog,
    /** The program's day. */
    today: String,
    nowMinutes: Int,
    timeZone: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val periods = timeline.prayers
    val period = periods.getOrNull(timeline.prayerIndex) ?: return
    val prayer = period.prayer ?: return
    val next = periods[(timeline.prayerIndex + 1) % periods.size]
    val nextPrayer = next.prayer ?: return
    val scheme = MaterialTheme.colorScheme
    // The time left: in minutes (h:mm) while an hour or more is left, then in seconds (m:ss), in orange.
    val lastHour = minutesLeft(period.end, nowMinutes) <= 60
    val second = rememberSecondOfDay(timeZone, everySecond = lastHour)
    val secondsLeft = Math.floorMod(period.end * 60 - second, 24 * 3600)
    val underHour = secondsLeft < 3600
    val accent = if (underHour) Orange else scheme.primary
    val missed = remember(log, today, timetable, nowMinutes) { log.toMakeUp(today, timetable, nowMinutes).values.sum() }
    val marks = remember(log, today, timetable, nowMinutes, prayer) {
        val record = log.days[today]
        val missedToday = log.missed(today, today, timetable, nowMinutes).map { it.prayer }.toSet()
        Prayer.entries.filter { it.isPrayer }.associateWith { p ->
            when {
                p in missedToday -> PrayerMark.Missed
                record != null && p in record.done -> record.timing[p]?.let { PrayerMark.Prayed(it.fraction) } ?: PrayerMark.PrayedUnknown
                p == prayer -> PrayerMark.Now(timetable.timingAt(p, nowMinutes)?.fraction ?: 0f)
                else -> PrayerMark.Later
            }
        }
    }
    // How early today's prayers were: the average of those whose time is known.
    val early = marks.values.filterIsInstance<PrayerMark.Prayed>().map { it.fraction }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(Modifier.padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).background(scheme.primary.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(prayer.icon, null, tint = scheme.primary, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(prayer.label),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(R.string.prayer_now_until, formatClock(next.start)),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                // The time left to the next prayer.
                val clock = if (underHour) "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
                else "%d:%02d".format(secondsLeft / 3600, secondsLeft % 3600 / 60)
                val spoken = stringResource(R.string.prayer_next_after, stringResource(nextPrayer.label)) + " " +
                    if (secondsLeft >= 3600) stringResource(R.string.prayer_in_hours, uiDigits(secondsLeft / 3600), uiDigits(secondsLeft % 3600 / 60))
                    else stringResource(R.string.prayer_in_minutes, uiDigits(secondsLeft / 60))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }) {
                    Text(
                        stringResource(R.string.prayer_next_after, stringResource(nextPrayer.label)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                    )
                    Text(
                        uiDigits(clock),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = if (underHour) Orange else scheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f))
            Row(Modifier.height(IntrinsicSize.Min).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                MissedCell(missed, Modifier.weight(1f))
                CellDivider()
                EarlyCell(early, Modifier.weight(1.15f))
                CellDivider()
                ThirdsGraph(marks, current = prayer, modifier = Modifier.weight(1.5f).padding(horizontal = 6.dp))
            }
        }
    }
}

@Composable
private fun CellDivider() =
    VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

/** A cell's small heading. */
@Composable
private fun CellLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)

/**
 * The prayers left to make up, plain to see: none, a check on green («لا فوائت»); some, their number
 * on a red disc («فائتة»).
 */
@Composable
private fun MissedCell(count: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val good = count == 0
    val tone = if (good) scheme.primary else scheme.error
    val spoken = if (good) stringResource(R.string.missed_none)
    else LocalResources.current.getQuantityString(R.plurals.missed_short, count, uiDigits(count))
    Column(modifier.clearAndSetSemantics { contentDescription = spoken }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(30.dp).background(tone.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
            if (good) {
                Icon(Icons.Filled.Check, null, tint = tone, modifier = Modifier.size(19.dp))
            } else {
                Text(
                    uiDigits(count),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = tone,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (good) R.string.missed_none else R.string.prayer_missed),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tone,
            maxLines = 1,
        )
    }
}

/**
 * How early today's prayers were, on average ([fraction] into their time; null: none known yet): a
 * meter of the three thirds, the one it fell in lit in its green, and its name.
 */
@Composable
private fun EarlyCell(fraction: Float?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val third = fraction?.let(PrayerThird::of)
    Column(modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CellLabel(stringResource(R.string.early_today))
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            PrayerThird.entries.forEach { t ->
                val on = t == third
                Box(
                    Modifier
                        .size(width = if (on) 22.dp else 14.dp, height = 8.dp)
                        .background(Color(t.argb).copy(alpha = if (on) 1f else 0.3f), CircleShape),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            stringResource(
                when (third) {
                    PrayerThird.FIRST -> R.string.third_first
                    PrayerThird.SECOND -> R.string.third_second
                    PrayerThird.LAST -> R.string.third_last
                    null -> R.string.third_not_yet
                }
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (third == null) scheme.onSurfaceVariant else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Today's five prayers, a column each: its time a bar split in thirds (its start at the top), each
 * faintly in its green, and on it a dot where it was prayed, in its third's green; the one going on
 * with a line where its time is now; a missed one a ring past its end. Each named by its letter.
 */
@Composable
private fun ThirdsGraph(marks: Map<Prayer, PrayerMark>, current: Prayer, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val described = marks.entries.joinToString("، ") { (prayer, mark) ->
        res.getString(prayer.label) + " " + when (mark) {
            is PrayerMark.Prayed -> res.getString(
                when (PrayerThird.of(mark.fraction)) {
                    PrayerThird.FIRST -> R.string.third_first
                    PrayerThird.SECOND -> R.string.third_second
                    PrayerThird.LAST -> R.string.third_last
                }
            )
            PrayerMark.PrayedUnknown -> res.getString(R.string.third_prayed)
            PrayerMark.Missed -> res.getString(R.string.prayer_missed)
            is PrayerMark.Now, PrayerMark.Later -> res.getString(R.string.third_not_yet)
        }
    }
    Row(modifier.clearAndSetSemantics { contentDescription = described }, verticalAlignment = Alignment.Top) {
        marks.forEach { (prayer, mark) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                PrayerBar(mark, Modifier.width(22.dp).height(BarHeight + BarInset * 2))
                Text(
                    letterOf(stringResource(prayer.label)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (prayer == current) FontWeight.Bold else FontWeight.Normal,
                    color = if (prayer == current) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A prayer's letter: «ف» of «الفجر», "F" of "Fajr". */
private fun letterOf(name: String): String = name.removePrefix("ال").take(1)

@Composable
private fun PrayerBar(mark: PrayerMark, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val missed = scheme.error
    val primary = scheme.primary
    val ground = scheme.surfaceContainerLowest
    Canvas(modifier) {
        val barWidth = 8.dp.toPx()
        val left = (size.width - barWidth) / 2
        val top = BarInset.toPx()
        val height = BarHeight.toPx()
        val fade = if (mark == PrayerMark.Later) 0.45f else 1f
        // One pill, its thirds the lighter first, a hairline of the card between them.
        val pill = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(left, top, left + barWidth, top + height, CornerRadius(barWidth / 2)))
        }
        clipPath(pill) {
            PrayerThird.entries.forEachIndexed { i, third ->
                drawRect(
                    color = Color(third.argb).copy(alpha = 0.38f * fade),
                    topLeft = Offset(left, top + height * i / 3),
                    size = Size(barWidth, height / 3),
                )
            }
            listOf(1f / 3, 2f / 3).forEach { drawLine(ground, Offset(left, top + height * it), Offset(left + barWidth, top + height * it), 1.5.dp.toPx()) }
        }
        val cx = size.width / 2
        fun y(fraction: Float) = top + height * fraction
        val radius = 4.dp.toPx()
        when (mark) {
            is PrayerMark.Prayed -> {
                drawCircle(ground, radius + 2.dp.toPx(), Offset(cx, y(mark.fraction)))
                drawCircle(Color(PrayerThird.of(mark.fraction).argb), radius, Offset(cx, y(mark.fraction)))
            }
            PrayerMark.PrayedUnknown -> {
                drawCircle(ground, radius + 2.dp.toPx(), Offset(cx, y(0.5f)))
                drawCircle(primary, radius * 0.7f, Offset(cx, y(0.5f)), style = Stroke(2.dp.toPx()))
            }
            is PrayerMark.Now -> {
                val at = y(mark.fraction)
                drawLine(
                    primary.copy(alpha = 0.8f),
                    Offset(left - 4.dp.toPx(), at),
                    Offset(left + barWidth + 4.dp.toPx(), at),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
                )
                drawCircle(primary, 3.dp.toPx(), Offset(cx, at))
            }
            PrayerMark.Missed -> {
                val at = top + height + 1.dp.toPx()
                drawCircle(ground, radius, Offset(cx, at))
                drawCircle(missed, radius * 0.75f, Offset(cx, at), style = Stroke(2.dp.toPx()))
            }
            PrayerMark.Later -> Unit
        }
    }
}

private val BarHeight = 30.dp

/** Room above and below a bar, for its dots. */
private val BarInset = 5.dp
