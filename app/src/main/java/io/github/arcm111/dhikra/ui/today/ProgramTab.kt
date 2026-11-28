package io.github.arcm111.dhikra.ui.today

import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.LazyListScope
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.ProgramIcon
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.editor.SectionEditPopup
import io.github.arcm111.dhikra.ui.editor.newSection
import io.github.arcm111.dhikra.ui.editor.sectionTone
import io.github.arcm111.dhikra.ui.editor.sectionHeaderColor
import androidx.compose.runtime.LaunchedEffect
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.prayer.icon
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.lerp

/** What the editor popup is open on: the section [sectionId], or a new one added to [prayer]'s time (or none). */
private data class EditTarget(val sectionId: String?, val prayer: Prayer?)

/** One group of the program tab: the sections of a prayer time, or those without a time. */
private data class SectionGroup(
    val key: String,
    val prayer: Prayer?,
    val start: Int?,
    val current: Boolean,
    val sections: List<ProgramSection>,
)

/**
 * The day's prayer times as the program tab's groups (العشاء with the hours after midnight), the
 * sections without a time last (when any).
 */
private fun DayTimeline.sectionGroups(): List<SectionGroup> = buildList {
    prayers.ifEmpty { periods }.forEach { period ->
        add(
            SectionGroup(
                key = period.key,
                prayer = period.prayer,
                start = period.prayer?.let { period.start },
                current = period.current && period.prayer != null,
                sections = period.sections,
            )
        )
    }
    if (untimed.isNotEmpty()) add(SectionGroup("untimed", null, null, current = false, sections = untimed))
}

/**
 * The program tab, where the program is edited: a heading saying so, the program itself (its name,
 * counts and actions — rename, duplicate, share, export, delete), then the sections of one prayer time
 * (picked in a bar at the bottom), each time a grid of small square tiles in the step
 * cards' style. A tile opens its section in the editor popup — details, steps and their texts, saved
 * together; its menu also duplicates or deletes it; a dashed tile adds one to that time.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ProgramTab(
    state: UiState,
    actions: HomeActions,
    timeline: DayTimeline,
    onEditProgram: ((Program) -> Program) -> Unit,
    listState: LazyListState,
    contentPadding: PaddingValues,
    /** The room the system bars take at the bottom (the bar of prayer times sits above it). */
    bottomInset: Dp,
    /**
     * Only to see the program: a section opens ([onOpenSection]) rather than its editor, with no
     * menus and nothing to add (the program's own card left out too).
     */
    readOnly: Boolean = false,
    onOpenSection: (String) -> Unit = {},
    /** What comes first in the list (the view's tools). */
    topItems: LazyListScope.() -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val layoutDirection = LocalLayoutDirection.current
    val groups = remember(timeline) { timeline.sectionGroups() }
    val timed = groups.any { it.prayer != null }
    // The prayer time whose sections show (picked in the bar at the bottom): the one going on at first.
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = groups.firstOrNull { it.key == picked } ?: groups.firstOrNull { it.current } ?: groups.firstOrNull()
    // The section open in the editor popup: one of the program's, or a new one.
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var deleting by remember { mutableStateOf<ProgramSection?>(null) }
    // A section whose progress is to be started over, once confirmed.
    var resetting by remember { mutableStateOf<ProgramSection?>(null) }
    resetting?.let { section ->
        io.github.arcm111.dhikra.ui.home.ResetSectionDialog(
            section = section,
            onConfirm = { actions.onResetSection(section.id); resetting = null },
            onDismiss = { resetting = null },
        )
    }
    var renaming by rememberSaveable { mutableStateOf(false) }
    editing?.let { target ->
        val stored = target.sectionId?.let(state.program::section)
        val initial = stored ?: remember(target) { newSection(target.prayer, state.prayerTimes) }
        if (target.sectionId != null && stored == null) {
            // Deleted meanwhile.
            LaunchedEffect(target) { editing = null }
        } else {
            SectionEditPopup(
                initial = initial,
                isNew = stored == null,
                library = state.library,
                programs = state.libraryReaders,
                timetable = state.prayerTimes,
                onDismiss = { editing = null },
                onSave = { edit ->
                    actions.onSaveSectionEdit(edit)
                    editing = null
                },
                onDelete = stored?.let { section ->
                    {
                        onEditProgram { it.removeSection(section.id) }
                        editing = null
                    }
                },
            )
        }
    }
    deleting?.let { section ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            icon = { Icon(Icons.Filled.Delete, null) },
            text = { Text(stringResource(R.string.delete_section_message, section.title)) },
            confirmButton = {
                TextButton(onClick = {
                    onEditProgram { it.removeSection(section.id) }
                    deleting = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (renaming) {
        RenameProgramDialog(
            name = state.program.name,
            onDismiss = { renaming = false },
            onSave = { name ->
                onEditProgram { it.copy(name = name) }
                renaming = false
            },
        )
    }
    val start = contentPadding.calculateStartPadding(layoutDirection)
    val end = contentPadding.calculateEndPadding(layoutDirection)
    // A prayer time's tiles, row by row (editing: a last tile to add a section).
    val groupTiles: androidx.compose.foundation.lazy.LazyListScope.(SectionGroup) -> Unit = { group ->
                // Editing: a last tile to add a section.
        val cells: List<ProgramSection?> = group.sections + if (readOnly) emptyList() else listOf(null)
        cells.chunked(TILES_PER_ROW).forEachIndexed { row, pair ->
            item(key = "tiles/${group.key}/$row") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
                ) {
                    pair.forEach { section ->
                        val cell = Modifier.weight(1f).aspectRatio(TILE_ASPECT)
                        if (section == null) {
                            AddSectionTile(onClick = { editing = EditTarget(null, group.prayer) }, modifier = cell)
                        } else {
                            // Done (green), to do (grey), or its time come (lit).
                            val scheduled = state.schedule.section(section.id)
                            val total = scheduled?.trackableItems?.size ?: 0
                            val finished = scheduled != null && total > 0 && state.completedIn(scheduled) >= total
                            SectionTile(
                                section = section,
                                finished = finished,
                                due = !finished && section.id == state.nowSectionId,
                                onOpen = { if (readOnly) onOpenSection(section.id) else editing = EditTarget(section.id, null) },
                                withMenu = !readOnly,
                                onDuplicate = {
                                    onEditProgram { program ->
                                        program.duplicateSection(section.id) { title -> resources.getString(R.string.section_copy, title) }
                                    }
                                },
                                onDelete = { deleting = section },
                                onReset = state.schedule.section(section.id)?.takeIf(state::hasProgress)?.let { shown -> { resetting = shown } },
                                modifier = cell,
                            )
                        }
                    }
                    repeat(TILES_PER_ROW - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    val programCard: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
        if (!readOnly) {
            item(key = "programCard") {
                ProgramCard(
                    program = state.program,
                    onRename = { renaming = true },
                    actions = actions,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
                )
            }
        }
    }
    val listPadding = PaddingValues(
        start = start,
        end = end,
        top = if (timed) 4.dp else contentPadding.calculateTopPadding(),
        // Room under the last row for the edit button.
        bottom = bottomInset + 96.dp,
    )
    if (!timed) {
        // No prayer times: every group in one list, each under its heading.
        LazyColumn(state = listState, contentPadding = listPadding, modifier = Modifier.fillMaxSize()) {
            topItems()
            programCard()
            groups.forEach { group ->
                stickyHeader(key = "group/${group.key}") { GroupHeader(group) }
                groupTiles(group)
            }
        }
        return
    }
    // The prayer times one after the other, a page each: dragged up for the next, down for the one
    // before (the page follows the finger; past ~30% of its height, or with a flick, it moves on),
    // or picked in the bar on top, which marks the one being moved to.
    val pager = rememberPagerState(initialPage = groups.indexOf(selected).coerceAtLeast(0)) { groups.size }
    LaunchedEffect(pager, groups) {
        snapshotFlow { pager.settledPage }.collect { page -> groups.getOrNull(page)?.let { picked = it.key } }
    }
    Column(Modifier.fillMaxSize()) {
        GroupBar(
            groups = groups,
            // The one being moved to, the highlight gliding over to it.
            position = androidx.compose.animation.core.animateFloatAsState(
                pager.targetPage.toFloat().coerceIn(0f, groups.lastIndex.coerceAtLeast(0).toFloat()),
                androidx.compose.animation.core.tween(220),
                label = "barHighlight",
            ).value,
            onSelect = { group ->
                val index = groups.indexOf(group)
                if (index >= 0) scope.launch { pager.animateScrollToPage(index) }
            },
            modifier = Modifier.padding(start = start + 8.dp, end = end, top = contentPadding.calculateTopPadding() + 6.dp, bottom = 22.dp),
        )
        VerticalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            key = { groups.getOrNull(it)?.key ?: it },
            pageSpacing = 16.dp,
            beyondViewportPageCount = 1,
            flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                state = pager,
                snapPositionalThreshold = PAGE_THRESHOLD,
            ),
        ) { page ->
            val group = groups.getOrNull(page) ?: return@VerticalPager
            // Each prayer time's own scroll, only when its tiles are more than the page holds (at its
            // ends the drag moves the pages); otherwise every drag and flick is the pages' own.
            val list = rememberLazyListState()
            val overflows by remember(list) { derivedStateOf { list.canScrollForward || list.canScrollBackward } }
            LazyColumn(
                state = list,
                contentPadding = listPadding,
                userScrollEnabled = overflows,
                modifier = Modifier.fillMaxSize(),
            ) {
                topItems()
                programCard()
                groupTiles(group)
            }
        }
    }
}

/** The due tile's light greens: a hint of the app's green (its hue, softly), from palest to fullest. */
private val DueMintPale = Color(0xFFF0F7F4)
private val DueMintFull = Color(0xFFE2F0E9)

/** Sections side by side in a prayer time's grid. */
private const val TILES_PER_ROW = 3

/** A tile's width to its height: square. */
private const val TILE_ASPECT = 1f

/**
 * The program being edited: its name with a small pencil (a tap renames it), its counts, and its
 * actions in a ⋮ menu — duplicate, share, export, delete.
 */
@Composable
private fun ProgramCard(program: Program, onRename: () -> Unit, actions: HomeActions, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val green = scheme.primary
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = green.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, green.copy(alpha = 0.22f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(green.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Icon(ProgramIcon, null, tint = green, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClickLabel = stringResource(R.string.program_rename), onClick = onRename),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        program.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.Edit, null, tint = green.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                }
                Text(
                    text = stringResource(R.string.program_summary, uiDigits(program.sections.size), uiDigits(program.itemCount)),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more), tint = scheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun pick(action: () -> Unit): () -> Unit = { menu = false; action() }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.program_duplicate)) },
                        leadingIcon = { Icon(Icons.Filled.Add, null) },
                        onClick = pick(actions.onDuplicateProgram),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.share_short)) },
                        leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = pick(actions.onShareProgram),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.export_short)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_upload), null) },
                        onClick = pick(actions.onExportProgram),
                    )
                    actions.onDeleteProgram?.let { delete ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_program), color = scheme.error) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = scheme.error) },
                            onClick = pick(delete),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameProgramDialog(name: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.program_name)) },
        text = { OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                colors = dhikraFieldColors(),
                shape = FieldShape,
                modifier = Modifier.fillMaxWidth(),
            ) },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * The prayer times, as a bar at the bottom of the tab: a button each — its initial and how many
 * sections it has — showing that time's sections; the one showing is filled.
 */
/**
 * The prayer times as one bar over the program's grid: a part for each, by its full name (the
 * sections without a time last, with how many), parted by faint lines. A green highlight sits on
 * the one shown ([position], a fraction while dragged between two: it slides with the drag); the
 * one going on in gold — a gold glow and name, and a gold line under it once highlighted.
 */
@Composable
private fun GroupBar(groups: List<SectionGroup>, position: Float, onSelect: (SectionGroup) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val gold = LocalDhikraPalette.current.done
    val goldInk = LocalDhikraPalette.current.doneText
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.8f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(Modifier.padding(4.dp)) {
            val count = groups.size.coerceAtLeast(1)
            val part = maxWidth / count
            // The sliding highlight, under the names (start and offset follow the layout's direction).
            Box(
                Modifier
                    .matchParentSize()
                    .wrapContentWidth(Alignment.Start)
                    .offset(x = part * position)
                    .width(part)
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.primary)
            )
            Row(Modifier.height(IntrinsicSize.Min).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                groups.forEachIndexed { index, group ->
                    // How much of the highlight is on it (1 under it, 0 a part away or more).
                    val cover = (1f - kotlin.math.abs(index - position)).coerceIn(0f, 1f)
                    val on = cover > 0.5f
                    val due = group.current
                    val name = group.prayer?.let { stringResource(it.label) } ?: stringResource(R.string.untimed_group)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (due) gold.copy(alpha = 0.2f * (1f - cover)) else Color.Transparent)
                            .selectable(selected = on, role = Role.Tab) { onSelect(group) }
                            .drawBehind {
                                // A faint line after it, none beside the highlight.
                                if (index < groups.lastIndex && cover == 0f && kotlin.math.abs(index + 1 - position) >= 1f) {
                                    val lineX = if (rtl) 0f else size.width
                                    drawLine(
                                        scheme.outlineVariant.copy(alpha = 0.6f),
                                        androidx.compose.ui.geometry.Offset(lineX, size.height * 0.28f),
                                        androidx.compose.ui.geometry.Offset(lineX, size.height * 0.72f),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                }
                            }
                            .padding(horizontal = 2.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val idle = if (due) goldInk else scheme.primary
                        Text(
                            name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.ui.graphics.lerp(idle, scheme.onPrimary, cover),
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                        // No times here (the header's line shows them); the sections without a time say how many.
                        if (group.start == null) {
                            Text(
                                uiDigits(group.sections.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = androidx.compose.ui.graphics.lerp(scheme.onSurfaceVariant, scheme.onPrimary.copy(alpha = 0.85f), cover),
                                maxLines = 1,
                            )
                        }
                        // The gold line's room kept under every part, so the bar keeps its height.
                        Spacer(Modifier.height(3.dp))
                        Box(Modifier.width(18.dp).height(3.dp).clip(CircleShape).background(if (due && on) gold else Color.Transparent))
                    }
                }
            }
        }
    }
}

/** How much of a page's height a drag needs to move on to the next prayer time (else a flick). */
private const val PAGE_THRESHOLD = 0.3f

/** A prayer time's header over its tiles (it stays while its tiles scroll): its name and time. */
@Composable
private fun GroupHeader(group: SectionGroup) {
    val scheme = MaterialTheme.colorScheme
    val slate = LocalDhikraPalette.current.slate.accent
    val ink = if (group.current) scheme.primary else slate
    Surface(color = scheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 8.dp, top = 14.dp, bottom = 10.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            group.prayer?.let { Icon(it.icon, null, tint = ink, modifier = Modifier.size(20.dp)) }
            if (group.prayer != null) Spacer(Modifier.width(8.dp))
            Text(
                text = group.prayer?.let { stringResource(it.label) }
                    ?: stringResource(if (group.key == "untimed") R.string.untimed_group else R.string.program_sections),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = ink,
            )
            group.start?.let {
                Spacer(Modifier.width(8.dp))
                Text(formatClock(it), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * A section as a small square tile in the step cards' style — their frame (white, outlined in green,
 * raised) — its upper half tinted (a little muted) by how its time is set: green when it starts at a prayer's time,
 * purple on another city's clock (Madinah), blue otherwise; its start time and icon there, then its title. A tap opens
 * its steps, its menu the rest.
 */
@Composable
private fun SectionTile(
    section: ProgramSection,
    /** All its steps done: a green outline (else grey). */
    finished: Boolean = false,
    /** Its time has come and it is not done: lit up. */
    due: Boolean = false,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    /** Starts its progress over; null while nothing of it is done. */
    onReset: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Its ⋮ menu (editing only). */
    withMenu: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette.current
    // Done: the gold of a done step's icon box, its icon and time in that gold's ink.
    val tone = if (finished) palette.doneText else sectionTone(section)
    // The header: the colour a little muted and a shade deeper than the steps' light tiles, to tell them apart.
    val header = if (finished) palette.done.copy(alpha = 0.22f).compositeOver(palette.task.container) else sectionHeaderColor(section)
    var menu by remember { mutableStateOf(false) }
    val gold = io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette.current.done
    // Its time come: a hint of light green breathing behind it, between a paler and a fuller tint
    // (its edge as the others'). On the dark theme, a deep green does it.
    val glow = if (due) {
        val pulse = rememberInfiniteTransition(label = "dueTile")
        pulse.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
            label = "dueGlow",
        ).value
    } else 0f
    val dark = scheme.surface.luminance() < 0.5f
    val dueFill = if (dark) lerp(Color(0xFF173A28), Color(0xFF225A3C), glow) else lerp(DueMintPale, DueMintFull, glow)
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        color = when {
            due -> dueFill
            // Done: as a done step's card, a very light gold, flat (its outline green).
            finished -> gold.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainerLowest)
            else -> scheme.surfaceContainerLowest
        },
        border = BorderStroke(
            1.5.dp,
            when {
                finished -> io.github.arcm111.dhikra.ui.home.doneBorder()
                else -> io.github.arcm111.dhikra.ui.home.todoBorder()
            },
        ),
        // Done lies flat; what is still to do stands out a little.
        shadowElevation = if (finished) 0.dp else 3.dp,
        modifier = modifier,
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(0.5f)
                    .background(header),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerLowest.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(sectionIcon(section.icon), null, tint = tone, modifier = Modifier.size(16.dp)) }
                // Its start time (today's, for a time tied to a prayer), in the colour of how it is set.
                section.reminderMinutes?.let { minutes ->
                    Text(
                        text = formatClock(minutes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tone,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                if (withMenu) Box(Modifier.align(Alignment.TopStart)) {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more), tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_section)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            onClick = { menu = false; onOpen() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.duplicate)) },
                            leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { menu = false; onDuplicate() },
                        )
                        onReset?.let { reset ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reset_section)) },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                                onClick = { menu = false; reset() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete), color = scheme.error) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = scheme.error) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(0.5f).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


/** The last tile of a prayer time: dashed, to add a section to it. */
@Composable
private fun AddSectionTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val green = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = green.copy(alpha = 0.5f),
                    topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Add, null, tint = green, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.add_section), style = MaterialTheme.typography.labelMedium, color = green)
        }
    }
}
