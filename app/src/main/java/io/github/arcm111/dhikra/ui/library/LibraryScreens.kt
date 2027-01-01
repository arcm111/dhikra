package io.github.arcm111.dhikra.ui.library

import androidx.compose.foundation.layout.FlowRow
import io.github.arcm111.dhikra.data.shownCategory
import io.github.arcm111.dhikra.data.LibraryCategory
import androidx.compose.ui.semantics.heading
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.role
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.data.Quran
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.Checkbox
import io.github.arcm111.dhikra.ui.formatClock
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Notifications
import io.github.arcm111.dhikra.reminder.InspirationReminders
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.ArrowDropDown
import io.github.arcm111.dhikra.ui.home.label
import io.github.arcm111.dhikra.ui.home.EditStepCard
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.ui.components.CompactTextField
import io.github.arcm111.dhikra.ui.components.EditorPopup
import io.github.arcm111.dhikra.ui.components.EditorPopupTitle
import io.github.arcm111.dhikra.ui.components.PopupBody
import io.github.arcm111.dhikra.ui.components.PopupNotice

import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import io.github.arcm111.dhikra.ui.AppLanguage
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import io.github.arcm111.dhikra.data.ReminderSound
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.GroupItem
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.ProgramJson
import io.github.arcm111.dhikra.data.QuranPassage
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.data.reads
import io.github.arcm111.dhikra.ui.components.BeadsIcon
import io.github.arcm111.dhikra.ui.components.MosqueIcon
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.ReminderSoundDialog
import io.github.arcm111.dhikra.ui.components.reminderSoundLabel
import io.github.arcm111.dhikra.ui.components.QuranIcon
import io.github.arcm111.dhikra.ui.components.StarOrnamentIcon
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.uiDigits
import io.github.arcm111.dhikra.ui.components.FavouriteIcon
import io.github.arcm111.dhikra.ui.components.FavouriteFilledIcon
import androidx.compose.material.icons.outlined.Info
import io.github.arcm111.dhikra.data.newId
import io.github.arcm111.dhikra.ui.components.clearButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.height
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arcm111.dhikra.overlay.CounterOverlayService
import io.github.arcm111.dhikra.overlay.OverlayCounterView
import kotlin.math.roundToInt
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.alpha
import io.github.arcm111.dhikra.data.OverlayFade

/** Name of the library collection holding entries of this type. */
val ItemType.collectionName: Int
    get() = when (this) {
        ItemType.QURAN -> R.string.collection_quran
        ItemType.DUA -> R.string.collection_dua
        else -> R.string.collection_dhikr
    }

/** What the settings screen can ask for. */
class SettingsActions(
    val onTextSize: () -> Unit,
    val onShare: () -> Unit,
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onResetToday: () -> Unit,
    val onRestoreDefault: () -> Unit,
)

/** A screen's top: no bar, its title on the page (see [PageHeader]), with optional [tabs] below it. */
@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit, tabs: (@Composable () -> Unit)? = null) {
    PageHeader(title = title, onBack = onBack, below = tabs)
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    actions: SettingsActions,
    sectionSound: ReminderSound = ReminderSound.Default,
    onSectionSound: (ReminderSound) -> Unit = {},
    /** The floating counter's size, a share of its default. */
    overlayScale: Float = 1f,
    onOverlayScale: (Float) -> Unit = {},
    /** How the floating counter fades while left alone. */
    overlayFade: OverlayFade = OverlayFade(),
    onOverlayFade: (OverlayFade) -> Unit = {},
    /** Whether leaving the app with a counter open floats it. */
    overlayAuto: Boolean = true,
    onOverlayAuto: (Boolean) -> Unit = {},
    /** Shares the texts picked for the random reminders as a Dhikra file. */
    onShareReminders: () -> Unit = {},
    /** How many texts the random reminders have (the library's reminders). */
    reminderCount: Int = 0,
    /** Opens the prayer times' settings (the city, how they are calculated, their alerts). */
    onOpenPrayerSettings: () -> Unit = {},
) {
    var choosingOverlayFade by rememberSaveable { mutableStateOf(false) }
    if (choosingOverlayFade) {
        OverlayFadeDialog(
            initial = overlayFade,
            onConfirm = { onOverlayFade(it); choosingOverlayFade = false },
            onDismiss = { choosingOverlayFade = false },
        )
    }
    var choosingSound by rememberSaveable { mutableStateOf(false) }
    var choosingOverlaySize by rememberSaveable { mutableStateOf(false) }
    if (choosingOverlaySize) {
        OverlaySizeDialog(
            initial = overlayScale,
            onConfirm = { onOverlayScale(it); choosingOverlaySize = false },
            onDismiss = { choosingOverlaySize = false },
        )
    }
    var choosingLanguage by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    if (choosingLanguage) {
        LanguageDialog(
            current = AppLanguage.current,
            onSelect = { language ->
                choosingLanguage = false
                if (language != AppLanguage.current && activity != null) {
                    // The screen is rebuilt in the new language (and direction).
                    AppLanguage.save(activity, language)
                    activity.recreate()
                }
            },
            onDismiss = { choosingLanguage = false },
        )
    }
    if (choosingSound) {
        ReminderSoundDialog(
            current = sectionSound,
            allowAzan = false,
            title = stringResource(R.string.section_sound),
            onSelect = { onSectionSound(it); choosingSound = false },
            onDismiss = { choosingSound = false },
        )
    }
    Scaffold(
        topBar = { ScreenHeader(stringResource(R.string.settings), onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Every setting on one page: each category under its heading.
            SettingsPage.entries.forEach { shown ->
            item(key = "heading/${shown.name}") { SettingsHeading(shown) }
            when (shown) {
                SettingsPage.Display -> {
                    item { PageHint(R.string.settings_display_hint) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.action_text_size),
                        leading = { RowIcon { Text(stringResource(R.string.text_size_glyph), style = MaterialTheme.typography.titleMedium) } },
                        onClick = actions.onTextSize,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.language_title),
                        leading = { RowIcon { Text(stringResource(R.string.language_glyph), style = MaterialTheme.typography.titleMedium) } },
                        subtitle = stringResource(AppLanguage.current.label),
                        onClick = { choosingLanguage = true },
                    )
                }
            }
                }
                SettingsPage.Overlay -> {
                    item { PageHint(R.string.settings_overlay_hint) }
            item {
                SettingsGroup {
                    AutoFloatRow(overlayAuto, onOverlayAuto)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.overlay_size),
                        leading = { RowIcon { Icon(painterResource(R.drawable.ic_pop_out), null, Modifier.size(20.dp)) } },
                        subtitle = stringResource(R.string.progress_percent, uiDigits((overlayScale * 100).roundToInt())),
                        onClick = { choosingOverlaySize = true },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.overlay_fade),
                        leading = { RowIcon { Icon(painterResource(R.drawable.ic_pop_out), null, Modifier.size(20.dp).alpha(0.5f)) } },
                        subtitle = if (overlayFade.enabled) {
                            stringResource(
                                R.string.overlay_fade_summary,
                                stringResource(R.string.progress_percent, uiDigits((overlayFade.opacity * 100).roundToInt())),
                                uiDigits(overlayFade.delaySeconds),
                            )
                        } else {
                            stringResource(R.string.overlay_fade_off)
                        },
                        onClick = { choosingOverlayFade = true },
                    )
                }
            }
                }
                SettingsPage.Reminders -> {
                    item { PageHint(R.string.settings_reminders_hint) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.section_sound),
                        subtitle = reminderSoundLabel(sectionSound),
                        leading = { RowIcon(Icons.Outlined.Notifications) },
                        onClick = { choosingSound = true },
                        chevron = true,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    InspirationSettings(onShare = onShareReminders, picked = reminderCount)
                }
            }
            // The occasions of the Hijri year: reminded the evening before; the Hijri date adjusted.
            item { SettingsGroup { OccasionSettings() } }
                }
                SettingsPage.Data -> {
                    item { PageHint(R.string.settings_data_hint) }
            item {
                SettingsGroup {
                    SettingsRow(
                        stringResource(R.string.action_export),
                        leading = { RowIcon { Icon(painterResource(R.drawable.ic_upload), null) } },
                        onClick = actions.onExport,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        stringResource(R.string.action_import),
                        leading = { RowIcon { Icon(painterResource(R.drawable.ic_download), null) } },
                        onClick = actions.onImport,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(stringResource(R.string.action_reset_today), leading = { RowIcon(Icons.Outlined.Refresh) }, onClick = actions.onResetToday)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(stringResource(R.string.action_restore_default), leading = { RowIcon(StarOrnamentIcon) }, onClick = actions.onRestoreDefault)
                }
            }
                }
                // The prayer times have their own screen (the city, the alerts, the calculation).
                SettingsPage.Prayer -> item(key = "prayer") {
                    CategoryCard(SettingsPage.Prayer, stringResource(R.string.settings_prayer_summary), onClick = onOpenPrayerSettings)
                }
            }
            }
        }
    }
}

/** A category's heading on the settings page: its icon and name in green. */
@Composable
private fun SettingsHeading(page: SettingsPage) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.primary) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { page.icon()() }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** The settings' categories: their icon, name and a line on what they hold. */
private enum class SettingsPage(val title: Int) {
    Display(R.string.settings_display),
    Overlay(R.string.settings_overlay),
    Reminders(R.string.settings_reminders),
    Prayer(R.string.prayer_times),
    Data(R.string.settings_data),
}

@Composable
private fun SettingsPage.icon(): @Composable () -> Unit = when (this) {
    SettingsPage.Display -> { { Text(stringResource(R.string.text_size_glyph), style = MaterialTheme.typography.titleMedium) } }
    SettingsPage.Overlay -> { { Icon(painterResource(R.drawable.ic_pop_out), null, Modifier.size(20.dp)) } }
    SettingsPage.Reminders -> { { Icon(Icons.Outlined.Notifications, null) } }
    SettingsPage.Prayer -> { { Icon(PrayerIcon, null) } }
    SettingsPage.Data -> { { Icon(painterResource(R.drawable.ic_upload), null) } }
}

/** A line on top of the categories: everything is changed here, and kept at once. */
@Composable
private fun SettingsIntro() {
    Text(
        stringResource(R.string.settings_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

/** A category's page: a line saying what it is for. */
@Composable
private fun PageHint(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

/** A category of the settings: its icon, name and what it holds; a tap opens it. */
@Composable
private fun CategoryCard(page: SettingsPage, summary: String, onClick: () -> Unit) {
    SettingsGroup {
        SettingsRow(
            title = stringResource(page.title),
            subtitle = summary,
            leading = { RowIcon(page.icon()) },
            onClick = onClick,
            chevron = true,
        )
    }
}

/**
 * About the app, a screen of its own (from the main menu): its version, licence and source code,
 * its privacy policy, and where its texts, cities, prayer-time calculation and azan come from —
 * each a tap from its page.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { ScreenHeader(stringResource(R.string.settings_about), onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                // Tanzil's terms: the source of the Quran text is named, with a link to tanzil.net.
                val uriHandler = LocalUriHandler.current
                val url = stringResource(R.string.quran_source_url)
                val context = LocalContext.current
                val version = remember {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                }
                SettingsGroup {
                    // The app itself: its version, licence (GPL-3.0) and source code, and its privacy policy.
                    val sourceUrl = stringResource(R.string.about_source_url)
                    SettingsRow(
                        title = stringResource(R.string.about_app, version),
                        subtitle = stringResource(R.string.about_app_details),
                        leading = { RowIcon(Icons.Outlined.Info) },
                        onClick = { uriHandler.openUri(sourceUrl) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val privacyUrl = stringResource(R.string.privacy_policy_url)
                    SettingsRow(
                        title = stringResource(R.string.privacy_policy),
                        subtitle = stringResource(R.string.privacy_policy_details),
                        leading = { RowIcon(Icons.Outlined.Lock) },
                        onClick = { uriHandler.openUri(privacyUrl) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.quran_source),
                        subtitle = stringResource(R.string.quran_source_details),
                        leading = { RowIcon(QuranIcon) },
                        onClick = { uriHandler.openUri(url) },
                    )
                    // The MIT licence of the morning and evening adhkar texts asks for this notice.
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val adhkarUrl = stringResource(R.string.adhkar_source_url)
                    SettingsRow(
                        title = stringResource(R.string.adhkar_source),
                        subtitle = stringResource(R.string.adhkar_source_details),
                        leading = { RowIcon(BeadsIcon) },
                        onClick = { uriHandler.openUri(adhkarUrl) },
                    )
                    // The guide's hadith texts (fawazahmed0/hadith-api, Unlicense; text from sunnah.com).
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.guide_src_hadith),
                        subtitle = stringResource(R.string.guide_src_hadith_details),
                        leading = { RowIcon(io.github.arcm111.dhikra.ui.components.ScrollIcon) },
                        onClick = { uriHandler.openUri("https://github.com/fawazahmed0/hadith-api") },
                    )
                    // Hisn al-Muslim: its author, and the HisnElmoslem app's data (GPL-3.0).
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(R.string.hisn_source),
                        subtitle = stringResource(R.string.hisn_source_details),
                        leading = { RowIcon(BeadsIcon) },
                        onClick = { uriHandler.openUri("https://github.com/muslimpack/HisnElmoslem_App") },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val azanUrl = stringResource(R.string.azan_source_url)
                    SettingsRow(
                        title = stringResource(R.string.azan_source),
                        subtitle = stringResource(R.string.azan_source_details),
                        leading = { RowIcon(MosqueIcon) },
                        onClick = { uriHandler.openUri(azanUrl) },
                    )
                    // GeoNames' licence (CC BY 4.0) asks for this credit.
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val geonamesUrl = stringResource(R.string.geonames_source_url)
                    SettingsRow(
                        title = stringResource(R.string.geonames_source),
                        subtitle = stringResource(R.string.geonames_source_details),
                        leading = { RowIcon(Icons.Outlined.LocationOn) },
                        onClick = { uriHandler.openUri(geonamesUrl) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val adhanUrl = stringResource(R.string.adhan_source_url)
                    SettingsRow(
                        title = stringResource(R.string.adhan_source),
                        subtitle = stringResource(R.string.adhan_source_details),
                        leading = { RowIcon(PrayerIcon) },
                        onClick = { uriHandler.openUri(adhanUrl) },
                    )
                }
            }
        }
    }
}

/**
 * The floating counter's size: the bubble itself, drawn as it floats, and a slider from 60 % to
 * 160 % of its default. A bubble shown over the apps takes the new size once saved.
 */
@Composable
private fun OverlaySizeDialog(initial: Float, onConfirm: (Float) -> Unit, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.overlay_size)) },
        text = {
            Column {
                Box(
                    // As tall as the largest bubble, so the dialog keeps its size while sliding.
                    Modifier.fillMaxWidth().height(176.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { context ->
                            OverlayCounterView(context, onTap = {}, onLongPress = {}, onDrag = { _, _ -> }, onDragEnd = {})
                                .apply { count = 33 }
                        },
                        update = { it.scale = scale },
                    )
                }
                Text(
                    text = stringResource(R.string.progress_percent, uiDigits((scale * 100).roundToInt())),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Slider(
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = OverlayCounterView.MIN_SCALE..OverlayCounterView.MAX_SCALE,
                    steps = 9,
                )
                Text(
                    text = stringResource(R.string.overlay_size_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(scale) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * How the floating counter fades while left alone: on or off, how faint it turns, and after how
 * many seconds without a touch. A touch always makes it solid again.
 */
@Composable
private fun OverlayFadeDialog(initial: OverlayFade, onConfirm: (OverlayFade) -> Unit, onDismiss: () -> Unit) {
    var enabled by remember { mutableStateOf(initial.enabled) }
    var opacity by remember { mutableFloatStateOf(initial.opacity) }
    var delay by remember { mutableFloatStateOf(initial.delaySeconds.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.overlay_fade)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.overlay_fade_switch),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(
                        R.string.overlay_fade_opacity,
                        stringResource(R.string.progress_percent, uiDigits((opacity * 100).roundToInt())),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    valueRange = OverlayFade.MIN_OPACITY..OverlayFade.MAX_OPACITY,
                    steps = 6,
                    enabled = enabled,
                )
                Text(
                    text = stringResource(R.string.overlay_fade_delay, uiDigits(delay.roundToInt())),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = delay,
                    onValueChange = { delay = it },
                    valueRange = OverlayFade.MIN_DELAY_SECONDS.toFloat()..OverlayFade.MAX_DELAY_SECONDS.toFloat(),
                    steps = OverlayFade.MAX_DELAY_SECONDS - OverlayFade.MIN_DELAY_SECONDS - 1,
                    enabled = enabled,
                )
                Text(
                    text = stringResource(R.string.overlay_fade_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(OverlayFade(enabled, (opacity * 10).roundToInt() / 10f, delay.roundToInt()))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun GroupTitle(title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) { Column { content() } }
}

@Composable
private fun RowIcon(icon: ImageVector) = RowIcon { Icon(icon, null) }

@Composable
private fun RowIcon(content: @Composable () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer,
            content = content,
        )
    }
}

/** The interface language: the app's own interface only, the texts stay as they are written. */
@Composable
private fun LanguageDialog(current: AppLanguage, onSelect: (AppLanguage) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = language == current, role = Role.RadioButton) { onSelect(language) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(language.label), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Text(
                    text = stringResource(R.string.language_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * The random reminders' settings: on or off; how many a day and between which hours; their sound;
 * how many texts are picked (with the bell in the library); and a reminder shown at once, to see one.
 */
@Composable
private fun InspirationSettings(onShare: () -> Unit, picked: Int) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var settings by remember { mutableStateOf(InspirationReminders.settings(context)) }
    val save = { changed: InspirationReminders.Settings ->
        settings = changed
        InspirationReminders.saveSettings(context, changed)
    }
    val scheme = MaterialTheme.colorScheme
    var choosingSound by rememberSaveable { mutableStateOf(false) }
    if (choosingSound) {
        ReminderSoundDialog(
            current = settings.sound,
            allowAzan = false,
            title = stringResource(R.string.inspiration_sound),
            onSelect = { save(settings.copy(sound = it)); choosingSound = false },
            onDismiss = { choosingSound = false },
        )
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowIcon { Icon(Icons.Outlined.Notifications, null) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.inspiration_settings), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.inspiration_channel_desc), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
            Switch(checked = settings.enabled, onCheckedChange = { save(settings.copy(enabled = it)) })
        }
        if (settings.enabled) {
            StepperRow(
                label = stringResource(R.string.inspiration_per_day),
                value = uiDigits(settings.perDay),
                onMinus = { save(settings.copy(perDay = settings.perDay - 1)) }.takeIf { settings.perDay > 1 },
                onPlus = { save(settings.copy(perDay = settings.perDay + 1)) }.takeIf { settings.perDay < InspirationReminders.MAX_PER_DAY },
            )
            StepperRow(
                label = stringResource(R.string.inspiration_from),
                value = formatClock(settings.fromMinutes),
                onMinus = { save(settings.copy(fromMinutes = settings.fromMinutes - 60)) }.takeIf { settings.fromMinutes >= 60 },
                onPlus = { save(settings.copy(fromMinutes = settings.fromMinutes + 60)) }.takeIf { settings.fromMinutes + 60 < settings.toMinutes },
            )
            StepperRow(
                label = stringResource(R.string.inspiration_to),
                value = formatClock(settings.toMinutes % (24 * 60)),
                onMinus = { save(settings.copy(toMinutes = settings.toMinutes - 60)) }.takeIf { settings.toMinutes - 60 > settings.fromMinutes },
                onPlus = { save(settings.copy(toMinutes = settings.toMinutes + 60)) }.takeIf { settings.toMinutes + 60 <= 24 * 60 },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { choosingSound = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.inspiration_sound), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(reminderSoundLabel(settings.sound), style = MaterialTheme.typography.bodyMedium, color = scheme.primary)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
            }
            Text(
                stringResource(R.string.inspiration_picked, uiDigits(picked)) + " — " + stringResource(R.string.inspiration_pick_hint),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            TextButton(
                enabled = picked > 0,
                onClick = {
                    scope.launch {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            InspirationReminders.pick(context, io.github.arcm111.dhikra.data.ProgramRepository(context).load().library.entries)
                                ?.let { InspirationReminders.show(context, it) }
                        }
                    }
                },
            ) { Text(stringResource(R.string.inspiration_preview)) }
            // The picked texts as a Dhikra file, for another phone to import.
            TextButton(enabled = picked > 0, onClick = onShare) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.share_reminders))
            }
        }
    }
}

/**
 * The occasions' settings: their reminder the evening before (on or off), and the Hijri date moved
 * a day or two (moon sighting where the user lives), for the whole app.
 */
@Composable
private fun OccasionSettings() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var on by remember { mutableStateOf(io.github.arcm111.dhikra.data.HijriDate.remindersOn(context)) }
    var offset by remember { mutableIntStateOf(io.github.arcm111.dhikra.data.HijriDate.offsetDays(context)) }
    SwitchRow(
        title = stringResource(R.string.event_reminders),
        subtitle = stringResource(R.string.event_reminders_note),
        icon = { RowIcon(io.github.arcm111.dhikra.ui.components.TodayIcon) },
        checked = on,
        onCheckedChange = {
            on = it
            io.github.arcm111.dhikra.data.HijriDate.setRemindersOn(context, it)
            io.github.arcm111.dhikra.reminder.EventReminders.schedule(context)
        },
    )
    val max = io.github.arcm111.dhikra.data.HijriDate.MAX_OFFSET
    fun set(days: Int) {
        offset = days
        io.github.arcm111.dhikra.data.HijriDate.setOffsetDays(context, days)
        runCatching { io.github.arcm111.dhikra.widget.Widgets.updateAll(context) }
        io.github.arcm111.dhikra.reminder.EventReminders.schedule(context)
    }
    StepperRow(
        label = stringResource(R.string.hijri_adjust),
        value = (if (offset > 0) "+" else if (offset < 0) "−" else "") + uiDigits(kotlin.math.abs(offset)),
        onMinus = if (offset > -max) ({ set(offset - 1) }) else null,
        onPlus = if (offset < max) ({ set(offset + 1) }) else null,
    )
    Text(
        stringResource(R.string.hijri_adjust_note),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp),
    )
}

/** A setting's value between − and + (each null when it cannot go further that way). */
@Composable
private fun StepperRow(label: String, value: String, onMinus: (() -> Unit)?, onPlus: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(start = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = { onMinus?.invoke() }, enabled = onMinus != null) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text(value, style = MaterialTheme.typography.titleSmall, modifier = Modifier.widthIn(min = 48.dp), textAlign = TextAlign.Center)
        IconButton(onClick = { onPlus?.invoke() }, enabled = onPlus != null) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}

private val AppLanguage.label: Int
    get() = when (this) {
        AppLanguage.AR -> R.string.language_arabic
        AppLanguage.EN -> R.string.language_english
    }

/**
 * Floating a counter by itself when the app is left: on only once Android lets the app show over
 * others — turning it on asks for it when it does not.
 */
@Composable
private fun AutoFloatRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(CounterOverlayService.canShow(context)) }
    // Back from Android's page.
    LifecycleResumeEffect(Unit) {
        allowed = CounterOverlayService.canShow(context)
        onPauseOrDispose {}
    }
    SwitchRow(
        title = stringResource(R.string.overlay_auto),
        subtitle = stringResource(if (allowed) R.string.overlay_auto_hint else R.string.overlay_auto_needs),
        icon = { RowIcon { Icon(painterResource(R.drawable.ic_pop_out), null, Modifier.size(20.dp)) } },
        checked = enabled && allowed,
        onCheckedChange = { on ->
            onChange(on)
            if (on && !allowed) runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
                )
            }
        },
    )
}

/** A setting turned on or off: its icon, title and what it does, and the switch. */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsRow(
    title: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    subtitle: String? = null,
    chevron: Boolean = false,
) {
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (chevron) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------ Collection

@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit) =
    io.github.arcm111.dhikra.ui.components.SearchBox(value = query, onValueChange = onQueryChange, placeholder = stringResource(R.string.search))

@Composable
internal fun EmptyText(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
    )
}

/** The entry's text as previewed in the lists: a Quran text's ayah numbers in Arabic digits. */
internal val LibraryEntry.previewText: String
    get() = if (type == ItemType.QURAN) uiDigits(text) else text

/** Whether the entry's title, description or text contains the search [key] (see [ArabicText.searchKey]). */
internal fun LibraryEntry.matches(key: String): Boolean =
    ArabicText.searchKey("$title $description $text").contains(key)

private const val BASMALA = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"
private const val ISTIADHA = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ"

/**
 * Full-screen editor of a library text: title, optional description, optional opening (Quran
 * and dua) and the text itself. A Quran text is not typed in: its surah and ayat are picked, and
 * its text read from the bundled Quran text. [onDelete] adds a delete action (with confirmation,
 * which tells how many program steps and [groups] read the text).
 */
@Composable
fun EntryEditorDialog(
    type: ItemType,
    initial: LibraryEntry?,
    onDismiss: () -> Unit,
    onSave: (LibraryEntry) -> Unit,
    usages: Int = 0,
    groups: Int = 0,
    onDelete: (() -> Unit)? = null,
    /**
     * How many places read the text (program steps and groups): when more than one, the editor says
     * so and offers [onSaveAsNew] — the edits saved as a new text, under a new name, for one step.
     */
    sharedCount: Int = 0,
    onSaveAsNew: ((LibraryEntry) -> Unit)? = null,
    /** Something to know shown at the top (e.g. that other steps read the text too). */
    notice: String? = null,
    /** The save button's label, when not «حفظ» (e.g. «تم» back in the section being edited). */
    saveLabel: String? = null,
    /** A text of the random reminders: a Quran one may start inside its first ayah. */
    reminder: Boolean = initial?.reminder == true,
    /** What a new text's title starts as (what was searched for and not found). */
    newTitle: String = "",
) {
    var savingAsNew by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf(initial?.title ?: newTitle) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var opening by rememberSaveable { mutableStateOf(initial?.opening.orEmpty()) }
    var text by rememberSaveable { mutableStateOf(initial?.text.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.shownCategory?.key.orEmpty()) }
    var showErrors by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val hasOpening = type == ItemType.QURAN || type == ItemType.DUA

    // A Quran text: the surah and the two ayah fields as typed, and the passage they name.
    val isQuran = type == ItemType.QURAN
    val resources = LocalResources.current
    val quranLookup = LocalQuranLookup.current
    val surahs by produceState(emptyList<Surah>(), quranLookup, isQuran) {
        if (isQuran) value = quranLookup?.surahs().orEmpty()
    }
    var sura by rememberSaveable { mutableIntStateOf(initial?.quran?.sura ?: 0) }
    var fromAya by rememberSaveable { mutableStateOf(initial?.quran?.from?.let { uiDigits(it) }.orEmpty()) }
    var toAya by rememberSaveable { mutableStateOf(initial?.quran?.to?.let { uiDigits(it) }.orEmpty()) }
    val ref = if (isQuran) quranRefOf(sura, fromAya, toAya) else null
    var loaded by remember { mutableStateOf<Pair<QuranRef, QuranPassage?>?>(null) }
    LaunchedEffect(ref, quranLookup) {
        if (ref != null && loaded?.first != ref) loaded = ref to quranLookup?.passage(ref)
    }
    val wholePassage = loaded?.takeIf { it.first == ref }?.second
    // A reminder's passage may start at a word of its first ayah (1: all of it); back to all of it
    // when another passage is picked.
    var startWord by rememberSaveable { mutableIntStateOf(initial?.quran?.word ?: 1) }
    LaunchedEffect(sura, fromAya) { if (initial?.quran?.let { it.sura == sura && uiDigits(it.from) == fromAya } != true) startWord = 1 }
    // ...and end at a word of its last (0: all of it), back to all of it when its last ayah changes.
    var endWord by rememberSaveable { mutableIntStateOf(initial?.quran?.end ?: 0) }
    LaunchedEffect(sura, fromAya, toAya) {
        if (initial?.quran?.let { it.sura == sura && uiDigits(it.from) == fromAya && uiDigits(it.to) == toAya } != true) endWord = 0
    }
    val passage = wholePassage?.let { whole ->
        if (!reminder || (startWord <= 1 && endWord <= 0)) whole
        else whole.copy(
            ref = whole.ref.copy(word = startWord, end = endWord),
            ayat = whole.ayat.mapIndexed { i, ayah ->
                val first = if (i == 0) startWord else 1
                val last = if (i == whole.ayat.lastIndex) endWord else 0
                if (first > 1 || last > 0) ayah.copy(text = Quran.wordRange(ayah.text, first, last)) else ayah
            },
        )
    }
    // A Quran text typed in before the Quran text was bundled, kept until a passage is picked.
    val legacyText = isQuran && initial != null && initial.quran == null && sura == 0 && initial.text.isNotBlank()

    // The title and description last filled in from the passage: they follow it until edited.
    var autoTitle by rememberSaveable { mutableStateOf("") }
    var autoDescription by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(surahs) {
        val initialRef = initial?.quran ?: return@LaunchedEffect
        if (autoTitle.isEmpty()) surahs.firstOrNull { it.number == initialRef.sura }?.let { autoTitle = quranTitle(resources, it) }
        if (autoDescription.isEmpty()) autoDescription = quranRangeDescription(resources, initialRef)
    }

    fun pick(newSura: Int, newFrom: String, newTo: String) {
        if (newSura != sura) {
            surahs.firstOrNull { it.number == newSura }?.let { surah ->
                val auto = quranTitle(resources, surah)
                if (title.isBlank() || title == autoTitle) title = auto
                autoTitle = auto
            }
        }
        quranRefOf(newSura, newFrom, newTo)?.let { newRef ->
            val auto = quranRangeDescription(resources, newRef)
            if (description.isBlank() || description == autoDescription) description = auto
            autoDescription = auto
        }
        sura = newSura
        fromAya = newFrom
        toAya = newTo
    }

    // A Quran reminder is titled by its surah and ayat, not by hand.
    val refTitle = if (reminder && isQuran) passage?.ref?.let { r -> surahs.firstOrNull { it.number == r.sura }?.let { quranRefTitle(resources, it.name, r) } } else null
    val titled = reminder && isQuran

    /** The text as edited, or null (with the errors shown) while something is missing. */
    fun edited(): LibraryEntry? {
        val hasText = if (isQuran) passage != null || legacyText else text.isNotBlank()
        val finalTitle = refTitle ?: title
        // A reminder reads a few ayat at most.
        val tooLong = reminder && (passage?.ref?.ayahCount ?: 0) > MAX_REMINDER_AYAT
        if (finalTitle.isBlank() || !hasText || tooLong) {
            showErrors = true
            return null
        }
        return (initial ?: LibraryEntry(type = type, title = "", text = "", reminder = reminder)).copy(
            title = finalTitle.trim(),
            description = if (reminder) "" else description.trim(),
            opening = if (hasOpening) opening.trim() else "",
            text = passage?.text ?: text.trim(),
            quran = passage?.ref,
            category = if (reminder) "" else category,
        )
    }

    fun save() {
        edited()?.let(onSave)
    }

    if (savingAsNew && onSaveAsNew != null) {
        SaveAsNewDialog(
            initialName = stringResource(R.string.section_copy, title.trim()),
            onDismiss = { savingAsNew = false },
            onSave = { name ->
                savingAsNew = false
                edited()?.let { onSaveAsNew(it.copy(id = newId(), title = name)) }
            },
        )
    }

    val dirty = if (initial == null) {
        title.isNotBlank() || description.isNotBlank() || opening.isNotBlank() || text.isNotBlank() || sura != 0 || category.isNotEmpty()
    } else {
        title.trim() != initial.title || description.trim() != initial.description || opening.trim() != initial.opening ||
            (!reminder && category != initial.shownCategory?.key.orEmpty()) ||
            (!isQuran && text.trim() != initial.text) || (isQuran && sura != 0 && passage?.ref?.let { it != initial.quran } ?: (ref != initial.quran?.whole))
    }
    EditorPopup(
        title = {
            EditorPopupTitle(
                title = stringResource(if (initial == null) R.string.new_entry else R.string.edit_entry),
                subtitle = stringResource(type.collectionName),
                subtitleColor = type.colors().accent,
            )
        },
        onDismiss = onDismiss,
        onSave = ::save,
        dirty = dirty,
        accent = type.colors().accent,
        saveLabel = saveLabel ?: stringResource(R.string.save),
        headerActions = {
            if (onDelete != null) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                }
            }
        },
    ) {
                PopupBody {
                    notice?.let { PopupNotice(it) }
                    if (onSaveAsNew != null && sharedCount > 1) {
                        SharedNotice(
                            text = stringResource(R.string.shared_text_notice, uiDigits(sharedCount)),
                            onSaveAsNew = { if (edited() != null) savingAsNew = true },
                        )
                    }
                    // A Quran text starts with its ayat: they fill in the title and description below.
                    if (isQuran) {
                        QuranPassagePicker(
                            surahs = surahs,
                            sura = sura,
                            from = fromAya,
                            to = toAya,
                            onPick = ::pick,
                            passage = if (reminder) wholePassage else passage,
                            loading = ref != null && loaded?.first != ref,
                            showErrors = showErrors && !legacyText,
                            // A reminder: its start picked in the text itself.
                            preview = if (reminder) ({ whole ->
                                StartWordPassage(whole, startWord, endWord, onStart = { startWord = it }, onEnd = { endWord = it })
                            }) else null,
                            maxAyat = if (reminder) MAX_REMINDER_AYAT else null,
                        )
                    }
                    if (!titled) CompactTextField(
                        value = title,
                        onValueChange = { title = it },
                        trailingIcon = clearButton(title) { title = "" },
                        label = { Text(stringResource(R.string.entry_title)) },
                        isError = showErrors && title.isBlank(),
                        supportingText = if (showErrors && title.isBlank()) {
                            { Text(stringResource(R.string.entry_title_error)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // A reminder shows its ayat alone: no description.
                    if (!reminder) CompactTextField(
                        value = description,
                        onValueChange = { description = it },
                        trailingIcon = clearButton(description) { description = "" },
                        label = { Text(stringResource(R.string.entry_description)) },
                        placeholder = { Text(stringResource(R.string.entry_description_hint)) },
                        minLines = 1,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (hasOpening) {
                        CompactTextField(
                            value = opening,
                            onValueChange = { opening = it },
                            trailingIcon = clearButton(opening) { opening = "" },
                            label = { Text(stringResource(R.string.item_opening)) },
                            supportingText = if (opening.isBlank() && ref?.opensWithBasmala == true) {
                                { Text(stringResource(R.string.quran_basmala_auto)) }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = opening == BASMALA,
                                onClick = { opening = if (opening == BASMALA) "" else BASMALA },
                                label = { Text(stringResource(R.string.opening_basmala)) },
                            )
                            FilterChip(
                                selected = opening == ISTIADHA,
                                onClick = { opening = if (opening == ISTIADHA) "" else ISTIADHA },
                                label = { Text(stringResource(R.string.opening_istiadha)) },
                            )
                        }
                    }
                    if (!isQuran || legacyText) {
                        CompactTextField(
                            value = text,
                            onValueChange = { text = it },
                            trailingIcon = clearButton(text) { text = "" },
                            label = { Text(stringResource(R.string.entry_text)) },
                            readOnly = legacyText,
                            isError = !isQuran && showErrors && text.isBlank(),
                            supportingText = when {
                                legacyText -> {
                                    { Text(stringResource(R.string.quran_legacy_text)) }
                                }
                                showErrors && text.isBlank() -> {
                                    { Text(stringResource(R.string.entry_text_error)) }
                                }
                                else -> null
                            },
                            textStyle = (if (isQuran) ReadingStyles.quran(0.85f) else ReadingStyles.dua(0.9f))
                                .copy(textAlign = TextAlign.Start, color = MaterialTheme.colorScheme.onSurface),
                            minLines = 3,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (!reminder) CategoryPicker(type, category) { category = it }
                }
    }

    if (confirmDelete && onDelete != null && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, null) },
            text = {
                val message = if (usages > 0) {
                    stringResource(R.string.delete_entry_used_message, initial.title, uiDigits(usages))
                } else {
                    stringResource(R.string.delete_entry_message, initial.title)
                }
                val groupsNote = if (groups > 0) {
                    " " + stringResource(R.string.delete_entry_groups_note, uiDigits(groups))
                } else ""
                Text(message + groupsNote)
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** What the text is about, one of its collection's categories or none: tapped again, it is taken off. */
@Composable
private fun CategoryPicker(type: ItemType, picked: String, onPick: (String) -> Unit) {
    Column {
        Text(
            stringResource(R.string.category_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryCategory.of(type).forEach { category ->
                FilterChip(
                    selected = picked == category.key,
                    onClick = { onPick(if (picked == category.key) "" else category.key) },
                    label = { Text(stringResource(category.label)) },
                )
            }
        }
    }
}

/** A category's name, on its chip and over its items; those of none are «other». */
internal val LibraryCategory?.label: Int
    get() = when (this) {
        LibraryCategory.TASBIH -> R.string.category_tasbih
        LibraryCategory.HAMD -> R.string.category_hamd
        LibraryCategory.TAHLIL -> R.string.category_tahlil
        LibraryCategory.ISTIGHFAR -> R.string.category_istighfar
        LibraryCategory.SALAWAT -> R.string.category_salawat
        LibraryCategory.CONTENTMENT -> R.string.category_contentment
        LibraryCategory.REPENTANCE -> R.string.category_repentance
        LibraryCategory.PRAISE -> R.string.category_praise
        LibraryCategory.DAY_AND_NIGHT -> R.string.category_day_and_night
        LibraryCategory.REFUGE -> R.string.category_refuge
        LibraryCategory.ASKING -> R.string.category_asking
        LibraryCategory.SLEEP -> R.string.category_sleep
        LibraryCategory.QURAN_PROTECTION -> R.string.category_quran_protection
        LibraryCategory.QURAN_SLEEP -> R.string.category_quran_sleep
        LibraryCategory.QURAN_DUA -> R.string.category_quran_dua
        null -> R.string.category_none
    }

/**
 * Said at the top of an editor when what is edited is read in more than one place: the edits will
 * show in all of them, or can be saved as a new copy for this step only.
 */
@Composable
private fun SharedNotice(text: String, onSaveAsNew: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = scheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Info, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer)
            }
            TextButton(onClick = onSaveAsNew, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.save_as_new))
            }
        }
    }
}

/** Asks the name of the new copy (prefilled with "<title> (نسخة)") before saving it. */
@Composable
private fun SaveAsNewDialog(initialName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_as_new_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.save_as_new_message), style = MaterialTheme.typography.bodyMedium)
                CompactTextField(
                    value = name,
                    onValueChange = { name = it },
                    trailingIcon = clearButton(name) { name = "" },
                    label = { Text(stringResource(R.string.save_as_new_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ------------------------------------------------------------------------------ Groups

/** Accent of a collection on a light surface. */
@Composable
internal fun ItemType.surfaceAccent(): Color = colors().accent

/** The heart on a library card: filled once the text or group is a favourite. */
@Composable
private fun FavouriteButton(favourite: Boolean, accent: Color, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
        Icon(
            imageVector = if (favourite) FavouriteFilledIcon else FavouriteIcon,
            contentDescription = stringResource(if (favourite) R.string.favourite_remove else R.string.favourite_add),
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** A library group's menu: edit it, or make a copy of it. */
@Composable
private fun GroupCardMenu(onEdit: (() -> Unit)?, onDuplicate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (onEdit != null) DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_group)) },
                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                onClick = { open = false; onEdit() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate)) },
                leadingIcon = { Icon(Icons.Filled.Add, null) },
                onClick = { open = false; onDuplicate() },
            )
        }
    }
}

/** Keeps a group's texts across recreation, as "count:entryId" strings. */
private val GroupItemsSaver = listSaver<List<GroupItem>, String>(
    save = { items -> items.map { "${it.count}:${it.entryId}" } },
    restore = { saved ->
        saved.map { GroupItem(entryId = it.substringAfter(':'), count = it.substringBefore(':').toInt()) }
    },
)

/**
 * Full-screen editor of a group: title, optional description and its texts in reading order, each
 * with its repeat count. Texts are picked from the collection, or written here (which adds them to
 * the library too). [onDelete] adds a delete action (with confirmation, which tells how many
 * program steps read the group).
 */
@Composable
fun GroupEditorDialog(
    type: ItemType,
    initial: LibraryGroup?,
    library: Library,
    onDismiss: () -> Unit,
    onSave: (LibraryGroup) -> Unit,
    onSaveEntry: (LibraryEntry) -> Unit,
    usages: Int = 0,
    onDelete: (() -> Unit)? = null,
    /** As in [EntryEditorDialog]: how many places read the group, and saving the edits as a new group. */
    sharedCount: Int = 0,
    onSaveAsNew: ((LibraryGroup) -> Unit)? = null,
    /** As in [EntryEditorDialog]: something to know at the top, and the save button's label. */
    notice: String? = null,
    saveLabel: String? = null,
    /** Only the group's own settings (title, description, texts required): its texts are edited elsewhere. */
    detailsOnly: Boolean = false,
) {
    var savingAsNew by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var items by rememberSaveable(stateSaver = GroupItemsSaver) { mutableStateOf(initial?.items.orEmpty()) }
    // All the texts required (0), or a minimum the reader chooses them to.
    var required by rememberSaveable { mutableIntStateOf(initial?.required ?: 0) }
    var query by rememberSaveable { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var writingEntry by remember { mutableStateOf(false) }
    val accent = type.surfaceAccent()
    val available = library.ofType(type).filter { entry -> items.none { it.entryId == entry.id } }
    val key = ArabicText.searchKey(query)
    val shown = if (key.isEmpty()) available else available.filter { it.matches(key) }

    /** The group as edited, or null (with the errors shown) while something is missing. */
    fun edited(): LibraryGroup? {
        if (title.isBlank() || items.isEmpty()) {
            showErrors = true
            return null
        }
        return (initial ?: LibraryGroup(type = type, title = "")).copy(
            title = title.trim(),
            description = description.trim(),
            items = items,
            required = required.takeIf { it in 1 until items.size } ?: 0,
        )
    }

    fun save() {
        edited()?.let(onSave)
    }

    if (savingAsNew && onSaveAsNew != null) {
        SaveAsNewDialog(
            initialName = stringResource(R.string.section_copy, title.trim()),
            onDismiss = { savingAsNew = false },
            onSave = { name ->
                savingAsNew = false
                edited()?.let { onSaveAsNew(it.copy(id = newId(), title = name)) }
            },
        )
    }

    val dirty = if (initial == null) {
        title.isNotBlank() || description.isNotBlank() || items.isNotEmpty()
    } else {
        title.trim() != initial.title || description.trim() != initial.description || items != initial.items ||
            (required.takeIf { it in 1 until items.size } ?: 0) != initial.required
    }
    EditorPopup(
        title = {
            EditorPopupTitle(
                title = stringResource(if (initial == null) R.string.new_group else R.string.edit_group),
                subtitle = stringResource(type.collectionName),
                subtitleColor = accent,
            )
        },
        onDismiss = onDismiss,
        onSave = ::save,
        dirty = dirty,
        accent = accent,
        saveLabel = saveLabel ?: stringResource(R.string.save),
        headerActions = {
            if (onDelete != null) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                }
            }
        },
    ) {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    notice?.let { text -> item(key = "notice") { PopupNotice(text) } }
                    if (onSaveAsNew != null && sharedCount > 1) {
                        item(key = "shared") {
                            SharedNotice(
                                text = stringResource(R.string.shared_group_notice, uiDigits(sharedCount)),
                                onSaveAsNew = { if (edited() != null) savingAsNew = true },
                            )
                        }
                    }
                    item(key = "title") {
                        CompactTextField(
                            value = title,
                            onValueChange = { title = it },
                            trailingIcon = clearButton(title) { title = "" },
                            label = { Text(stringResource(R.string.group_title)) },
                            isError = showErrors && title.isBlank(),
                            supportingText = if (showErrors && title.isBlank()) {
                                { Text(stringResource(R.string.group_title_error)) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "description") {
                        CompactTextField(
                            value = description,
                            onValueChange = { description = it },
                            trailingIcon = clearButton(description) { description = "" },
                            label = { Text(stringResource(R.string.entry_description)) },
                            placeholder = { Text(stringResource(R.string.entry_description_hint)) },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "required") {
                        RequiredEditor(required = required, size = items.size, accent = accent, onChange = { required = it })
                    }
                    if (!detailsOnly) item(key = "items") {
                        val missing = showErrors && items.isEmpty()
                        Column(Modifier.padding(top = 6.dp)) {
                            Text(
                                text = stringResource(R.string.group_items) + " (" + uiDigits(items.size) + ")",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (missing) MaterialTheme.colorScheme.error else Color.Unspecified,
                            )
                            if (items.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.group_items_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (!detailsOnly) itemsIndexed(items, key = { _, item -> "item:" + item.entryId }) { index, item ->
                        GroupItemRow(
                            number = index + 1,
                            entry = library.entry(item.entryId),
                            type = type,
                            count = item.count,
                            canMoveUp = index > 0,
                            canMoveDown = index < items.lastIndex,
                            onCountChange = { count ->
                                items = items.map { if (it.entryId == item.entryId) it.copy(count = count) else it }
                            },
                            onMove = { delta -> items = items.moved(index, delta) },
                            onRemove = { items = items.filterNot { it.entryId == item.entryId } },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (!detailsOnly) item(key = "add") {
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.group_add_items),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { writingEntry = true }) {
                                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.add_entry))
                            }
                        }
                    }
                    if (available.size > 4 && !detailsOnly) {
                        item(key = "search") { SearchField(query, onQueryChange = { query = it }) }
                    }
                    if (available.isEmpty() && !detailsOnly) {
                        item(key = "all_added") {
                            Text(
                                text = stringResource(R.string.group_all_added),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!detailsOnly) items(shown, key = { "available:" + it.id }) { entry ->
                        AvailableEntryRow(
                            entry = entry,
                            accent = accent,
                            onAdd = { items = items + GroupItem(entry.id); showErrors = false },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
    }

    if (writingEntry) {
        EntryEditorDialog(
            type = type,
            initial = null,
            onDismiss = { writingEntry = false },
            onSave = { entry ->
                onSaveEntry(entry)
                items = items + GroupItem(entry.id)
                showErrors = false
                writingEntry = false
            },
            saveLabel = saveLabel,
        )
    }

    if (confirmDelete && onDelete != null && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, null) },
            text = {
                Text(
                    if (usages > 0) stringResource(R.string.delete_group_used_message, initial.title, uiDigits(usages))
                    else stringResource(R.string.delete_group_message, initial.title)
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * How many of the group's texts are required: all of them, or a custom minimum (1 up to one less
 * than the texts), the reader choosing which.
 */
@Composable
private fun RequiredEditor(required: Int, size: Int, accent: Color, onChange: (Int) -> Unit) {
    // A minimum needs at least two texts; one at or over the texts' number is "all".
    val custom = required in 1 until size
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.choose_title), style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !custom,
                onClick = { onChange(0) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            ) { Text(stringResource(R.string.required_all)) }
            SegmentedButton(
                selected = custom,
                enabled = size > 1,
                onClick = { if (!custom) onChange((size - 1).coerceAtLeast(1)) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            ) { Text(stringResource(R.string.required_custom)) }
        }
        if (custom) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton("−", stringResource(R.string.decrease), enabled = required > 1) { onChange(required - 1) }
                Text(
                    text = stringResource(R.string.choose_of, uiDigits(required), uiDigits(size)),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                StepButton("+", stringResource(R.string.increase), enabled = required < size - 1) { onChange(required + 1) }
            }
        }
        Text(
            text = when {
                size < 2 -> stringResource(R.string.required_needs_two)
                custom -> stringResource(R.string.required_custom_hint, uiDigits(required))
                else -> stringResource(R.string.choose_all, uiDigits(size))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(symbol, fontSize = 22.sp)
    }
}

/** A text of the group being edited: its place, title, repeat count and a menu to move or remove it. */
@Composable
private fun GroupItemRow(
    number: Int,
    entry: LibraryEntry?,
    type: ItemType,
    count: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onCountChange: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = type.colors()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = uiDigits(number),
                style = MaterialTheme.typography.titleSmall,
                color = type.surfaceAccent(),
                modifier = Modifier.width(28.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry?.title ?: stringResource(R.string.untitled),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry != null) {
                    Text(
                        text = entry.previewText,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CountButton(count, type.surfaceAccent(), onCountChange)
            GroupItemMenu(canMoveUp, canMoveDown, onMove, onRemove)
        }
    }
}


/** The repeat count of a text of the group; opens a menu to step it or pick a usual count. */
@Composable
private fun CountButton(count: Int, accent: Color, onCountChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        // Plainly editable: the count in an outlined pill, with the arrow of a menu.
        OutlinedButton(
            onClick = { open = true },
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
            contentPadding = PaddingValues(start = 12.dp, end = 6.dp),
            modifier = Modifier.height(36.dp),
        ) {
            Text("×" + uiDigits(count), color = accent, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.ArrowDropDown, stringResource(R.string.repetitions), tint = accent, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val decrease = stringResource(R.string.decrease)
            val increase = stringResource(R.string.increase)
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onCountChange((count - 1).coerceAtLeast(1)) },
                    enabled = count > 1,
                    modifier = Modifier.semantics { contentDescription = decrease },
                ) { Text("−", fontSize = 20.sp) }
                Text(
                    text = uiDigits(count),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 40.dp),
                )
                TextButton(
                    onClick = { onCountChange((count + 1).coerceAtMost(ProgramJson.MAX_COUNT)) },
                    modifier = Modifier.semantics { contentDescription = increase },
                ) { Text("+", fontSize = 20.sp) }
            }
            HorizontalDivider()
            CountPresets.forEach { preset ->
                DropdownMenuItem(
                    text = { Text("×" + uiDigits(preset)) },
                    trailingIcon = if (preset == count) {
                        { Icon(Icons.Filled.Check, null, tint = accent) }
                    } else null,
                    onClick = { onCountChange(preset); open = false },
                )
            }
        }
    }
}

@Composable
private fun GroupItemMenu(canMoveUp: Boolean, canMoveDown: Boolean, onMove: (Int) -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (canMoveUp) DropdownMenuItem(
                text = { Text(stringResource(R.string.move_up)) },
                leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, null) },
                onClick = { open = false; onMove(-1) },
            )
            if (canMoveDown) DropdownMenuItem(
                text = { Text(stringResource(R.string.move_down)) },
                leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) },
                onClick = { open = false; onMove(1) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_from_group), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Filled.Close, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onRemove() },
            )
        }
    }
}

/** A text of the collection that is not in the group yet: tapping it adds it at the end. */
@Composable
internal fun AvailableEntryRow(entry: LibraryEntry, accent: Color, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onAdd,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = entry.previewText,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_to_group), tint = accent)
        }
    }
}

private fun <T> List<T>.moved(index: Int, delta: Int): List<T> {
    val target = index + delta
    if (index !in indices || target !in indices) return this
    return toMutableList().also { it.add(target, it.removeAt(index)) }
}

/**
 * The library tab's toolbar while texts or groups are picked to share: closing the selection, how
 * many are picked, picking all those shown, and sharing them as one Dhikra file.
 */
@Composable
internal fun SelectionBar(
    count: Int,
    accent: Color,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.cancel), tint = accent) }
            Text(
                stringResource(R.string.library_selected, uiDigits(count)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSelectAll) { Text(stringResource(R.string.library_select_all), color = accent) }
            IconButton(onClick = onShare) { Icon(Icons.Outlined.Share, stringResource(R.string.action_share), tint = accent) }
        }
    }
}

/** A dot in the collection's colour: the text (or group) is read by a program. */
@Composable
private fun InProgramDot(accent: Color) {
    val label = stringResource(R.string.entry_in_program)
    Box(
        Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(accent)
            .semantics { contentDescription = label },
    )
}

/**
 * A text or group of the library ([ref], a [Favourites] reference) as a card, as a section shows its
 * steps: its collection's panel, title and first words (a group on its stacked sheets, with how many
 * texts), a dot when the program reads it; at its end the heart, and a group's menu ([onDuplicate]).
 */
@Composable
internal fun LibraryCard(
    ref: String,
    library: Library,
    favourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inProgram: Boolean = false,
    /** While selecting: whether it is picked (null when not selecting). */
    selected: Boolean? = null,
    /** A long press: starts selecting with it. */
    onLongClick: (() -> Unit)? = null,
    /** A group's editor; null for the app's own, only copied. */
    onEdit: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    surahNames: Map<Int, String> = emptyMap(),
) {
    val id = ref.substringAfter(':')
    val group = if (ref.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    val type = group?.type ?: entry?.type ?: return
    val accent = type.colors().accent
    val step = remember(ref, library) {
        ProgramItem(id = ref, type = type, entryId = if (group == null) id else "", groupId = if (group != null) id else "").resolvedWith(library)
    } ?: return
    EditStepCard(
        item = if (entry != null) step.copy(title = shownTitle(entry, surahNames)) else step,
        missing = false,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        label = entry?.let {
            listOf(it.description, it.previewText).filter(String::isNotBlank).joinToString(" · ").replace('\n', ' ').take(160)
        },
        marks = {
            if (inProgram) {
                InProgramDot(accent)
                Spacer(Modifier.width(6.dp))
            }
        },
    ) {
        // While selecting, the card is only picked or not.
        if (selected != null) Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(horizontal = 14.dp))
        else {
            FavouriteButton(favourite, accent, onToggleFavourite)
            if (onDuplicate != null) GroupCardMenu(onEdit = onEdit, onDuplicate = onDuplicate)
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** The surahs' names by number, from the bundled Quran text (empty until read). */
@Composable
internal fun rememberSurahNames(): Map<Int, String> {
    val lookup = LocalQuranLookup.current
    val names by produceState(emptyMap<Int, String>(), lookup) {
        value = lookup?.surahs().orEmpty().associate { it.number to it.name }
    }
    return names
}

/** A Quran passage's title by its surah and ayat: «سورة البقرة (٢٥٧)». */
internal fun quranRefTitle(resources: android.content.res.Resources, name: String, ref: QuranRef): String {
    val ayat = if (ref.from == ref.to) uiDigits(ref.from) else uiDigits("${ref.from} - ${ref.to}")
    return resources.getString(R.string.inspiration_quran_title, name, ayat)
}

/**
 * The title a text is shown by: a Quran reminder's is its surah and ayat ([quranRefTitle]),
 * whatever was typed; any other text's own.
 */
@Composable
internal fun shownTitle(entry: LibraryEntry, surahNames: Map<Int, String>): String {
    val ref = entry.quran?.takeIf { entry.reminder && entry.type == ItemType.QURAN } ?: return entry.title
    val name = surahNames[ref.sura] ?: return entry.title
    return quranRefTitle(LocalResources.current, name, ref)
}

/** The reminders' colour: the gold of what is done, as their bell. */
@Composable
internal fun remindersAccent(): Color = LocalDhikraPalette.current.done
