package io.github.arcm111.dhikra.ui.library

import androidx.compose.ui.semantics.heading
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.role
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.components.PopupLabel
import io.github.arcm111.dhikra.data.Quran
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.combinedClickable
import io.github.arcm111.dhikra.ui.formatClock
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Notifications
import io.github.arcm111.dhikra.reminder.InspirationReminders
import io.github.arcm111.dhikra.data.readsGroup
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import io.github.arcm111.dhikra.ui.components.slice
import io.github.arcm111.dhikra.ui.components.panelSlice
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.ArrowDropDown
import io.github.arcm111.dhikra.ui.home.label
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.GroupItem
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramJson
import io.github.arcm111.dhikra.data.QuranPassage
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.data.groupUsages
import io.github.arcm111.dhikra.data.reads
import io.github.arcm111.dhikra.data.usages
import io.github.arcm111.dhikra.ui.components.DhikraHeader
import io.github.arcm111.dhikra.ui.components.BeadsIcon
import io.github.arcm111.dhikra.ui.components.MosqueIcon
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.ReminderSoundDialog
import io.github.arcm111.dhikra.ui.components.reminderSoundLabel
import io.github.arcm111.dhikra.ui.components.HeaderTab
import io.github.arcm111.dhikra.ui.components.Pill
import io.github.arcm111.dhikra.ui.components.QuranIcon
import io.github.arcm111.dhikra.ui.components.StarOrnamentIcon
import io.github.arcm111.dhikra.ui.components.headerAppBarColors
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.GroupBadge
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.uiDigits
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.ui.components.FavouriteIcon
import io.github.arcm111.dhikra.ui.components.FavouriteFilledIcon
import androidx.compose.material.icons.outlined.Info
import io.github.arcm111.dhikra.data.newId
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import io.github.arcm111.dhikra.ui.components.clearButton
import io.github.arcm111.dhikra.ui.components.DialogSystemBarIcons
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

/**
 * The library's four collections, each with how many texts and groups it holds: the library tab of
 * the day view (and [LibraryScreen]).
 */
fun LazyListScope.libraryCollections(
    library: Library,
    onOpenCollection: (ItemType) -> Unit,
    modifier: Modifier = Modifier,
    /** The line saying what the library is for (left out where a heading already says it). */
    showHint: Boolean = true,
) {
    if (showHint) item {
        Text(
            text = stringResource(R.string.library_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        )
    }
    item {
        SettingsGroup(modifier) {
            ItemType.CONTENT.forEachIndexed { index, type ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val colors = type.colors()
                SettingsRow(
                    title = stringResource(type.collectionName),
                    subtitle = stringResource(
                        R.string.collection_counts,
                        uiDigits(library.ofType(type).size),
                        uiDigits(library.groupsOfType(type).size),
                    ),
                    leading = {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(
                                colors.accent.copy(alpha = 0.13f)
                            ),
                            contentAlignment = Alignment.Center,
                        ) { Icon(type.icon, null, tint = colors.accent, modifier = Modifier.size(22.dp)) }
                    },
                    chevron = true,
                    onClick = { onOpenCollection(type) },
                )
            }
        }
    }
}

/** The library on a screen of its own: its four collections and how many texts each holds. */
@Composable
fun LibraryScreen(library: Library, onBack: () -> Unit, onOpenCollection: (ItemType) -> Unit) {
    Scaffold(
        topBar = { ScreenHeader(stringResource(R.string.library), onBack) },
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
            libraryCollections(library, onOpenCollection)
        }
    }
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
    /** Opens the prayer times (the city, how they are calculated, their alerts). */
    onOpenPrayerTimes: () -> Unit = {},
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
                    CategoryCard(SettingsPage.Prayer, stringResource(R.string.settings_prayer_summary), onClick = onOpenPrayerTimes)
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

/** Index of the tab showing the groups of a collection (the first one shows its single texts). */
const val GROUPS_TAB = 1

/**
 * One library collection, in two tabs: its single texts, and its groups of texts (read one after
 * the other). Both are searchable, with add / edit / delete.
 */
@Composable
fun CollectionScreen(
    type: ItemType,
    library: Library,
    /** All the user's programs: a text is "in the program" when one of them reads it. */
    programs: List<Program>,
    onBack: () -> Unit,
    onSave: (LibraryEntry) -> Unit,
    onDelete: (String) -> Unit,
    onSaveGroup: (LibraryGroup) -> Unit,
    onDeleteGroup: (String) -> Unit,
    initialTab: Int = 0,
    /** Saves a copy of a group (the copy, the original's id), placed right after the original. */
    onSaveGroupCopy: (LibraryGroup, String) -> Unit = { copy, _ -> onSaveGroup(copy) },
    /** The favourites ([Favourites] references), and marking or unmarking one. */
    favourites: List<String> = emptyList(),
    onToggleFavourite: (String) -> Unit = {},
    /** Opens a text or group ([Favourites] reference) full screen, to read. */
    onOpenItem: (String) -> Unit = {},
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }

    var query by rememberSaveable { mutableStateOf("") }
    val resources = LocalResources.current
    var editing by remember { mutableStateOf<LibraryEntry?>(null) }
    var editingGroup by remember { mutableStateOf<LibraryGroup?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val groupsTab = tab == GROUPS_TAB
    val entries = library.ofType(type)
    val groups = library.groupsOfType(type)
    val key = ArabicText.searchKey(query)
    val shownEntries = remember(entries, key) { if (key.isEmpty()) entries else entries.filter { it.matches(key) } }
    val shownGroups = remember(groups, library, key) {
        if (key.isEmpty()) groups
        else groups.filter { group ->
            ArabicText.searchKey(group.title + " " + group.description).contains(key) ||
                group.items.any { library.entry(it.entryId)?.matches(key) == true }
        }
    }

    Scaffold(
        topBar = {
            ScreenHeader(stringResource(type.collectionName), onBack) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CollectionTab(R.string.library_tab_singles, entries.size, selected = !groupsTab) { tab = 0 }
                    CollectionTab(R.string.library_tab_groups, groups.size, selected = groupsTab) { tab = GROUPS_TAB }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { adding = true },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(if (groupsTab) R.string.add_group else R.string.add_entry)) },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (type == ItemType.QURAN) {
                item(key = "source") { QuranSourceNote() }
            }
            if (entries.isNotEmpty() || groups.isNotEmpty()) {
                item(key = "search") { SearchField(query, onQueryChange = { query = it }) }
            }
            if (groupsTab) {
                if (shownGroups.isEmpty()) {
                    item(key = "empty") { EmptyText(if (groups.isEmpty()) R.string.groups_empty else R.string.no_results) }
                }
                items(shownGroups, key = { "group:" + it.id }) { group ->
                    GroupEntryCard(
                        group = group,
                        library = library,
                        inProgram = programs.readsGroup(group.id, library),
                        onClick = { onOpenItem(Favourites.group(group.id)) },
                        favourite = Favourites.group(group.id) in favourites,
                        onToggleFavourite = { onToggleFavourite(Favourites.group(group.id)) },
                        onDuplicate = {
                            // The copy is saved at once, right after the original, and opened to rename it.
                            library.duplicateGroup(group.id) { resources.getString(R.string.section_copy, it) }?.let { (_, copy) ->
                                onSaveGroupCopy(copy, group.id)
                                editingGroup = copy
                            }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            } else {
                if (shownEntries.isEmpty()) {
                    item(key = "empty") { EmptyText(if (entries.isEmpty()) R.string.collection_empty else R.string.no_results) }
                }
                items(shownEntries, key = { "entry:" + it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        inProgram = programs.reads(entry.id, library),
                        onClick = { onOpenItem(Favourites.entry(entry.id)) },
                        favourite = Favourites.entry(entry.id) in favourites,
                        onToggleFavourite = { onToggleFavourite(Favourites.entry(entry.id)) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    if (adding) {
        if (groupsTab) {
            GroupEditorDialog(
                type = type,
                initial = null,
                library = library,
                onDismiss = { adding = false },
                onSave = { onSaveGroup(it); adding = false },
                onSaveEntry = onSave,
            )
        } else {
            EntryEditorDialog(
                type = type,
                initial = null,
                onDismiss = { adding = false },
                onSave = { onSave(it); adding = false },
            )
        }
    }
    editing?.let { entry ->
        EntryEditorDialog(
            type = type,
            initial = entry,
            usages = programs.usages(entry.id),
            groups = library.groupsWith(entry.id).size,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(entry.id); editing = null },
        )
    }
    editingGroup?.let { group ->
        GroupEditorDialog(
            type = type,
            initial = group,
            library = library,
            usages = programs.groupUsages(group.id),
            onDismiss = { editingGroup = null },
            onSave = { onSaveGroup(it); editingGroup = null },
            onSaveEntry = onSave,
            onDelete = { onDeleteGroup(group.id); editingGroup = null },
        )
    }
}

/** A tab of a collection: its name and how many items it holds. */
@Composable
private fun CollectionTab(label: Int, count: Int, selected: Boolean, onClick: () -> Unit) {
    // On the page: filled in green when chosen, outlined otherwise.
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surfaceContainerLowest,
        contentColor = if (selected) scheme.onPrimary else scheme.primary,
        border = if (selected) null else BorderStroke(1.dp, scheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.semantics { role = Role.Tab },
    ) {
        Row(Modifier.height(40.dp).padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text(uiDigits(count), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    CompactTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.search)) },
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Filled.Close, stringResource(R.string.close)) } }
        } else null,
        singleLine = true,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun EmptyText(text: Int) {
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

/** A library text, tinted with its collection's colors (the Quran on its dark green). */
@Composable
fun EntryCard(
    entry: LibraryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inProgram: Boolean = false,
    selected: Boolean = false,
    /** Adds the favourite heart: filled when [favourite], tapping it marks or unmarks the text. */
    onToggleFavourite: (() -> Unit)? = null,
    favourite: Boolean = false,
) {
    val colors = entry.type.colors()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        border = when {
            selected -> androidx.compose.foundation.BorderStroke(2.dp, colors.accent)
            colors.border.alpha > 0f -> androidx.compose.foundation.BorderStroke(1.dp, colors.border)
            else -> null
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (entry.type == ItemType.QURAN) colors.accent else colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (inProgram) {
                    io.github.arcm111.dhikra.ui.components.Pill(stringResource(R.string.entry_in_program), colors.accent)
                }
                onToggleFavourite?.let { FavouriteButton(favourite, colors.accent, it) }
            }
            if (entry.description.isNotBlank()) {
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.ink.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = entry.previewText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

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
        if (finalTitle.isBlank() || !hasText) {
            showErrors = true
            return null
        }
        return (initial ?: LibraryEntry(type = type, title = "", text = "", reminder = reminder)).copy(
            title = finalTitle.trim(),
            description = description.trim(),
            opening = if (hasOpening) opening.trim() else "",
            text = passage?.text ?: text.trim(),
            quran = passage?.ref,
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
        title.isNotBlank() || description.isNotBlank() || opening.isNotBlank() || text.isNotBlank() || sura != 0
    } else {
        title.trim() != initial.title || description.trim() != initial.description || opening.trim() != initial.opening ||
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
                    CompactTextField(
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

/** A group of the library: its badge, title, description and the titles of its texts in order. */
@Composable
fun GroupEntryCard(
    group: LibraryGroup,
    library: Library,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inProgram: Boolean = false,
    selected: Boolean = false,
    /** Adds a menu to the card with «تعديل» ([onClick]) and «تكرار» (this). */
    onDuplicate: (() -> Unit)? = null,
    /** Adds the favourite heart: filled when [favourite], tapping it marks or unmarks the group. */
    onToggleFavourite: (() -> Unit)? = null,
    favourite: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = group.type.surfaceAccent()
    val border = group.type.colors().border
    val titles = group.items.mapNotNull { item ->
        library.entry(item.entryId)?.let { entry ->
            if (item.count > 1) entry.title + " " + stringResource(R.string.times_count, uiDigits(item.count))
            else entry.title
        }
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
            GroupBadge(group.type, group.items.size, modifier = Modifier.padding(top = 2.dp), size = 40.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (inProgram) Pill(stringResource(R.string.entry_in_program), accent)
                    onToggleFavourite?.let { FavouriteButton(favourite, accent, it) }
                    if (onDuplicate != null) GroupCardMenu(onEdit = onClick, onDuplicate = onDuplicate)
                }
                Text(
                    text = listOf(
                        stringResource(R.string.group_texts_count, uiDigits(titles.size)),
                        if (group.isChoice) {
                            stringResource(R.string.group_required_short, uiDigits(group.required))
                        } else "",
                        group.description,
                    ).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = titles.joinToString(stringResource(R.string.list_separator)),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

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
private fun GroupCardMenu(onEdit: () -> Unit, onDuplicate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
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

// ------------------------------------------------------------------------------ Library tab

/**
 * The library tab of the day view, compact: one toolbar row (the collection, its texts or groups,
 * search behind an icon, adding), then its texts as slim rows in one framed panel — as the day's
 * prayer panels — and the collections switched in a bar at the bottom.
 */
@Composable
fun LibraryTab(
    library: Library,
    programs: List<Program>,
    favourites: List<String>,
    onSave: (LibraryEntry) -> Unit,
    onDelete: (String) -> Unit,
    onSaveGroup: (LibraryGroup) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onSaveGroupCopy: (LibraryGroup, String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    contentPadding: PaddingValues,
    /** The room the system bars take at the bottom (the collections' bar sits above it). */
    bottomInset: androidx.compose.ui.unit.Dp,
    /** Opens a text or group ([Favourites] reference) full screen, to read. */
    onOpenItem: (String) -> Unit = {},
    /** Shares texts or groups ([Favourites] references, of one collection) as one Dhikra file. */
    onShareItems: (List<String>) -> Unit = {},
) {
    var typeKey by rememberSaveable { mutableStateOf(ItemType.QURAN.key) }
    // The random reminders, a place of their own in the bar (their texts kept apart from the collections).
    val remindersShown = typeKey == REMINDERS_KEY
    var addingReminder by rememberSaveable { mutableStateOf(false) }
    var newReminderType by rememberSaveable { mutableStateOf<String?>(null) }
    // The texts or groups picked to share ([Favourites] references), in the order picked; empty when not selecting.
    var picked by rememberSaveable { mutableStateOf(listOf<String>()) }
    val selecting = picked.isNotEmpty()
    androidx.activity.compose.BackHandler(enabled = selecting) { picked = emptyList() }
    fun toggle(ref: String) { picked = if (ref in picked) picked - ref else picked + ref }
    val type = if (remindersShown) ItemType.DUA else ItemType.fromKey(typeKey)
    val accent = if (remindersShown) remindersAccent() else type.colors().accent
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LibraryEntry?>(null) }
    var editingGroup by remember { mutableStateOf<LibraryGroup?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val resources = LocalResources.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val surahNames = rememberSurahNames()
    val groupsTab = tab == GROUPS_TAB && !remindersShown
    val entries = if (remindersShown) library.reminders else library.ofType(type)
    val groups = if (remindersShown) emptyList() else library.groupsOfType(type)
    val key = ArabicText.searchKey(query)
    val shownEntries = remember(entries, key) { if (key.isEmpty()) entries else entries.filter { it.matches(key) } }
    val shownGroups = remember(groups, library, key) {
        if (key.isEmpty()) groups
        else groups.filter { group ->
            ArabicText.searchKey(group.title + " " + group.description).contains(key) ||
                group.items.any { library.entry(it.entryId)?.matches(key) == true }
        }
    }
    val start = contentPadding.calculateStartPadding(layoutDirection) + 8.dp
    val end = contentPadding.calculateEndPadding(layoutDirection)
    fun toTop() = scope.launch { listState.scrollToItem(0) }
    val searchOpen = searching || query.isNotEmpty()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(
                    start = start,
                    end = end,
                    top = contentPadding.calculateTopPadding(),
                    // Above the collections' bar.
                    bottom = bottomInset + 80.dp,
                )
        ) {
            if (selecting) SelectionBar(
                count = picked.size,
                accent = accent,
                onClose = { picked = emptyList() },
                onSelectAll = {
                    picked = if (groupsTab) shownGroups.map { Favourites.group(it.id) } else shownEntries.map { Favourites.entry(it.id) }
                },
                onShare = { onShareItems(picked); picked = emptyList() },
                modifier = Modifier.padding(bottom = 12.dp),
            ) else LibraryToolbar(
                type = type,
                reminders = remindersShown,
                texts = entries.size,
                groups = groups.size,
                groupsTab = groupsTab,
                onTab = { tab = it; picked = emptyList(); toTop() },
                searching = searchOpen,
                query = query,
                onQuery = { query = it },
                onSearch = { searching = true },
                onCloseSearch = { query = ""; searching = false },
                onAdd = { if (remindersShown) addingReminder = true else adding = true },
                modifier = Modifier.padding(bottom = 12.dp),
            )
            // The texts (or groups) in their own framed, scrolling container: the toolbar stays.
            val shape = RoundedCornerShape(16.dp)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), shape),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                if (groupsTab) {
                    if (shownGroups.isEmpty()) {
                        item(key = "empty") { EmptyText(if (groups.isEmpty()) R.string.groups_empty else R.string.no_results) }
                    }
                    itemsIndexed(shownGroups, key = { _, it -> "group:" + it.id }) { index, group ->
                        GroupRow(
                            group = group,
                            library = library,
                            slice = slice(top = index == 0, bottom = index == shownGroups.lastIndex),
                            inProgram = programs.readsGroup(group.id, library),
                            favourite = Favourites.group(group.id) in favourites,
                            onToggleFavourite = { onToggleFavourite(Favourites.group(group.id)) },
                            onClick = { if (selecting) toggle(Favourites.group(group.id)) else onOpenItem(Favourites.group(group.id)) },
                            selected = if (selecting) Favourites.group(group.id) in picked else null,
                            onLongClick = { toggle(Favourites.group(group.id)) },
                            onDuplicate = {
                                library.duplicateGroup(group.id) { resources.getString(R.string.section_copy, it) }?.let { (_, copy) ->
                                    onSaveGroupCopy(copy, group.id)
                                    editingGroup = copy
                                }
                            },
                        )
                    }
                } else {
                    if (shownEntries.isEmpty()) {
                        item(key = "empty") {
                            EmptyText(
                                when {
                                    entries.isNotEmpty() -> R.string.no_results
                                    remindersShown -> R.string.reminders_empty
                                    else -> R.string.collection_empty
                                }
                            )
                        }
                    }
                    itemsIndexed(shownEntries, key = { _, it -> "entry:" + it.id }) { index, entry ->
                        EntryRow(
                            entry = entry,
                            slice = slice(top = index == 0, bottom = index == shownEntries.lastIndex),
                            inProgram = programs.reads(entry.id, library),
                            favourite = Favourites.entry(entry.id) in favourites,
                            onToggleFavourite = { onToggleFavourite(Favourites.entry(entry.id)) },
                            // Among the reminders, what each is (they come from every collection).
                            showType = remindersShown,
                            title = shownTitle(entry, surahNames),
                            onClick = { if (selecting) toggle(Favourites.entry(entry.id)) else onOpenItem(Favourites.entry(entry.id)) },
                            selected = if (selecting) Favourites.entry(entry.id) in picked else null,
                            onLongClick = { toggle(Favourites.entry(entry.id)) },
                        )
                    }
                    // Where the Quran's text comes from, after its passages.
                    if ((type == ItemType.QURAN || remindersShown) && shownEntries.any { it.quran != null }) {
                        item(key = "source") { QuranSourceNote(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) }
                    }
                }
            }
        }
        CollectionBar(
            selected = if (remindersShown) null else type,
            onSelect = { chosen ->
                val key = chosen?.key ?: REMINDERS_KEY
                if (key != typeKey) {
                    // A selection stays within one collection.
                    picked = emptyList()
                    typeKey = key
                    query = ""
                    searching = false
                    toTop()
                }
            },
            reminders = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = start, end = end, bottom = bottomInset + 12.dp),
        )
    }

    // A new reminder: what kind of text first, then its editor.
    if (addingReminder) {
        ReminderTypeDialog(
            onPick = { chosen -> addingReminder = false; newReminderType = chosen.key },
            onDismiss = { addingReminder = false },
        )
    }
    newReminderType?.let { key ->
        EntryEditorDialog(
            type = ItemType.fromKey(key),
            initial = null,
            reminder = true,
            onDismiss = { newReminderType = null },
            onSave = { onSave(it); newReminderType = null },
        )
    }
    if (adding) {
        if (groupsTab) {
            GroupEditorDialog(
                type = type,
                initial = null,
                library = library,
                onDismiss = { adding = false },
                onSave = { onSaveGroup(it); adding = false },
                onSaveEntry = onSave,
            )
        } else {
            EntryEditorDialog(
                type = type,
                initial = null,
                onDismiss = { adding = false },
                onSave = { onSave(it); adding = false },
            )
        }
    }
    editing?.let { entry ->
        EntryEditorDialog(
            type = entry.type,
            initial = entry,
            usages = programs.usages(entry.id),
            groups = library.groupsWith(entry.id).size,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(entry.id); editing = null },
        )
    }
    editingGroup?.let { group ->
        GroupEditorDialog(
            type = group.type,
            initial = group,
            library = library,
            usages = programs.groupUsages(group.id),
            onDismiss = { editingGroup = null },
            onSave = { onSaveGroup(it); editingGroup = null },
            onSaveEntry = onSave,
            onDelete = { onDeleteGroup(group.id); editingGroup = null },
        )
    }
}

/**
 * The library tab's toolbar while texts or groups are picked to share: closing the selection, how
 * many are picked, picking all those shown, and sharing them as one Dhikra file.
 */
@Composable
private fun SelectionBar(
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

/**
 * The library tab's toolbar: its texts or its groups (one choice of the two, with their counts),
 * search and adding. Searching, the field takes the toolbar's width and the other tools go in a
 * menu at its end.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryToolbar(
    type: ItemType,
    /** The reminders shown: no groups among them, only how many there are. */
    reminders: Boolean,
    texts: Int,
    groups: Int,
    groupsTab: Boolean,
    onTab: (Int) -> Unit,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = type.colors()
    val accent = if (reminders) remindersAccent() else colors.accent
    val addLabel = stringResource(
        when {
            reminders -> R.string.reminder_add
            groupsTab -> R.string.add_group
            else -> R.string.add_entry
        }
    )
    Row(modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (searching) {
            LibrarySearch(query = query, onQuery = onQuery, onClose = onCloseSearch, modifier = Modifier.weight(1f))
            // The tools the field covers: the two kinds and adding.
            var menu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    listOf(0 to "${stringResource(R.string.library_tab_singles)} ${uiDigits(texts)}", GROUPS_TAB to "${stringResource(R.string.library_tab_groups)} ${uiDigits(groups)}")
                        .forEach { (tab, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                leadingIcon = { RadioButton(selected = (tab == GROUPS_TAB) == groupsTab, onClick = null) },
                                onClick = { menu = false; onTab(tab) },
                            )
                        }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(addLabel) },
                        leadingIcon = { Icon(Icons.Filled.Add, null) },
                        onClick = { menu = false; onAdd() },
                    )
                }
            }
            return@Row
        }
        if (reminders) {
            // The reminders: their name and how many, no groups.
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Notifications, null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "${stringResource(R.string.reminders_title)} ${uiDigits(texts)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    maxLines = 1,
                )
            }
        } else SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            listOf(0 to (R.string.library_tab_singles to texts), GROUPS_TAB to (R.string.library_tab_groups to groups))
                .forEachIndexed { index, (tab, labelAndCount) ->
                    SegmentedButton(
                        selected = (tab == GROUPS_TAB) == groupsTab,
                        onClick = { onTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = accent.copy(alpha = 0.16f),
                            activeContentColor = accent,
                            activeBorderColor = accent.copy(alpha = 0.7f),
                            inactiveBorderColor = accent.copy(alpha = 0.4f),
                        ),
                        label = {
                            Text(
                                "${stringResource(labelAndCount.first)} ${uiDigits(labelAndCount.second)}",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        },
                    )
                }
        }
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onSearch) {
            Icon(Icons.Filled.Search, stringResource(R.string.search), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            onClick = onAdd,
            shape = CircleShape,
            color = accent.copy(alpha = 0.14f),
            contentColor = accent,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, addLabel, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** The search field, opened from the toolbar: focused at once; its ✕ empties and closes it. */
@Composable
private fun LibrarySearch(query: String, onQuery: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    CompactTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(stringResource(R.string.search)) },
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = {
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, stringResource(R.string.clear_text), modifier = Modifier.size(18.dp))
            }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = modifier.focusRequester(focus),
    )
}

/** A thin line between two rows of the panel. */
@Composable
private fun RowDivider(slice: io.github.arcm111.dhikra.ui.components.Slice) {
    if (slice == io.github.arcm111.dhikra.ui.components.Slice.Middle || slice == io.github.arcm111.dhikra.ui.components.Slice.Bottom) {
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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

/** A text of the library as a slim row of the panel: its title, its opening words, the marks and the heart. */
@Composable
private fun EntryRow(
    entry: LibraryEntry,
    slice: io.github.arcm111.dhikra.ui.components.Slice,
    inProgram: Boolean,
    favourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** While selecting: whether it is picked (null when not selecting). */
    selected: Boolean? = null,
    /** A long press: starts selecting with it. */
    onLongClick: () -> Unit = {},
    /** Its collection said before its words (among the reminders). */
    showType: Boolean = false,
    /** The title shown (a Quran reminder's by its surah and ayat). */
    title: String = entry.title,
) {
    val colors = entry.type.colors()
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().background(if (selected == true) colors.accent.copy(alpha = 0.10f) else Color.Transparent)) {
        RowDivider(slice)
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = if (selected != null) 4.dp else 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected != null) Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.type == ItemType.QURAN) colors.accent else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (inProgram) {
                        Spacer(Modifier.width(6.dp))
                        InProgramDot(colors.accent)
                    }
                }
                Text(
                    listOfNotNull(if (showType) stringResource(entry.type.label) else null, entry.description, entry.previewText)
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // While selecting, the row is only picked or not.
            if (selected == null) {
                FavouriteButton(favourite, colors.accent, onToggleFavourite)
            }
        }
    }
}

/** A group of the library as a slim row of the panel: its badge, title, texts, the marks, heart and menu. */
@Composable
private fun GroupRow(
    group: LibraryGroup,
    library: Library,
    slice: io.github.arcm111.dhikra.ui.components.Slice,
    inProgram: Boolean,
    favourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    modifier: Modifier = Modifier,
    /** While selecting: whether it is picked (null when not selecting). */
    selected: Boolean? = null,
    /** A long press: starts selecting with it. */
    onLongClick: () -> Unit = {},
) {
    val accent = group.type.colors().accent
    val scheme = MaterialTheme.colorScheme
    val titles = group.items.mapNotNull { library.entry(it.entryId)?.title }
    Column(modifier.fillMaxWidth().background(if (selected == true) accent.copy(alpha = 0.10f) else Color.Transparent)) {
        RowDivider(slice)
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = if (selected != null) 4.dp else 16.dp, end = 2.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected != null) Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
            GroupBadge(group.type, group.items.size, size = 32.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        group.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (inProgram) {
                        Spacer(Modifier.width(6.dp))
                        InProgramDot(accent)
                    }
                }
                Text(
                    titles.joinToString(stringResource(R.string.list_separator)),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected == null) {
                FavouriteButton(favourite, accent, onToggleFavourite)
                GroupCardMenu(onEdit = onClick, onDuplicate = onDuplicate)
            }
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

/** The key of the reminders in the library tab's bar (beside the collections' keys). */
private const val REMINDERS_KEY = "reminders"

/**
 * The collections, as a bar at the bottom of the library tab (and of the favourites): a button
 * each — its icon and name — the one shown ([selected]) filled in its colour; and, with
 * [reminders], the random reminders last (selected: [selected] null).
 */
@Composable
internal fun CollectionBar(
    selected: ItemType?,
    onSelect: (ItemType?) -> Unit,
    modifier: Modifier = Modifier,
    reminders: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) {
        Row(Modifier.height(56.dp).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            val buttons = ItemType.CONTENT.map { it as ItemType? } + if (reminders) listOf(null) else emptyList()
            buttons.forEach { type ->
                val accent = type?.colors()?.accent ?: remindersAccent()
                val onAccent = type?.colors()?.onAccent ?: io.github.arcm111.dhikra.ui.components.GoldInk
                val on = type == selected
                val name = stringResource(type?.label ?: R.string.reminders_title)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (on) accent else Color.Transparent)
                        .selectable(selected = on, role = Role.Tab) { onSelect(type) }
                        .semantics(mergeDescendants = true) { contentDescription = name },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(type?.icon ?: Icons.Outlined.Notifications, null, tint = if (on) onAccent else accent, modifier = Modifier.size(20.dp))
                    Text(
                        name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.SemiBold else null,
                        color = if (on) onAccent else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** A new reminder's kind of text: a Quran passage, a du'a or a dhikr. */
@Composable
internal fun ReminderTypeDialog(onPick: (ItemType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_add)) },
        text = {
            Column {
                ItemType.CONTENT.forEach { type ->
                    val colors = type.colors()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onPick(type) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(type.icon, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(type.label), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
