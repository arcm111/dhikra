package io.github.arcm111.dhikra.ui.today

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.QuranDatabase
import io.github.arcm111.dhikra.data.QuranPages
import io.github.arcm111.dhikra.data.QuranPlace
import io.github.arcm111.dhikra.data.QuranReading
import io.github.arcm111.dhikra.data.QuranWird
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.data.reaches
import io.github.arcm111.dhikra.recitation.Recitation
import io.github.arcm111.dhikra.recitation.RecitationService
import io.github.arcm111.dhikra.recitation.RecitationState
import io.github.arcm111.dhikra.recitation.RecitationStatus
import io.github.arcm111.dhikra.recitation.message
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.components.ListenIcon
import io.github.arcm111.dhikra.ui.components.QuranIcon
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.uiDigits

/** Tenths of a page, as a number of pages: «٣», «٢٫٥». */
private fun pagesText(tenths: Int): String {
    val point = if (AppLanguage.current == AppLanguage.AR) "٫" else "."
    return uiDigits(if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}$point${tenths % 10}")
}

/**
 * The day's Quran on the main view: how much of the daily target is read, a tap going on from where
 * reading stopped; without a target, asking for one. While a recitation is listened to, the card says
 * so, with where it is: a tap opens it there.
 */
@Composable
internal fun QuranWirdCard(
    /** The program's day. */
    today: String,
    actions: HomeActions,
    /** Opens the Quran's tab. */
    onOpenQuran: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val wird by QuranWird.state(context).collectAsStateWithLifecycle()
    val recitation by Recitation.state.collectAsStateWithLifecycle()
    val surahs by produceState(emptyList<Surah>()) { value = QuranDatabase.get(context).lookup.surahs() }
    val reading = wird.on(today)
    val target = wird.target
    val done = reading.reaches(target)
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) WirdSheet(
        target = target,
        byHand = reading.byHand,
        onSave = { pages, byHand ->
            choosing = false
            QuranWird.setTarget(context, pages)
            if (byHand != reading.byHand) QuranWird.setByHand(context, today, byHand)
        },
        onDismiss = { choosing = false },
    )
    val last = QuranReading.last(context)
    val goOn = {
        val place = QuranReading.last(context)
        if (place == null || recitation.on) onOpenQuran() else actions.onOpenQuranAt(place)
    }
    val ink = if (done) LocalDhikraPalette.current.ornamentText else scheme.primary
    Surface(
        onClick = { if (target == 0) choosing = true else goOn() },
        shape = MaterialTheme.shapes.large,
        color = ink.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, ink.copy(alpha = if (recitation.on) 0.6f else 0.22f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(Modifier.padding(start = CardSide, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(CardIcon).background(ink.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (done) Icons.Filled.Check else QuranIcon, null, tint = ink, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(CardGap))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(if (done) R.string.wird_done else R.string.wird_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (done) ink else scheme.onSurface,
                    )
                    if (target == 0) {
                        Text(stringResource(R.string.wird_none), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    } else {
                        val name = last?.let { place -> surahs.firstOrNull { it.number == place.sura } }?.name
                        Text(
                            pluralStringResource(R.plurals.wird_progress, target, pagesText(reading.tenths), uiDigits(target)) + "  ·  " +
                                if (name == null) stringResource(R.string.wird_start) else stringResource(R.string.wird_continue, name),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = { (reading.pages / target).coerceIn(0f, 1f) },
                            color = ink,
                            trackColor = ink.copy(alpha = 0.14f),
                            drawStopIndicator = {},
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(CircleShape),
                        )
                    }
                }
                if (target == 0) {
                    FilledTonalButton(onClick = { choosing = true }, modifier = Modifier.padding(horizontal = 6.dp)) { Text(stringResource(R.string.wird_set)) }
                } else {
                    IconButton(onClick = { choosing = true }) {
                        Icon(Icons.Outlined.Edit, stringResource(R.string.wird_change), tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (recitation.on) {
                HorizontalDivider(Modifier.padding(horizontal = CardSide), color = ink.copy(alpha = 0.18f))
                ListeningRow(
                    recitation,
                    surahOf = { n -> surahs.firstOrNull { it.number == n } },
                    onOpen = {
                        val sura = recitation.place?.sura
                        if (sura == null) onOpenQuran()
                        else {
                            // Followed again, from the surah it is in: the reader turns to its ayah by itself.
                            Recitation.attach(true)
                            Recitation.opened(sura)
                            actions.onOpenQuranAt(QuranPlace(sura, 0))
                        }
                    },
                    onStop = { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RecitationService.stop(context) },
                )
            }
        }
    }
}

/** The recitation listened to: its surah and ayah (or what listening is at), opened by a tap, and stopping it. */
@Composable
private fun ListeningRow(recitation: RecitationState, surahOf: (Int) -> Surah?, onOpen: () -> Unit, onStop: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val place = recitation.place?.takeIf { recitation.status == RecitationStatus.FOLLOWING }
    val surah = place?.let { surahOf(it.sura) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.wird_open_recitation), onClick = onOpen)
            .padding(start = CardSide, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(CardIcon), contentAlignment = Alignment.Center) { BreathingIcon() }
        Spacer(Modifier.width(CardGap))
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(stringResource(R.string.wird_listening), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text(
                if (place != null && surah != null) {
                    val name = stringResource(R.string.quran_reader_surah, surah.name)
                    if (place.ayah > 0) name + "  ·  " + stringResource(R.string.quran_ayah, uiDigits(place.ayah)) else name
                } else stringResource(recitation.message),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onStop) {
            Icon(Icons.Filled.Close, stringResource(R.string.recitation_stop), tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

/** The sound waves, fading in and out while listening. */
@Composable
private fun BreathingIcon() {
    val alpha by rememberInfiniteTransition(label = "listening").animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "waves",
    )
    Icon(ListenIcon, null, tint = LocalDhikraPalette.current.ornamentText, modifier = Modifier.size(22.dp).graphicsLayer { this.alpha = alpha })
}

/** A dot over the Quran's tab while a recitation is listened to. */
@Composable
internal fun RecitationDot(modifier: Modifier = Modifier) {
    val recitation by Recitation.state.collectAsStateWithLifecycle()
    if (!recitation.on) return
    val label = stringResource(R.string.wird_listening)
    Box(modifier.size(8.dp).background(LocalDhikraPalette.current.ornamentText, CircleShape).semantics { contentDescription = label })
}

/** The targets offered at a tap: up to half a juz' and a whole one. */
private val Targets = listOf(1, 2, 5, 10, 20)

/** The daily target, chosen: so many pages a day, and how long the whole Quran takes at that; and the pages read today elsewhere. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WirdSheet(target: Int, byHand: Int, onSave: (target: Int, byHand: Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var pages by rememberSaveable { mutableIntStateOf(if (target > 0) target else 2) }
    var elsewhere by rememberSaveable { mutableIntStateOf(byHand) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.wird_goal_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            PagesStepper(pages, from = 1, onChange = { pages = it }, large = true)
            val days = (QuranPages.COUNT + pages - 1) / pages
            Text(pluralStringResource(R.plurals.wird_khatma, days, uiDigits(days)), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                Targets.forEach { choice ->
                    FilterChip(
                        selected = pages == choice,
                        onClick = { pages = choice },
                        label = {
                            Text(
                                when (choice) {
                                    20 -> stringResource(R.string.wird_juz)
                                    10 -> stringResource(R.string.wird_half_juz)
                                    else -> pluralStringResource(R.plurals.wird_pages, choice, uiDigits(choice))
                                },
                            )
                        },
                    )
                }
            }
            Text(
                stringResource(R.string.wird_goal_note),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.wird_by_hand), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                PagesStepper(elsewhere, from = 0, onChange = { elsewhere = it }, large = false)
            }
            Button(onClick = { onSave(pages, elsewhere) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
            if (target > 0) TextButton(onClick = { onSave(0, elsewhere) }) { Text(stringResource(R.string.wird_remove), color = scheme.error) }
        }
    }
}

/** A number of pages between − and +. */
@Composable
private fun PagesStepper(pages: Int, from: Int, onChange: (Int) -> Unit, large: Boolean) {
    val fewer = stringResource(R.string.decrease)
    val more = stringResource(R.string.increase)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (large) 16.dp else 4.dp)) {
        OutlinedIconButton(onClick = { onChange(pages - 1) }, enabled = pages > from, modifier = Modifier.semantics { contentDescription = fewer }) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            if (large) pluralStringResource(R.plurals.wird_pages, pages, uiDigits(pages)) else uiDigits(pages),
            style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(if (large) 150.dp else 36.dp),
        )
        OutlinedIconButton(onClick = { onChange(pages + 1) }, enabled = pages < QuranPages.COUNT, modifier = Modifier.semantics { contentDescription = more }) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
