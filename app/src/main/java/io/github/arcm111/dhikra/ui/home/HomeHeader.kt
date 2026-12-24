package io.github.arcm111.dhikra.ui.home

import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.GoldInk
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.TodayIcon
import io.github.arcm111.dhikra.ui.components.DhikraHeader
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.headerAppBarColors
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.theme.EmphasizedDecelerate
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import io.github.arcm111.dhikra.ui.uiDigits
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExtendedFloatingActionButton

/**
 * The section view's header: back to the day; the section shown, following the pager as it turns —
 * its icon and title, and under them its time and steps done; its menu (editing it, starting its
 * progress over). Once the section is all done its disc turns into a green check. Its main action, reading it,
 * floats at the bottom of the screen ([SectionPlayButton]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeHeader(
    state: UiState,
    sections: List<ProgramSection>,
    shownIndex: Int,
    onBack: () -> Unit,
    onHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Starts the section shown over, once confirmed; offered while something of it is done. */
    onResetSection: (String) -> Unit = {},
    /** Opens the section shown in the editor. */
    onEditSection: (String) -> Unit = {},
) {
    var resetting by remember { mutableStateOf<ProgramSection?>(null) }
    resetting?.let { section ->
        ResetSectionDialog(section, onConfirm = { onResetSection(section.id); resetting = null }, onDismiss = { resetting = null })
    }
    val shown = sections.getOrNull(shownIndex)
    val total = shown?.trackableItems?.size ?: 0
    val done = shown?.let(state::completedIn) ?: 0
    val finished = total > 0 && done >= total
    // On the page, no bar: the way back, the section (its disc, title, time and progress) and its menu.
    val ink = MaterialTheme.colorScheme.primary
    PageHeader(
        modifier = modifier.onSizeChanged { onHeight(it.height) },
        onBack = onBack,
        title = {
            if (shown != null) {
                AnimatedContent(targetState = shown, contentKey = { it.id }, label = "headerSection") { section ->
                    val sectionTotal = section.trackableItems.size
                    val sectionDone = state.completedIn(section)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionDisc(section, size = 40.dp, ink = ink, done = sectionTotal > 0 && sectionDone >= sectionTotal)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            // Under the title: its time, and how far it is (or that it is done).
                            SectionSubtitle(section, sectionDone, sectionTotal, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        actions = {
            if (shown != null) {
                var open by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more)) }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_this_section)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = { open = false; onEditSection(shown.id) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reset_section)) },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                            enabled = state.hasProgress(shown),
                            onClick = { open = false; resetting = shown },
                        )
                    }
                }
            }
        },
    )
}


/** The line under a section's title in the header: its reminder time, then «٥/٩» done, or «✓ مكتمل». */
@Composable
private fun SectionSubtitle(section: ProgramSection, done: Int, total: Int, ink: Color) {
    val soft = ink.copy(alpha = 0.78f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        section.reminderMinutes?.let { minutes ->
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = soft, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(formatClock(minutes), style = MaterialTheme.typography.labelMedium, color = soft)
            if (total > 0) Text("  ·  ", style = MaterialTheme.typography.labelMedium, color = soft)
        }
        when {
            total == 0 -> Unit
            done >= total -> {
                val green = MaterialTheme.colorScheme.primary
                Icon(Icons.Filled.Check, contentDescription = null, tint = green, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(stringResource(R.string.section_finished), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = green)
            }
            else -> Text(
                stringResource(R.string.section_steps_done, uiDigits(done), uiDigits(total)),
                style = MaterialTheme.typography.labelMedium,
                color = soft,
            )
        }
    }
}

/** Asks before a section's progress is started over: what is cleared, and that it cannot be undone. */
@Composable
internal fun ResetSectionDialog(section: ProgramSection, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Refresh, null) },
        title = { Text(stringResource(R.string.reset_section)) },
        text = { Text(stringResource(R.string.reset_section_message, section.title)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.reset_section_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Reading the section shown, from its first unfinished step: the section view's main action,
 * floating in the bottom corner — «ابدأ», or «تابع» once begun; none once it is finished.
 */
@Composable
internal fun SectionPlayButton(section: ProgramSection, state: UiState, onPlay: (stepId: String) -> Unit) {
    val nextStep = section.items.firstOrNull { it.type.isTrackable && !state.isComplete(it) } ?: return
    val started = state.completedIn(section) > 0
    val description = stringResource(if (started) R.string.continue_now_section else R.string.start_now_section, section.title)
    ExtendedFloatingActionButton(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        onClick = { onPlay(nextStep.id) },
        icon = { Icon(Icons.Filled.PlayArrow, null) },
        text = { Text(stringResource(if (started) R.string.play_continue else R.string.play_start)) },
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
    )
}

/** The section's icon on a soft light disc, for the dark header. */
@Composable
private fun SectionDisc(section: ProgramSection, size: Dp, ink: Color = Color.White, done: Boolean = false) {
    val green = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(if (done) green else ink.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        // Finished: a check on green, as a done step's outline, in place of the section's icon.
        if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(size * 0.56f))
        else Icon(sectionIcon(section.icon), contentDescription = null, tint = ink, modifier = Modifier.size(size * 0.54f))
    }
}



/**
 * The program's name in the app bar: it drops down the user's programs, to switch to another one,
 * and the action that adds a new program.
 */
@Composable
internal fun ProgramSwitcher(
    programs: List<Program>,
    active: Program,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    /** About how many minutes a day of a program takes, under its name in the list. */
    minutesOf: (Program) -> Int = { 0 },
) {
    var open by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.default_program_name)
    Box {
        Row(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = stringResource(R.string.programs)) { open = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = active.name.ifBlank { defaultName },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            programs.forEach { program ->
                val current = program.id == active.id
                val minutes = remember(program) { minutesOf(program) }
                DropdownMenuItem(
                    text = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text(program.name.ifBlank { defaultName }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (minutes > 0) {
                                Text(
                                    androidx.compose.ui.res.pluralStringResource(R.plurals.program_minutes, minutes, uiDigits(minutes)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    leadingIcon = {
                        if (current) Icon(Icons.Filled.Check, contentDescription = null)
                        else Spacer(Modifier.size(24.dp))
                    },
                    onClick = {
                        open = false
                        onSelect(program.id)
                    },
                    modifier = Modifier.semantics { selected = current },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.new_program)) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                onClick = {
                    open = false
                    onCreate()
                },
            )
        }
    }
}

@Composable
internal fun OverflowMenu(
    actions: HomeActions,
    editSection: (() -> Unit)? = null,
    editProgram: (() -> Unit)? = null,
    /** Choosing another program to follow (or starting one). */
    changeProgram: (() -> Unit)? = null,
    /** Taking up yesterday's program, or going back to today's: its label and action. */
    dayToggle: Pair<Int, () -> Unit>? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun entry(text: Int, icon: @Composable () -> Unit, onClick: () -> Unit) =
                DropdownMenuItem(
                    text = { Text(stringResource(text)) },
                    leadingIcon = icon,
                    onClick = { open = false; onClick() },
                )
            if (editSection != null) {
                entry(R.string.edit_this_section, { Icon(Icons.Outlined.Edit, null) }, editSection)
            } else {
                entry(R.string.action_edit, { Icon(Icons.Outlined.Edit, null) }, editProgram ?: actions.onEdit)
            }
            changeProgram?.let { entry(R.string.change_program, { Icon(io.github.arcm111.dhikra.ui.components.ProgramIcon, null) }, it) }
            dayToggle?.let { (label, onClick) -> entry(label, { Icon(TodayIcon, null) }, onClick) }
            entry(R.string.adhkar_title, { Icon(io.github.arcm111.dhikra.ui.components.BeadsIcon, null) }, actions.onOpenAdhkar)
            entry(R.string.guide_title, { Icon(io.github.arcm111.dhikra.ui.components.DropIcon, null) }, actions.onOpenGuide)
            // The favourites and the library (the collections, the prayer times, the Quran and the calendar are in the bar).
            entry(R.string.favourites_title, { Icon(io.github.arcm111.dhikra.ui.components.FavouriteIcon, null) }, actions.onOpenFavourites)
            entry(R.string.library, { Icon(io.github.arcm111.dhikra.ui.components.LibraryIcon, null) }, actions.onOpenLibrary)
            // The program followed, as a Dhikra file for another phone.
            entry(R.string.share_program, { Icon(Icons.Outlined.Share, null) }, actions.onShareProgram)
            HorizontalDivider()
            entry(R.string.settings, { Icon(Icons.Outlined.Settings, null) }, actions.onOpenSettings)
            entry(R.string.settings_about, { Icon(Icons.Outlined.Info, null) }, actions.onOpenAbout)
        }
    }
}

/**
 * The programs, to choose the one followed: each with about how long a day of it takes, the one
 * followed ticked; and a new one to start.
 */
@Composable
internal fun ProgramPickerDialog(
    programs: List<Program>,
    active: Program,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    minutesOf: (Program) -> Int,
    onDismiss: () -> Unit,
) {
    val defaultName = stringResource(R.string.default_program_name)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.change_program)) },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                programs.forEach { program ->
                    val current = program.id == active.id
                    val minutes = remember(program) { minutesOf(program) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onDismiss(); if (!current) onSelect(program.id) }
                            .semantics { selected = current }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.RadioButton(selected = current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                program.name.ifBlank { defaultName },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (current) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (minutes > 0) {
                                Text(
                                    androidx.compose.ui.res.pluralStringResource(R.plurals.program_minutes, minutes, uiDigits(minutes)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onDismiss(); onCreate() }) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.new_program))
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
