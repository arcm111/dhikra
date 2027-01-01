package io.github.arcm111.dhikra.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.DayPrayers
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerThird
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.Timing
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.uiDigits
import kotlin.math.roundToInt

/** How a prayer of the day stands, on its row of the prayer times. */
internal sealed interface PrayedMark {
    /** Checked off, [at] this time of the day (null: not known). */
    data class Prayed(val at: Int?) : PrayedMark
    data object Missed : PrayedMark
    data object MadeUp : PrayedMark
    /** Its time going on, not checked off yet. */
    data object Now : PrayedMark
}

/** The day's prayers begun so far, on the rows of the prayer times, each tapped to tell when it was prayed ([onPrayer]). */
internal class PrayedMarks(val marks: Map<Prayer, PrayedMark>, val onPrayer: (Prayer) -> Unit)

/** How each of the [tracked] prayers begun by [nowMinutes] stands in the day's [record]; [ended]: those whose time is over. */
internal fun prayedMarks(record: DayPrayers?, tracked: Set<Prayer>, timetable: PrayerTimetable, begun: (Prayer) -> Boolean, ended: (Prayer) -> Boolean): Map<Prayer, PrayedMark> =
    tracked.filter { it.isPrayer && begun(it) }.associateWith { prayer ->
        when {
            record != null && prayer in record.madeUp -> PrayedMark.MadeUp
            record != null && prayer in record.done -> PrayedMark.Prayed(record.timing[prayer]?.let { Math.floorMod(timetable.at(prayer) + it.elapsed, 24 * 60) })
            ended(prayer) -> PrayedMark.Missed
            else -> PrayedMark.Now
        }
    }

/** The minutes after its start offered at a tap. */
private val AfterStart = listOf(0, 15, 30, 60)

/**
 * When [prayer] was prayed, told afterwards: its time from its start to its end (to [latest], while it
 * is going on) on a slider, its usual moments a tap each, a minute more or less beside the hour
 * chosen. Or, instead: not prayed after all, or made up once its time was over.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrayedSheet(
    prayer: Prayer,
    timetable: PrayerTimetable,
    /** The latest it can have been prayed in its time: now, or its last minute. */
    latest: Timing,
    /** When it is kept as prayed; null: not known, or not prayed. */
    kept: Timing?,
    /** Whether its time is still going on. */
    now: Boolean,
    /** Given the time of the day chosen, in minutes. */
    onPrayed: (Int) -> Unit,
    onNotPrayed: (() -> Unit)?,
    onMadeUp: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val start = timetable.at(prayer)
    var elapsed by remember(prayer) { mutableIntStateOf((kept?.elapsed ?: if (now) latest.elapsed else AfterStart[1]).coerceIn(0, latest.elapsed)) }
    val clock = formatClock(start + elapsed)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.prayed_question, stringResource(prayer.label)),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.prayed_window, formatClock(start), formatClock(start + latest.length)),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                MinuteStep("−", stringResource(R.string.prayed_earlier), enabled = elapsed > 0) { elapsed-- }
                Text(
                    clock,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 120.dp),
                )
                MinuteStep("+", stringResource(R.string.prayed_later), enabled = elapsed < latest.elapsed) { elapsed++ }
            }
            // How early that is.
            val third = Timing(elapsed, latest.length).third
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(9.dp).background(Color(third.argb), CircleShape))
                Text(
                    stringResource(when (third) { PrayerThird.FIRST -> R.string.third_first; PrayerThird.SECOND -> R.string.third_second; PrayerThird.LAST -> R.string.third_last }),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (latest.elapsed > 0) Slider(
                value = elapsed.toFloat(),
                // By five minutes: the buttons do the rest.
                onValueChange = { value -> elapsed = if (value >= latest.elapsed) latest.elapsed else ((value / 5).roundToInt() * 5).coerceIn(0, latest.elapsed) },
                valueRange = 0f..latest.elapsed.toFloat(),
                modifier = Modifier.semantics { stateDescription = clock },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                AfterStart.filter { it == 0 || it < latest.elapsed }.forEach { minutes ->
                    FilterChip(
                        selected = elapsed == minutes,
                        onClick = { elapsed = minutes },
                        label = { Text(if (minutes == 0) stringResource(R.string.prayed_at_start) else stringResource(R.string.prayed_after, uiDigits(minutes))) },
                    )
                }
                if (now && latest.elapsed > 0) {
                    FilterChip(selected = elapsed == latest.elapsed, onClick = { elapsed = latest.elapsed }, label = { Text(stringResource(R.string.prayed_now)) })
                }
            }
            Button(onClick = { onPrayed(Math.floorMod(start + elapsed, 24 * 60)) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(stringResource(R.string.save))
            }
            if (onMadeUp != null) TextButton(onClick = onMadeUp) { Text(stringResource(R.string.prayed_made_up)) }
            if (onNotPrayed != null) TextButton(onClick = onNotPrayed) { Text(stringResource(R.string.prayed_not), color = scheme.error) }
        }
    }
}

@Composable
private fun MinuteStep(sign: String, label: String, enabled: Boolean, onClick: () -> Unit) =
    OutlinedIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp).semantics { contentDescription = label }) {
        Text(sign, style = MaterialTheme.typography.titleLarge)
    }
