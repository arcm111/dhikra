package io.github.arcm111.dhikra.ui.editor

import io.github.arcm111.dhikra.ui.components.NightEditor
import androidx.compose.material.icons.filled.Check
import io.github.arcm111.dhikra.ui.components.StepState
import io.github.arcm111.dhikra.ui.components.HeadingNodeSize
import io.github.arcm111.dhikra.ui.components.HeadingNode
import io.github.arcm111.dhikra.ui.components.StepNodeSize
import io.github.arcm111.dhikra.ui.components.StepNode
import io.github.arcm111.dhikra.ui.components.TimelineSegments
import io.github.arcm111.dhikra.ui.components.TimelineRow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import io.github.arcm111.dhikra.ui.home.EditStepCard
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.graphicsLayer
import io.github.arcm111.dhikra.data.DrawerKind
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import io.github.arcm111.dhikra.ui.components.reorderHandle
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Rect
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import io.github.arcm111.dhikra.ui.components.EditorPopupTitle
import io.github.arcm111.dhikra.ui.components.PopupAction
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.arcm111.dhikra.data.LibraryBlock
import io.github.arcm111.dhikra.data.SectionTemplate
import io.github.arcm111.dhikra.data.isPrayerItself
import io.github.arcm111.dhikra.data.withPrayerFirst
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.draw.alpha
import io.github.arcm111.dhikra.data.isGroupable
import io.github.arcm111.dhikra.data.moveOutOfGroup
import io.github.arcm111.dhikra.data.groupSteps
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.LibraryReaders
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.SectionEdit
import io.github.arcm111.dhikra.data.SharedImpact
import io.github.arcm111.dhikra.data.newId
import io.github.arcm111.dhikra.data.sharedImpact
import io.github.arcm111.dhikra.data.withCopiesOfShared
import io.github.arcm111.dhikra.ui.components.BellOffIcon
import io.github.arcm111.dhikra.ui.components.EditorPopup
import io.github.arcm111.dhikra.ui.components.PopupLabel
import io.github.arcm111.dhikra.ui.components.PopupNotice
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.components.label
import io.github.arcm111.dhikra.ui.components.accent
import io.github.arcm111.dhikra.ui.components.reorderable
import io.github.arcm111.dhikra.ui.components.rememberReorderState
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.home.label
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import io.github.arcm111.dhikra.data.NewSteps
import io.github.arcm111.dhikra.data.SectionBasket
import io.github.arcm111.dhikra.data.StepSource
import io.github.arcm111.dhikra.data.insertSteps
import io.github.arcm111.dhikra.data.withoutUnused
import io.github.arcm111.dhikra.ui.components.carryArea
import io.github.arcm111.dhikra.ui.components.carryTarget
import io.github.arcm111.dhikra.ui.components.rememberCarryState
import io.github.arcm111.dhikra.ui.library.LocalQuranLookup
import kotlinx.coroutines.launch
import io.github.arcm111.dhikra.ui.library.EntryEditorDialog
import io.github.arcm111.dhikra.ui.library.GroupEditorDialog
import io.github.arcm111.dhikra.ui.library.GroupItemsPopup
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * The section being edited and the library texts and groups changed with it — a draft: nothing is
 * stored until it is saved ([edit]).
 */
@Stable
private class SectionDraft(start: ProgramSection, val base: Library, val isNew: Boolean, val templateKind: Boolean? = null) {
    /** A template's kind: a prayer template (true), any other (false); null for a section. */
    var forPrayer by mutableStateOf(templateKind)
    val start: ProgramSection = if (templateKind == true) SectionTemplate(start, true).withPrayerFirst().section else start
    var section by mutableStateOf(this.start)

    /** Whether the step is a prayer template's own prayer: first, and there to stay. */
    fun pinned(item: ProgramItem): Boolean =
        forPrayer == true && section.items.firstOrNull()?.id == item.id && item.isPrayerItself()

    /** Makes the template a prayer template ([on]), its prayer then first, or any other. */
    fun setForPrayer(on: Boolean) {
        forPrayer = on
        if (on) section = SectionTemplate(section, true).withPrayerFirst().section
    }
    var entries by mutableStateOf(emptyMap<String, LibraryEntry>())
    var groups by mutableStateOf(emptyMap<String, LibraryGroup>())
    var blocks by mutableStateOf(emptyMap<String, LibraryBlock>())

    /** The library as the draft has it: its edited and new texts and groups in place. */
    val library: Library by derivedStateOf {
        base.merge(Library(entries.values.toList(), groups.values.toList(), blocks.values.toList()))
    }

    /** Whether a text, group or subsection of the library was changed here (a new one is not told as changed). */
    fun entryEdited(id: String): Boolean = base.entry(id)?.let { stored -> entries[id]?.let { it != stored } } == true
    fun groupEdited(id: String): Boolean = base.group(id)?.let { stored -> groups[id]?.let { it != stored } } == true
    fun blockEdited(id: String): Boolean = base.block(id)?.let { stored -> blocks[id]?.let { it != stored } } == true

    /** Whether the step is new to the section, or changed (not told in a new section: they all are). */
    fun stepEdited(item: ProgramItem): Boolean = !isNew && start.items.firstOrNull { it.id == item.id } != item

    val dirty: Boolean by derivedStateOf {
        section != start || forPrayer != templateKind || entries.any { (id, it) -> it != base.entry(id) } || groups.any { (id, it) -> it != base.group(id) } ||
            blocks.any { (id, it) -> it != base.block(id) }
    }

    fun putEntry(entry: LibraryEntry) { entries = entries + (entry.id to entry) }
    fun putGroup(group: LibraryGroup) { groups = groups + (group.id to group) }
    fun putBlock(block: LibraryBlock) { blocks = blocks + (block.id to block) }

    /**
     * Makes the heading [headingId] and its steps (up to the next heading) a library subsection, read
     * here by one step in their place — and readable by other sections.
     */
    fun makeBlock(headingId: String) = items { list ->
        val at = list.indexOfFirst { it.id == headingId }
        if (at < 0) return@items list
        val heading = list[at]
        val end = (at + 1 until list.size).firstOrNull { list[it].type == ItemType.HEADING } ?: list.size
        val block = LibraryBlock(title = heading.title.ifBlank { heading.text }, items = list.subList(at + 1, end).toList())
        putBlock(block)
        list.subList(0, at) + ProgramItem(type = ItemType.HEADING, blockId = block.id) + list.subList(end, list.size)
    }

    /** Puts the subsection read by the step [stepId] back as this section's own steps: its title and copies of its steps. */
    fun detachBlock(stepId: String) = items { list ->
        val at = list.indexOfFirst { it.id == stepId }
        val block = list.getOrNull(at)?.let { library.block(it.blockId) } ?: return@items list
        list.subList(0, at) + ProgramItem(type = ItemType.HEADING, title = block.title) +
            block.items.map { it.copy(id = newId()) } + list.subList(at + 1, list.size)
    }

    /** A step reading the subsection [blockId], right above the step [before] (else last). */
    fun insertBlock(blockId: String, before: String?) =
        upsertStep(ProgramItem(type = ItemType.HEADING, blockId = blockId), before = before)

    fun items(transform: (List<ProgramItem>) -> List<ProgramItem>) {
        // A prayer template's prayer stays, first: whatever is moved above it or takes it away.
        val pin = section.items.firstOrNull()?.takeIf(::pinned)
        val next = transform(section.items)
        section = section.copy(items = if (pin == null) next else listOf(next.firstOrNull { it.id == pin.id } ?: pin) + next.filterNot { it.id == pin.id })
    }

    /** Replaces the step, or adds it: above the step [before] when given, else at the end. */
    fun upsertStep(item: ProgramItem, before: String? = null) = items { list ->
        val index = list.indexOfFirst { it.id == item.id }
        val at = before?.let { id -> list.indexOfFirst { it.id == id } } ?: -1
        when {
            index >= 0 -> list.toMutableList().also { it[index] = item }
            at >= 0 -> list.toMutableList().also { it.add(at, item) }
            else -> list + item
        }
    }

    /** The ids of the texts, groups and subsections steps added from the panel brought to the library. */
    private var madeIds = emptySet<String>()

    /** Puts [steps] right above the step [before] (else last), with what they bring to the library. */
    fun insert(steps: NewSteps, before: String?) {
        steps.entries.forEach { if (library.entry(it.id) == null) putEntry(it) }
        steps.groups.forEach(::putGroup)
        steps.blocks.forEach(::putBlock)
        madeIds = madeIds + steps.madeIds
        items { it.insertSteps(steps.items, before) }
    }

    /** Takes the text [entryId] out of the group step [stepId], as a step right above or below it. */
    fun moveOutOfGroup(stepId: String, entryId: String, below: Boolean) {
        val result = section.items.moveOutOfGroup(stepId, entryId, below, library) ?: return
        result.group?.let(::putGroup)
        items { result.items }
    }

    /** Groups the steps [stepIds] (single texts of one collection) into a new group titled [title]. */
    fun groupSteps(stepIds: Set<String>, title: String) {
        val result = section.items.groupSteps(stepIds, title) ?: return
        result.group?.let(::putGroup)
        items { result.items }
    }

    fun moveStep(itemId: String, delta: Int) = items { list ->
        val from = list.indexOfFirst { it.id == itemId }
        val to = from + delta
        if (from < 0 || to !in list.indices) list else list.toMutableList().also { it.add(to, it.removeAt(from)) }
    }

    /** What saving stores: the section tidied up, and the texts and groups really changed or added. */
    val edit: SectionEdit
        get() = SectionEdit(
            section = section.copy(
                title = section.title.trim(),
                note = section.note.trim(),
                notices = section.notices.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() },
            ),
            entries = entries.values.filter { it != base.entry(it.id) },
            groups = groups.values.filter { it != base.group(it.id) },
            blocks = blocks.values.filter { it != base.block(it.id) },
        ).withoutUnused(madeIds)
}

/** A new section, before it is edited: added to [prayer]'s time (tied to it), or without a time. */
internal fun newSection(prayer: Prayer?, timetable: PrayerTimetable?): ProgramSection =
    ReminderDraft.of(null, prayer, timetable).applyTo(ProgramSection(title = "", icon = SectionIcons.first()), timetable)

/** What is open over the section editor. */
private sealed interface SubEditor {
    /**
     * A step to edit, or a new one ([item] null) of the kind [type] — placed above the step [before]
     * when given, else last.
     */
    data class Step(val item: ProgramItem?, val before: String? = null, val type: ItemType = ItemType.QURAN) : SubEditor
    /** A new library text, read by a new step above the step [before] (else last); [title] to start with. */
    data class NewText(val type: ItemType, val title: String, val before: String?) : SubEditor
    /** A new library group of the collection [type], written from a drawer. */
    data class NewGroup(val type: ItemType) : SubEditor
    /** A new task, from the tasks' drawer. */
    data object NewTask : SubEditor
    data class Entry(val entryId: String) : SubEditor
    /** A group's own settings (title, description, texts required). */
    data class Group(val groupId: String) : SubEditor
    /** A group's texts, read by the step [stepId], edited in their own popup. */
    data class GroupTexts(val groupId: String, val stepId: String) : SubEditor
    /** Saving: the section's name, icon and time, asked for first. */
    data object Details : SubEditor
    data object Delete : SubEditor
    data class Shared(val impact: SharedImpact) : SubEditor
    /** The name of the new group the steps [stepIds] are gathered in. */
    data class NameGroup(val stepIds: Set<String>) : SubEditor
    /** A library subsection to edit. */
    data class Block(val blockId: String) : SubEditor
    /** A library subsection to read, in a step above the step [before] (else last). */
    data class PickBlock(val before: String?) : SubEditor
}

/** A step while steps are picked to be grouped: whether it can be picked, and whether it is. */
private class StepPick(val selectable: Boolean, val selected: Boolean, val onToggle: () -> Unit)

private const val STEP_KEY = "step/"

/** The rows of the list above its steps, with no drawer open: its heading and description. */
private const val STEPS_FROM = 2

/** The room left above an open drawer: the steps' heading and the first steps. */
private val DrawerGap = 190.dp

/**
 * A section of the program — all of it — edited on a screen of its own over the program: its icon and
 * title (in the header, typed into in place), its time, description and messages, and its steps;
 * a group step shows each of its texts. Steps, texts and groups open their own small popups. It all
 * stays a draft until saved: then, when texts or groups changed are read by other sections too, it
 * says how many of their steps would change and offers to save copies for this section instead.
 */
@Composable
internal fun SectionEditPopup(
    /** The section as stored, or a new one ([isNew]). */
    initial: ProgramSection,
    isNew: Boolean,
    library: Library,
    /** All the programs, to tell what else reads a text or a group (they share the library). */
    programs: List<Program>,
    timetable: PrayerTimetable?,
    onDismiss: () -> Unit,
    onSave: (SectionEdit) -> Unit,
    /** Deletes the section (after confirmation here); null for a new one. */
    onDelete: (() -> Unit)?,
    /**
     * Edits a template instead (with no time): a prayer template (true) or any other (false), its
     * kind changeable in its details; saved by [onSaveTemplate] with the kind.
     */
    templateKind: Boolean? = null,
    onSaveTemplate: (SectionEdit, Boolean) -> Unit = { _, _ -> },
) {
    val draft = remember(initial.id) { SectionDraft(initial, library, isNew, templateKind) }
    val isTemplate = templateKind != null
    fun deliver(edit: SectionEdit) {
        if (isTemplate) onSaveTemplate(edit.copy(section = edit.section.copy(reminderMinutes = null, anchor = null)), draft.forPrayer == true)
        else onSave(edit)
    }
    val readers = remember(programs, library, initial.id) { LibraryReaders(programs, library, initial.id) }
    val blockUses = remember(programs, library) { library.blocks.associate { block -> block.id to programs.sumOf { it.blockUsages(block.id) } } }
    var sub by remember { mutableStateOf<SubEditor?>(null) }
    // A single text or a group tapped in the bar: its kinds shown there, for one to be picked.
    var choosing by remember { mutableStateOf<BarKind?>(null) }
    // The tasks written here, then the programs': the tasks' drawer lists them (tasks have no library).
    var written by remember { mutableStateOf(emptyList<ProgramItem>()) }
    val tasks = remember(programs, draft.section.items, written) {
        (written + draft.section.items + programs.flatMap { it.sections }.flatMap { it.items })
            .filter { it.type == ItemType.TASK && !it.isBlock && it.title.isNotBlank() }
            .distinctBy { it.title.trim() }
            .map { StepSource.Task(it) }
    }
    var textEditing by remember { mutableStateOf<String?>(null) }
    var titleError by remember { mutableStateOf(false) }
    // The steps picked to be grouped, while picking; null otherwise.
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    val resources = LocalResources.current
    val section = draft.section
    val done = stringResource(R.string.done)

    // What is saved: the draft, its time (when tied to a prayer) at today's prayer times.
    fun finalEdit(): SectionEdit = draft.edit.let { it.copy(section = it.section.withPrayerTimes(timetable)) }

    fun save() {
        if (section.title.isBlank()) {
            titleError = true
            return
        }
        val edit = finalEdit()
        val impact = edit.sharedImpact(library, programs)
        if (impact.isEmpty) deliver(edit) else sub = SubEditor.Shared(impact)
    }

    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val removedText = stringResource(R.string.step_removed)
    val undoText = stringResource(R.string.undo)
    val moveUpText = stringResource(R.string.move_up)
    val moveDownText = stringResource(R.string.move_down)
    val removeText = stringResource(R.string.remove_from_section)

    /** Takes the step [id] out of the section (the library keeps what it reads); undone from the snackbar. */
    fun remove(id: String) {
        val list = draft.section.items
        val at = list.indexOfFirst { it.id == id }
        if (at < 0) return
        val item = list[at]
        if (draft.pinned(item)) return
        draft.items { steps -> steps.filterNot { it.id == id } }
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(removedText, actionLabel = undoText, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) draft.items { steps ->
                if (steps.any { it.id == id }) steps else steps.toMutableList().also { it.add(at.coerceAtMost(it.size), item) }
            }
        }
    }

    // The bin, in the bar's place while a step is held: where it is in the window.
    var bin by remember { mutableStateOf<Rect?>(null) }
    val reorder = rememberReorderState(
        listState = listState,
        canMove = { from, to -> (from as String).startsWith(STEP_KEY) && (to as String).startsWith(STEP_KEY) },
        onMove = { from, to ->
            val moved = (from as String).removePrefix(STEP_KEY)
            val target = (to as String).removePrefix(STEP_KEY)
            val items = draft.section.items
            draft.moveStep(moved, items.indexOfFirst { it.id == target } - items.indexOfFirst { it.id == moved })
        },
        onRelease = { key, finger -> if (finger != null && bin?.contains(finger) == true) remove((key as String).removePrefix(STEP_KEY)) },
        isParked = { finger -> bin?.contains(finger) == true },
    )
    val holding = reorder.draggingKey != null
    val overBin = holding && reorder.finger?.let { finger -> bin?.contains(finger) } == true
    LaunchedEffect(overBin) { if (overBin) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }

    // Adding steps: the drawer of one kind while it is open; what is carried from it into the steps.
    var drawer by remember { mutableStateOf<DrawerState?>(null) }
    // Read once a drawer is first opened, then kept ready.
    var searched by remember { mutableStateOf(false) }
    val search = if (searched) rememberStepSearch(draft.library) else null
    val carry = rememberCarryState<StepSource>(listState, section.items.size) { key ->
        (key as? String)?.takeIf { it.startsWith(STEP_KEY) }?.removePrefix(STEP_KEY)
            ?.let { id -> draft.section.items.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
    }
    val quran = LocalQuranLookup.current
    // A step just added: outlined a moment, once in view.
    var flashed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(flashed) {
        if (flashed != null) {
            delay(1400)
            flashed = null
        }
    }

    /** A tap on the bar: a drawer of the library's cards (closed again by its own tile), or a step written at once. */
    fun pickKind(kind: BarKind) {
        picked = null
        val typed = kind.typed
        if (typed != null) {
            drawer = null
            choosing = null
            sub = SubEditor.Step(null, type = typed)
            return
        }
        // A single text or a group: their kinds in the bar first.
        if (kind.types.isNotEmpty()) {
            choosing = if (choosing == kind) null else kind
            return
        }
        searched = true
        choosing = null
        drawer = DrawerState(kind)
    }

    /** A kind tapped in the bar: its drawer, in the bar's place. */
    fun pickType(type: ItemType) {
        val bar = choosing ?: return
        searched = true
        drawer = DrawerState(bar).also { it.type = type }
    }

    /** Adds [steps] above the step [before] (else last), brings them into view and outlines them. */
    fun addSteps(steps: NewSteps, before: String?) {
        draft.insert(steps, before)
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        val id = steps.items.lastOrNull()?.id ?: return
        flashed = id
        scope.launch {
            // Once the list has it.
            withFrameNanos { }
            val at = draft.section.items.indexOfFirst { it.id == id }
            if (at >= 0) listState.animateScrollToItem(STEPS_FROM + at, scrollOffset = -listState.layoutInfo.viewportSize.height / 3)
        }
    }

    /** A card of the drawer into the section: the drawer goes, the section is all in sight. */
    fun addOne(source: StepSource, before: String?) {
        drawer = null
        scope.launch { addSteps(SectionBasket.single(source.withText(quran)), before) }
    }

    /** What can be done with the step [item] besides editing it: in its editor's menu. */
    fun actionsFor(item: ProgramItem): StepActions {
        val index = draft.section.items.indexOfFirst { it.id == item.id }
        val content = item.type.isContent && !item.isBlock && item.resolvedWith(draft.library) != null
        fun then(action: () -> Unit): () -> Unit = { sub = null; action() }
        return StepActions(
            contentLabel = if (item.isGroup) R.string.edit_group else R.string.edit_entry,
            onEditContent = when {
                !content -> null
                item.isGroup -> ({ sub = SubEditor.Group(item.groupId) })
                else -> ({ sub = SubEditor.Entry(item.entryId) })
            },
            onEditTexts = if (content && item.isGroup) ({ sub = SubEditor.GroupTexts(item.groupId, item.id) }) else null,
            canMoveUp = index > 0,
            canMoveDown = index in 0 until draft.section.items.lastIndex,
            onMove = { delta -> sub = null; draft.moveStep(item.id, delta) },
            onMoveToTop = then { draft.moveStep(item.id, -index) },
            onDuplicate = then {
                draft.items { list ->
                    val at = list.indexOfFirst { it.id == item.id }
                    list.toMutableList().also { it.add(at + 1, item.copy(id = newId())) }
                }
            },
            onDelete = then { remove(item.id) },
            onPickToGroup = if (item.isGroupable) then { drawer = null; picked = setOf(item.id) } else null,
            // Subsections are made among the templates only.
            onMakeBlock = if (isTemplate && item.type == ItemType.HEADING && !item.isBlock) then { draft.makeBlock(item.id) } else null,
            onDetachBlock = if (item.isBlock) then { draft.detachBlock(item.id) } else null,
            onInsertBlock = if (draft.library.blocks.isNotEmpty()) ({ sub = SubEditor.PickBlock(item.id) }) else null,
        )
    }

    // Typing in the drawer's search: it takes all the room the keyboard leaves.
    @OptIn(ExperimentalLayoutApi::class)
    val typing = WindowInsets.isImeVisible && drawer?.focused == true && carry.carried == null

    EditorPopup(
        // The whole screen: the steps above, the bar at the bottom.
        fullScreen = true,
        contentOnly = typing,
        // The section's own settings — icon, title, time — in the header, in its tile's colour; its
        // steps in the body below.
        // Its steps only: its name, icon and time are asked for on saving.
        title = {
            EditorPopupTitle(
                title = stringResource(
                    when {
                        isTemplate -> if (isNew) R.string.template_new else R.string.template_edit
                        isNew -> R.string.new_section
                        else -> R.string.edit_section
                    }
                )
            )
        },
        headerActions = {
            if (onDelete != null) {
                IconButton(onClick = { sub = SubEditor.Delete }) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete_section), tint = MaterialTheme.colorScheme.error)
                }
            }
            // Saving, at the top: first the section's name, icon and time.
            Button(
                onClick = { sub = SubEditor.Details },
                contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                modifier = Modifier.padding(horizontal = 4.dp).height(40.dp),
            ) {
                Icon(Icons.Filled.Check, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.save))
                if (draft.dirty) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiaryContainer))
                }
            }
        },
        footerButtons = false,
        onDismiss = onDismiss,
        onSave = ::save,
        dirty = draft.dirty,
        accent = sectionTone(section),
        unsavedDot = true,
        // While picking steps to group: grouping them, or not.
        actions = picked?.let { picking ->
            listOf(
                PopupAction(stringResource(R.string.group_selected, uiDigits(picking.size)), GroupIcon, enabled = picking.size >= 2) {
                    sub = SubEditor.NameGroup(picking)
                },
                PopupAction(stringResource(R.string.selection_cancel), Icons.Filled.Close) { picked = null },
            )
        } ?: emptyList(),
        // The kinds of step, at hand at the bottom whatever the scroll; the bin while a step is held.
        bottomBar = if (picked != null || (drawer != null && !holding)) null else ({
            if (holding) RemoveBin(overBin, Modifier.onGloballyPositioned { bin = it.boundsInRoot() })
            // A drawer open: in the bar's place (the bar's icons out of the way).
            else if (drawer == null) TypeBar(choosing = choosing, onPick = ::pickKind, onType = ::pickType)
        }),
        greenFooter = picked == null,
    ) {
        // The steps' numbers on the timeline, as the section shows them: a subsection's steps counted too.
        val numbers = remember(section.items, draft.library) {
            var number = 0
            section.items.map { item ->
                when {
                    item.isBlock -> { number += draft.library.block(item.blockId)?.items?.count { it.type.isTrackable } ?: 0; 0 }
                    item.type.isTrackable -> ++number
                    else -> 0
                }
            }
        }
        val stepsList: @Composable (Modifier) -> Unit = { modifier -> LazyColumn(
            state = listState,
            modifier = modifier,
            // The timeline's gutter brings its own room on the start side.
            contentPadding = PaddingValues(start = 8.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
        ) {
            item(key = "stepsHeader") {
                Column(Modifier.padding(start = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    PopupLabel(text = stringResource(R.string.steps_title, uiDigits(section.items.size)))
                    if (section.items.isNotEmpty()) {
                        Text(
                            stringResource(if (picked != null) R.string.group_select_hint else R.string.reorder_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
            }
            // The section's description, as the note on top of its steps (as in the section's page);
            // the room is the steps' while a drawer is open.
            if (section.items.isEmpty()) {
                item(key = "empty") { Box(Modifier.padding(start = 10.dp)) { EmptySection(dropping = carry.gap != null) } }
            }
            items(section.items, key = { STEP_KEY + it.id }) { item ->
                val key = STEP_KEY + item.id
                val index = section.items.indexOf(item)
                val picking = picked
                // While picking: the single texts of the collection picked first can be picked.
                val pickType = picking?.firstOrNull()?.let { id -> section.items.firstOrNull { it.id == id }?.type }
                val pick = picking?.let { chosen ->
                    StepPick(
                        selectable = item.isGroupable && (pickType == null || item.type == pickType),
                        selected = item.id in chosen,
                        onToggle = { picked = if (item.id in chosen) chosen - item.id else chosen + item.id },
                    )
                }
                // Headings, messages and subsections take the small star: not steps to do themselves.
                val star = !item.type.isTrackable
                TimelineRow(
                    segments = TimelineSegments(
                        hasTop = index > 0,
                        hasBottom = index < section.items.lastIndex,
                        topReached = false,
                        bottomReached = false,
                    ),
                    nodeCenter = when {
                        item.isBlock -> 28.dp
                        star -> 24.dp
                        else -> 32.dp
                    },
                    nodeSize = if (star) HeadingNodeSize else StepNodeSize,
                    node = { if (star) HeadingNode() else StepNode(numbers[index], StepState.Upcoming) },
                    modifier = Modifier
                        .animateItem(
                            placementSpec = if (reorder.isDragging(key)) null
                            else spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
                        )
                        // Moved by its dots at once, or anywhere on it after a long press: a scroll or a
                        // tap never moves it by mistake. Not while picking steps to group, when the steps
                        // that cannot be picked fade.
                        .then(if (pick == null && !draft.pinned(item)) Modifier.reorderable(reorder, key) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) } else Modifier)
                        .alpha(if (pick != null && !pick.selectable) 0.4f else 1f)
                        // Moving and removing without dragging, for a screen reader.
                        .semantics {
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction(moveUpText) { draft.moveStep(item.id, -1); true })
                                if (index < section.items.lastIndex) add(CustomAccessibilityAction(moveDownText) { draft.moveStep(item.id, 1); true })
                                if (!draft.pinned(item)) add(CustomAccessibilityAction(removeText) { remove(item.id); true })
                            }
                        },
                ) {
                StepCard(
                    item = item,
                    resolved = item.resolvedWith(draft.library),
                    draft = draft,
                    readers = readers,
                    uses = (blockUses[item.blockId] ?: 1).coerceAtLeast(1),
                    pick = pick,
                    flashed = flashed == item.id,
                    onEdit = {
                        // A prayer template's prayer is the prayer of wherever it is used: not written here.
                        if (!draft.pinned(item)) sub = if (item.isBlock) SubEditor.Block(item.blockId) else SubEditor.Step(item)
                    },
                    handle = {
                        if (draft.pinned(item)) PinnedMark()
                        else StepHandle(Modifier.reorderHandle(reorder, key) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) })
                    },
                    tone = sectionTone(section),
                )
                }
            }
        } }
        val open = drawer
        // Back closes the drawer first, then the bar's kinds, then the editor.
        if (open != null) BackHandler { drawer = null }
        else if (choosing != null) BackHandler { choosing = null }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().carryArea(carry)) {
            val line = MaterialTheme.colorScheme.primary
            stepsList(
                Modifier.fillMaxSize()
                    .carryTarget(carry)
                    .drawWithContent {
                        drawContent()
                        // Where what is carried would land.
                        val gap = carry.gap
                        if (gap != null && section.items.isNotEmpty()) carry.lineAt(gap)?.let { y ->
                            val side = 18.dp.toPx()
                            drawLine(line, Offset(side, y), Offset(size.width - side, y), 3.dp.toPx(), StrokeCap.Round)
                            drawCircle(line, 5.dp.toPx(), Offset(side, y))
                            drawCircle(line, 5.dp.toPx(), Offset(size.width - side, y))
                        }
                    },
            )
            if (open != null) {
                // The popup's own window's, not the screen's behind it.
                val focus = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                // As tall as leaves the first steps in sight above it; all the room while typed in.
                val height = if (typing) maxHeight else (maxHeight - DrawerGap).coerceIn(maxHeight * 0.5f, maxHeight * 0.85f)
                TypeDrawer(
                    state = open,
                    search = search,
                    carry = carry,
                    inSection = remember(section.items) {
                        section.items.flatMapTo(mutableSetOf()) {
                            listOf("entry:${it.entryId}", "group:${it.groupId}", "block:${it.blockId}", "task:${it.title.trim()}")
                        }
                    },
                    tasks = tasks,
                    library = draft.library,
                    onAdd = { addOne(it, null) },
                    onPickUp = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        keyboard?.hide()
                        focus.clearFocus()
                    },
                    onDrop = { source, gap -> addOne(source, draft.section.items.getOrNull(gap)?.id) },
                    // A subsection is only picked here: it is made among the templates.
                    onNew = if (open.bar == BarKind.BLOCK) null else ({
                        sub = when {
                            open.bar == BarKind.GROUP -> SubEditor.NewGroup(open.type)
                            open.type == ItemType.TASK -> SubEditor.NewTask
                            else -> SubEditor.NewText(open.type, open.query.trim(), null)
                        }
                    }),
                    onClose = { drawer = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(height)
                        // Out of the way while a card is carried into the section, then all in sight.
                        .graphicsLayer { translationY = if (carry.carried != null) size.height else 0f },
                )
            }
            CarriedCard(carry)
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }

    val close = { sub = null }
    // A text of a group opened from the group's texts popup: its editor over that popup.
    textEditing?.let { entryId ->
        val entry = draft.library.entry(entryId)
        if (entry == null) LaunchedEffect(Unit) { textEditing = null } else EntryEditorDialog(
            type = entry.type,
            initial = entry,
            onDismiss = { textEditing = null },
            onSave = { draft.putEntry(it); textEditing = null },
            notice = sharedNotice(readers.ofEntry(entry.id).size),
            saveLabel = done,
        )
    }
    when (val open = sub) {
        null -> Unit
        is SubEditor.Step -> ItemEditorDialog(
            initial = open.item,
            library = draft.library,
            onSaveEntry = draft::putEntry,
            onSaveGroup = draft::putGroup,
            onDismiss = close,
            onSave = { step ->
                close()
                // A new one into the section, in sight; one edited in its place.
                if (open.item == null) addSteps(NewSteps(listOf(step)), open.before) else draft.upsertStep(step)
            },
            saveLabel = done,
            newType = open.type,
            headerActions = { open.item?.let { StepActionsMenu(actionsFor(it)) } },
        )
        // Something new, written on the night (as a step is edited in the reader), then back to its
        // drawer, where it is first and marked: one tap adds it.
        is SubEditor.NewText -> NightEditor {
            EntryEditorDialog(
                type = open.type,
                initial = null,
                // A Quran text is titled by its surah once picked.
                newTitle = if (open.type == ItemType.QURAN) "" else open.title,
                onDismiss = close,
                onSave = { entry ->
                    draft.putEntry(entry)
                    drawer?.fresh = entry.id
                    drawer?.query = ""
                    close()
                },
                saveLabel = done,
            )
        }
        SubEditor.NewTask -> NightEditor {
            ItemEditorDialog(
                initial = null,
                library = draft.library,
                onSaveEntry = draft::putEntry,
                onSaveGroup = draft::putGroup,
                onDismiss = close,
                onSave = { task ->
                    written = listOf(task) + written
                    drawer?.fresh = task.title.trim()
                    drawer?.query = ""
                    close()
                },
                saveLabel = done,
                newType = ItemType.TASK,
            )
        }
        is SubEditor.NewGroup -> NightEditor { GroupEditorDialog(
            type = open.type,
            initial = null,
            library = draft.library,
            onDismiss = close,
            onSave = { group ->
                draft.putGroup(group)
                drawer?.fresh = group.id
                drawer?.query = ""
                close()
            },
            onSaveEntry = draft::putEntry,
            saveLabel = done,
        ) }
        is SubEditor.Entry -> {
            val entry = draft.library.entry(open.entryId)
            if (entry == null) LaunchedEffect(Unit) { close() } else EntryEditorDialog(
                type = entry.type,
                initial = entry,
                onDismiss = close,
                onSave = { draft.putEntry(it); close() },
                notice = sharedNotice(readers.ofEntry(entry.id).size),
                saveLabel = done,
            )
        }
        is SubEditor.Group -> {
            val group = draft.library.group(open.groupId)
            if (group == null) LaunchedEffect(Unit) { close() } else GroupEditorDialog(
                type = group.type,
                initial = group,
                library = draft.library,
                onDismiss = close,
                onSave = { draft.putGroup(it); close() },
                onSaveEntry = draft::putEntry,
                notice = sharedNotice(readers.ofGroup(group.id).size),
                saveLabel = done,
                // Its texts are edited in their own popup.
                detailsOnly = true,
            )
        }
        is SubEditor.GroupTexts -> {
            val group = draft.library.group(open.groupId)
            if (group == null) LaunchedEffect(Unit) { close() } else GroupItemsPopup(
                group = group,
                library = draft.library,
                onDismiss = close,
                onDone = { draft.putGroup(it); close() },
                onSaveEntry = draft::putEntry,
                onEditEntry = { textEditing = it },
                onMoveOut = { edited, entryId, below ->
                    draft.putGroup(edited)
                    draft.moveOutOfGroup(open.stepId, entryId, below)
                    close()
                },
                notice = sharedNotice(readers.ofGroup(group.id).size),
            )
        }
        SubEditor.Details -> SectionDetailsDialog(
            section = section,
            isNew = isNew,
            forPrayer = draft.forPrayer,
            onForPrayer = draft::setForPrayer,
            timetable = timetable,
            titleError = titleError,
            onTitle = { draft.section = draft.section.copy(title = it); titleError = false },
            onIcon = { draft.section = draft.section.copy(icon = it) },
            onTime = { draft.section = it },
            onNote = { draft.section = draft.section.copy(note = it) },
            onDismiss = close,
            onSave = ::save,
        )
        SubEditor.Delete -> AlertDialog(
            onDismissRequest = close,
            icon = { Icon(Icons.Filled.Delete, null) },
            text = { Text(stringResource(if (isTemplate) R.string.template_delete_message else R.string.delete_section_message, initial.title)) },
            confirmButton = {
                TextButton(onClick = { close(); onDelete?.invoke() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } },
        )
        is SubEditor.Block -> {
            val block = draft.library.block(open.blockId)
            if (block == null) LaunchedEffect(Unit) { close() } else BlockEditorDialog(
                block = block,
                library = draft.library,
                uses = (blockUses[block.id] ?: 1).coerceAtLeast(1),
                tone = sectionTone(section),
                onSaveEntry = draft::putEntry,
                onSaveGroup = draft::putGroup,
                onDismiss = close,
                onSave = { draft.putBlock(it); close() },
                headerActions = {
                    section.items.firstOrNull { it.isBlock && it.blockId == block.id }?.let { StepActionsMenu(actionsFor(it)) }
                },
            )
        }
        is SubEditor.PickBlock -> BlockPickerDialog(
            blocks = draft.library.blocks,
            onPick = { draft.insertBlock(it, before = open.before); close() },
            onDismiss = close,
        )
        is SubEditor.NameGroup -> NewGroupDialog(
            onDismiss = close,
            onCreate = { title ->
                draft.groupSteps(open.stepIds, title)
                picked = null
                close()
            },
        )
        is SubEditor.Shared -> SharedSaveDialog(
            impact = open.impact,
            onUpdateAll = { close(); deliver(finalEdit()) },
            onSaveCopy = {
                close()
                deliver(finalEdit().withCopiesOfShared(library, programs, copyTitle = { resources.getString(R.string.section_copy, it) }))
            },
            onDismiss = close,
        )
    }
}

/** Said in a text's or group's editor when other steps read it too; null when none does. */
@Composable
private fun sharedNotice(steps: Int): String? =
    if (steps > 0) stringResource(R.string.shared_edit_notice, uiDigits(steps)) else null

/** A grey the sections' header colours are muted towards. */
private val HeaderShade = Color(0xFF6B7470)

/**
 * The tinted top of a section's tile in the program tab — the colour of how its time is set, a little
 * muted — also the section editor's header, so the two read as the same thing.
 */
@Composable
internal fun sectionHeaderColor(section: ProgramSection): Color = tintedHeader(sectionTone(section))

/**
 * The tinted header of the program's cards (the section tiles, the editor, the day's prayer panels):
 * [tone] a little muted, at [strength] over white.
 */
@Composable
internal fun tintedHeader(tone: Color, strength: Float = 0.32f): Color =
    lerp(tone, HeaderShade, 0.35f).copy(alpha = strength).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest)

/** The colour of how a section's time is set: Madinah's clock, a prayer's very time, or otherwise. */
@Composable
internal fun sectionTone(section: ProgramSection): Color {
    val palette = LocalDhikraPalette.current
    return when {
        section.onMadinahClock -> palette.purple
        // At the prayer's very time; a time before or after it is like any other.
        section.anchor?.offsetMinutes == 0 -> palette.quran.accent
        else -> palette.dua.accent
    }
}

/**
 * The popup's header: the section's icon (a tap picks another, its small pencil says so) and its
 * title, typed into in place — underlined, with a pencil, to show it can be — and its steps' count.
 */
@Composable
private fun SectionHeader(
    section: ProgramSection,
    isNew: Boolean,
    titleError: Boolean,
    onTitle: (String) -> Unit,
    onIcon: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var picking by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            Surface(
                onClick = { picking = true },
                shape = CircleShape,
                // As on the section's tile: a pale disc, the icon in the colour of how its time is set.
                color = scheme.surfaceContainerLowest.copy(alpha = 0.75f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(sectionIcon(section.icon), stringResource(R.string.change_icon), tint = sectionTone(section), modifier = Modifier.size(24.dp))
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Edit, null, tint = scheme.onPrimary, modifier = Modifier.size(11.dp)) }
            DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                Text(
                    stringResource(R.string.section_icon),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                SectionIconGrid(
                    selected = section.icon,
                    onPick = { onIcon(it); picking = false },
                    modifier = Modifier.width(236.dp).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val line = when {
                titleError -> scheme.error
                focused -> scheme.primary
                else -> scheme.onSurfaceVariant.copy(alpha = 0.35f)
            }
            BasicTextField(
                value = section.title,
                onValueChange = onTitle,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .drawBehind {
                        val stroke = (if (focused || titleError) 2.dp else 1.dp).toPx()
                        drawLine(line, Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
                    }
                    .padding(top = 2.dp, bottom = 6.dp),
                decorationBox = { field ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (section.title.isEmpty()) {
                                Text(
                                    stringResource(R.string.section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            field()
                        }
                        if (!focused) Icon(Icons.Filled.Edit, null, tint = scheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    }
                },
            )
            if (titleError) {
                Text(
                    text = stringResource(R.string.section_empty_error),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/**
 * Saving a section: its name and icon, its time (a tap edits it) and description, confirmed before the section is
 * saved — they stay out of the way while its steps are edited. A name is needed.
 */
@Composable
private fun SectionDetailsDialog(
    section: ProgramSection,
    isNew: Boolean,
    /** A template's kind (prayer, or not), chosen here; null for a section (its time chosen instead). */
    forPrayer: Boolean?,
    onForPrayer: (Boolean) -> Unit,
    timetable: PrayerTimetable?,
    titleError: Boolean,
    onTitle: (String) -> Unit,
    onIcon: (String) -> Unit,
    onTime: (ProgramSection) -> Unit,
    onNote: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    var timing by remember { mutableStateOf(false) }
    EditorPopup(
        title = { EditorPopupTitle(title = stringResource(if (forPrayer != null) R.string.template_details else R.string.section_details)) },
        onDismiss = onDismiss,
        onSave = onSave,
        // What is typed here is the section editor's: closing keeps it, saving saves the section.
        dirty = false,
        saveNeedsChange = false,
        accent = sectionTone(section),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            SectionHeader(section = section, isNew = isNew, titleError = titleError, onTitle = onTitle, onIcon = onIcon)
            if (forPrayer == null) TimeChip(section.withPrayerTimes(timetable), onClick = { timing = true })
            else TemplateKindChoice(forPrayer, onForPrayer)
            DescriptionNote(value = section.note, onValueChange = onNote)
        }
    }
    if (timing) SectionTimeDialog(
        section = section,
        timetable = timetable,
        onDismiss = { timing = false },
        onApply = { onTime(it); timing = false },
    )
}

/** A template's kind: for after a prayer (the prayer its first step), or any other. */
@Composable
private fun TemplateKindChoice(forPrayer: Boolean, onChange: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(true to R.string.template_kind_prayer, false to R.string.template_kind_other).forEachIndexed { i, (kind, label) ->
                SegmentedButton(
                    selected = forPrayer == kind,
                    onClick = { onChange(kind) },
                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(stringResource(label), maxLines = 1) }
            }
        }
        Text(
            stringResource(if (forPrayer) R.string.template_kind_prayer_hint else R.string.template_kind_other_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The section's time, in the header: one line in its colour (grey when it has none) on a pale chip,
 * with the bell and a pencil; a tap edits it.
 */
@Composable
private fun TimeChip(section: ProgramSection, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val none = section.reminderMinutes == null
    val tone = if (none) scheme.onSurfaceVariant else sectionTone(section)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, tone.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (none) BellOffIcon else Icons.Filled.Notifications, stringResource(R.string.section_time_title), tint = tone, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                sectionTimeText(section),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.Edit, null, tint = tone.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * The section's description, as the note on top of its steps — as its page shows it: a faint ⓘ and
 * the words — typed into in place, a pencil saying so while it is not.
 */
@Composable
private fun DescriptionNote(value: String, onValueChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onSurfaceVariant
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    Surface(
        onClick = { focus.requestFocus() },
        shape = MaterialTheme.shapes.medium,
        color = if (focused) scheme.surfaceContainerLowest else Color.Transparent,
        border = BorderStroke(1.dp, if (focused) scheme.primary else scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, stringResource(R.string.section_description), tint = ink.copy(alpha = 0.55f), modifier = Modifier.padding(top = 2.dp).size(16.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ink),
                cursorBrush = SolidColor(scheme.primary),
                maxLines = 6,
                modifier = Modifier.weight(1f).focusRequester(focus).onFocusChanged { focused = it.isFocused },
                decorationBox = { field ->
                    Box {
                        if (value.isEmpty()) {
                            Text(stringResource(R.string.section_description_hint), style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.55f))
                        }
                        field()
                    }
                },
            )
            if (!focused) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Filled.Edit, null, tint = ink.copy(alpha = 0.5f), modifier = Modifier.padding(top = 2.dp).size(15.dp))
            }
        }
    }
}

/** The ⠿ dots a step is moved by: held, the step follows the finger at once (to the bin, too). */
@Composable
private fun PinnedMark() {
    Box(Modifier.size(width = 40.dp, height = 48.dp), contentAlignment = Alignment.Center) {
        Icon(
            io.github.arcm111.dhikra.ui.components.PrayerIcon,
            stringResource(R.string.template_prayer_pinned),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** A step's dots, held to move it. */
@Composable
private fun StepHandle(modifier: Modifier) {
    Box(modifier.size(width = 40.dp, height = 48.dp), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_drag_dots),
            stringResource(R.string.reorder_handle),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * A step of the section being edited, as the section shows it, with its dots at the end to move it
 * ([handle]); a tap edits it ([onEdit]) — its editor's menu does the rest. Marks tell what was changed
 * («معدّل») and what other sections read too. While steps are picked to be grouped, a check box in
 * the dots' place. Just added ([flashed]), it is outlined a moment.
 */
@Composable
private fun StepCard(
    item: ProgramItem,
    resolved: ProgramItem?,
    draft: SectionDraft,
    readers: LibraryReaders,
    /** How many sections read this step's subsection. */
    uses: Int,
    /** While steps are picked to be grouped: this one's pick; null otherwise. */
    pick: StepPick?,
    flashed: Boolean,
    onEdit: () -> Unit,
    handle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /** The section's colour: a subsection's icon takes it (its card is the same in every section). */
    tone: Color = MaterialTheme.colorScheme.primary,
) {
    val scheme = MaterialTheme.colorScheme
    val edited = draft.stepEdited(item)
    val glow by animateFloatAsState(if (flashed) 1f else 0f, tween(450), label = "stepFlash")
    val ring = scheme.primary
    val outlined = modifier.drawBehind {
        if (glow > 0f) {
            val out = 4.dp.toPx()
            drawRoundRect(
                color = ring.copy(alpha = glow),
                topLeft = Offset(-out, -out),
                size = Size(size.width + 2 * out, size.height + 2 * out),
                cornerRadius = CornerRadius(20.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
        }
    }
    val trailing: @Composable () -> Unit = if (pick != null) ({
        Box(Modifier.size(width = 48.dp, height = 48.dp), contentAlignment = Alignment.Center) {
            if (pick.selectable) Checkbox(checked = pick.selected, onCheckedChange = null)
        }
    }) else handle
    val onClick: () -> Unit = if (pick != null) ({ if (pick.selectable) pick.onToggle() }) else onEdit
    when {
        item.isBlock -> BlockStepCard(item, draft, uses, edited || draft.blockEdited(item.blockId), onClick, trailing, tone, outlined)
        item.type == ItemType.HEADING -> HeadingRow(item, edited, onClick, trailing, outlined)
        item.type == ItemType.NOTICE -> NoticeStepRow(item, edited, onClick, trailing, outlined)
        else -> {
            val content = item.type.isContent && resolved != null
            val contentEdited = content && if (item.isGroup) draft.groupEdited(item.groupId) else draft.entryEdited(item.entryId)
            val shared = when {
                !content -> 0
                item.isGroup -> readers.ofGroup(item.groupId).size
                else -> readers.ofEntry(item.entryId).size
            }
            EditStepCard(
                item = resolved ?: item,
                missing = item.type.isContent && resolved == null,
                onClick = onClick,
                modifier = outlined,
                marks = {
                    if (edited || contentEdited) {
                        MarkPill(stringResource(R.string.edited), scheme.tertiary)
                        Spacer(Modifier.width(6.dp))
                    }
                    if (shared > 0) {
                        MarkPill(stringResource(R.string.shared_with, uiDigits(shared)), scheme.secondary)
                        Spacer(Modifier.width(6.dp))
                    }
                },
                trailing = trailing,
            )
        }
    }
}

/** A heading among the steps: its words and a rule, quiet as in the section; a tap edits it. */
@Composable
private fun HeadingRow(item: ProgramItem, edited: Boolean, onClick: () -> Unit, trailing: @Composable () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.title.ifBlank { item.text }.ifBlank { stringResource(R.string.untitled) },
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(scheme.outlineVariant))
        if (edited) {
            Spacer(Modifier.width(8.dp))
            MarkPill(stringResource(R.string.edited), scheme.tertiary)
        }
        trailing()
    }
}

/** A message step: a compact line in its kind's colour — its icon and words on a soft tint. A tap edits it. */
@Composable
private fun NoticeStepRow(item: ProgramItem, edited: Boolean, onClick: () -> Unit, trailing: @Composable () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val accent = item.kind.accent()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.10f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(if (edited) 1.5.dp else 1.dp, if (edited) scheme.tertiary.copy(alpha = 0.7f) else accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(item.kind.icon, stringResource(item.kind.label), tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            )
            if (edited) {
                Spacer(Modifier.width(6.dp))
                MarkPill(stringResource(R.string.edited), scheme.tertiary)
            }
            trailing()
        }
    }
}

/**
 * A step reading a library subsection: its title, its steps' count and how many sections read it,
 * then its steps one a line. A tap edits the subsection (for every section reading it); its editor's
 * menu also puts it back as this section's own steps.
 */
@Composable
private fun BlockStepCard(
    item: ProgramItem,
    draft: SectionDraft,
    uses: Int,
    edited: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
    /** The section's colour, for the icon only. */
    tone: Color,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val block = draft.library.block(item.blockId)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(if (edited) 1.5.dp else 1.dp, if (edited) scheme.tertiary.copy(alpha = 0.7f) else accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.clickable(onClick = onClick)) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(tone.copy(alpha = 0.16f).compositeOver(scheme.surfaceContainerLowest)),
                    contentAlignment = Alignment.Center,
                ) { Icon(SubsectionIcon, null, tint = tone, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        block?.title ?: stringResource(R.string.step_missing),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (block == null) scheme.error else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (edited) {
                            MarkPill(stringResource(R.string.edited), scheme.tertiary)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            stringResource(R.string.block_summary, uiDigits(block?.items?.size ?: 0)),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (uses > 1) {
                            Spacer(Modifier.width(6.dp))
                            MarkPill(stringResource(R.string.shared_with, uiDigits(uses - 1)), scheme.secondary)
                        }
                    }
                }
                trailing()
            }
            if (block != null) {
                Column(
                    Modifier.padding(start = 60.dp, end = 14.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    block.items.forEach { step ->
                        val shown = step.resolvedWith(draft.library) ?: step
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(shown.type.icon, null, tint = shown.type.colors().accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                shown.title.ifBlank { shown.text }.ifBlank { stringResource(R.string.untitled) },
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A subsection template, opened from the program's templates — the only place they are made: [initial],
 * or a new one (null). The texts and groups written for it stay a draft until it is saved with them.
 */
@Composable
internal fun BlockTemplatePopup(
    initial: LibraryBlock?,
    library: Library,
    program: Program,
    onDismiss: () -> Unit,
    onSave: (LibraryBlock, List<LibraryEntry>, List<LibraryGroup>) -> Unit,
    /** Deletes it, once confirmed here; null for a new one. */
    onDelete: (() -> Unit)?,
) {
    val block = remember { initial ?: LibraryBlock(title = "") }
    var entries by remember { mutableStateOf(emptyMap<String, LibraryEntry>()) }
    var groups by remember { mutableStateOf(emptyMap<String, LibraryGroup>()) }
    var deleting by remember { mutableStateOf(false) }
    val places = remember(program, block.id) { program.blockPlaces(block.id) }
    BlockEditorDialog(
        block = block,
        library = remember(library, entries, groups) { library.merge(Library(entries.values.toList(), groups.values.toList())) },
        uses = places.size,
        onSaveEntry = { entries = entries + (it.id to it) },
        onSaveGroup = { groups = groups + (it.id to it) },
        onDismiss = onDismiss,
        onSave = { onSave(it, entries.values.toList(), groups.values.toList()) },
        tone = MaterialTheme.colorScheme.primary,
        isNew = initial == null,
        headerActions = {
            if (onDelete != null) IconButton(onClick = { deleting = true }) {
                Icon(Icons.Filled.Delete, stringResource(R.string.block_delete), tint = MaterialTheme.colorScheme.error)
            }
        },
    )
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        icon = { Icon(Icons.Filled.Delete, null) },
        text = {
            Text(
                if (places.isEmpty()) stringResource(R.string.block_delete_message, block.title)
                else stringResource(R.string.block_delete_used_message, block.title, places.joinToString("\n") { "• " + it.title }),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(onClick = { deleting = false; onDelete?.invoke() }) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * A library subsection, edited in a popup of its own over the section editor: its title, then its
 * steps — of any kind but a subsection (they do not nest), each a card a tap away from its editor,
 * moved up or down or removed from its menu — and, at the bottom, adding a step (its kind picked
 * first, as in a section). The header is the same for every section; only its icon takes the
 * section's colour ([tone]). Read by [uses] sections, all of which change with it.
 */
@Composable
private fun BlockEditorDialog(
    block: LibraryBlock,
    library: Library,
    uses: Int,
    onSaveEntry: (LibraryEntry) -> Unit,
    onSaveGroup: (LibraryGroup) -> Unit,
    onDismiss: () -> Unit,
    onSave: (LibraryBlock) -> Unit,
    /** The colour of the section it is edited from: the header's icon only. */
    tone: Color,
    /** A subsection being created (no steps yet). */
    isNew: Boolean = false,
    headerActions: @Composable RowScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    var title by remember { mutableStateOf(block.title) }
    var steps by remember { mutableStateOf(block.items) }
    var titleError by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<ProgramItem?>(null) }
    var picking by remember { mutableStateOf(false) }
    var newType by remember { mutableStateOf<ItemType?>(null) }

    EditorPopup(
        title = {
            EditorPopupTitle(
                title = stringResource(if (isNew) R.string.block_new_title else R.string.block_editor_title),
                subtitle = title.ifBlank { stringResource(R.string.type_subsection) },
                subtitleColor = tone,
                icon = SubsectionIcon,
                tint = tone,
            )
        },
        onDismiss = onDismiss,
        onSave = {
            if (title.isBlank()) titleError = true else onSave(block.copy(title = title.trim(), items = steps))
        },
        dirty = title.trim() != block.title || steps != block.items,
        accent = scheme.primary,
        saveLabel = stringResource(R.string.done),
        headerActions = headerActions,
        actions = listOf(PopupAction(stringResource(R.string.add_step), Icons.Filled.Add) { picking = true }),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uses > 1) {
                item(key = "shared") { PopupNotice(stringResource(R.string.block_shared_notice, uiDigits(uses))) }
            }
            item(key = "title") {
                OutlinedTextField(
                    colors = dhikraFieldColors(),
                    shape = FieldShape,
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text(stringResource(R.string.block_title)) },
                    isError = titleError,
                    supportingText = if (titleError) ({ Text(stringResource(R.string.block_title_error)) }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "stepsLabel") {
                PopupLabel(text = stringResource(R.string.steps_title, uiDigits(steps.size)))
            }
            if (steps.isEmpty()) {
                item(key = "empty") {
                    Text(stringResource(R.string.block_steps_empty), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            items(steps.size, key = { steps[it].id }) { index ->
                val step = steps[index]
                BlockStepRow(
                    step = step,
                    shown = step.resolvedWith(library) ?: step,
                    canMoveUp = index > 0,
                    canMoveDown = index < steps.lastIndex,
                    onEdit = { editingStep = step },
                    onMove = { delta -> steps = steps.toMutableList().also { it.add(index + delta, it.removeAt(index)) } },
                    onDelete = { steps = steps.toMutableList().also { it.removeAt(index) } },
                )
            }
        }
    }
    if (picking) {
        StepTypePickerDialog(
            onPick = { picked ->
                picking = false
                newType = picked
            },
            onDismiss = { picking = false },
        )
    }
    val open = editingStep
    val adding = newType
    if (open != null || adding != null) {
        val close = { editingStep = null; newType = null }
        ItemEditorDialog(
            initial = open,
            library = library,
            onSaveEntry = onSaveEntry,
            onSaveGroup = onSaveGroup,
            onDismiss = close,
            onSave = { saved ->
                if (!saved.isBlock) {
                    val at = steps.indexOfFirst { it.id == saved.id }
                    steps = if (at >= 0) steps.toMutableList().also { it[at] = saved } else steps + saved
                }
                close()
            },
            saveLabel = stringResource(R.string.done),
            newType = adding ?: ItemType.QURAN,
        )
    }
}

/** A step of the subsection being edited: its kind, title or words, repetitions, and its menu. */
@Composable
private fun BlockStepRow(
    step: ProgramItem,
    shown: ProgramItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = shown.type.colors()
    var menu by remember { mutableStateOf(false) }
    Surface(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f).compositeOver(scheme.surfaceContainerLowest)),
                contentAlignment = Alignment.Center,
            ) { Icon(shown.type.icon, stringResource(shown.type.label), tint = colors.accent, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    shown.title.ifBlank { shown.text }.ifBlank { stringResource(R.string.untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = when {
                    shown.isGroup -> stringResource(R.string.group_count, uiDigits(shown.members.size))
                    else -> stringResource(shown.type.label)
                }
                Text(detail, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
            }
            if (!shown.isGroup && step.type.isContent && step.count > 1) {
                Text(stringResource(R.string.times_count, uiDigits(step.count)), style = MaterialTheme.typography.labelLarge, color = colors.accent)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_item)) },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menu = false; onEdit() },
                    )
                    if (canMoveUp) DropdownMenuItem(
                        text = { Text(stringResource(R.string.move_up)) },
                        leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, null) },
                        onClick = { menu = false; onMove(-1) },
                    )
                    if (canMoveDown) DropdownMenuItem(
                        text = { Text(stringResource(R.string.move_down)) },
                        leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) },
                        onClick = { menu = false; onMove(1) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete), color = scheme.error) },
                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = scheme.error) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
    }
}

/** The library's subsections to pick one from, to read in a new step. */
@Composable
private fun BlockPickerDialog(blocks: List<LibraryBlock>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(SubsectionIcon, null) },
        title = { Text(stringResource(R.string.block_pick)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                blocks.forEach { block ->
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onPick(block.id) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SubsectionIcon, null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(block.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.block_summary, uiDigits(block.items.size)),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}


/** Asks the name of the new group the picked steps are gathered in. */
@Composable
private fun NewGroupDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(GroupIcon, null) },
        title = { Text(stringResource(R.string.new_group_title)) },
        text = {
            OutlinedTextField(
                colors = dhikraFieldColors(),
                shape = FieldShape,
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(title) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.new_group_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Stacked sheets: several texts gathered as one. */
internal val GroupIcon: ImageVector = materialIcon("DhikraGroup") {
    materialPath {
        moveTo(4f, 6f); lineTo(2f, 6f); lineTo(2f, 20f); curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f); lineTo(18f, 22f); lineTo(18f, 20f); lineTo(4f, 20f); close()
        moveTo(20f, 2f); lineTo(8f, 2f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f); lineTo(6f, 16f); curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f); lineTo(20f, 18f)
        curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); lineTo(22f, 4f); curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
    }
}

/** The small marks of a text or group: changed in this draft, and read by [shared] other steps. */
@Composable
private fun Marks(edited: Boolean, shared: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (edited) MarkPill(stringResource(R.string.edited), MaterialTheme.colorScheme.tertiary)
        if (shared > 0) MarkPill(stringResource(R.string.shared_with, uiDigits(shared)), MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun MarkPill(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/**
 * What can be done with a step besides editing it, in its editor's header menu: edit what it reads,
 * move it, duplicate it, group it with others, make or undo a subsection, take it out of the section.
 * Each closes the step's editor first.
 */
private class StepActions(
    val contentLabel: Int,
    val onEditContent: (() -> Unit)?,
    /** A group's texts, in their own popup. */
    val onEditTexts: (() -> Unit)?,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val onMove: (Int) -> Unit,
    val onMoveToTop: () -> Unit,
    val onDuplicate: () -> Unit,
    val onDelete: () -> Unit,
    /** Starts picking steps to group with this one; null when it cannot be grouped. */
    val onPickToGroup: (() -> Unit)?,
    /** For a heading of a template: makes it and its steps a subsection. */
    val onMakeBlock: (() -> Unit)?,
    /** For a subsection's step: puts it back as this section's own steps. */
    val onDetachBlock: (() -> Unit)?,
    /** Reads a library subsection in a step above this one. */
    val onInsertBlock: (() -> Unit)?,
)

/** A step's menu, in its editor's header ([StepActions]). */
@Composable
private fun StepActionsMenu(actions: StepActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun pick(action: () -> Unit): () -> Unit = { open = false; action() }
            actions.onEditContent?.let { MenuRow(actions.contentLabel, Icons.Outlined.Edit, pick(it)) }
            actions.onEditTexts?.let { MenuRow(R.string.group_edit_texts, Icons.Outlined.Edit, pick(it)) }
            if (actions.canMoveUp) MenuRow(R.string.move_to_top, MoveToTopIcon, pick(actions.onMoveToTop))
            if (actions.canMoveUp) MenuRow(R.string.move_up, Icons.Filled.KeyboardArrowUp, pick { actions.onMove(-1) })
            if (actions.canMoveDown) MenuRow(R.string.move_down, Icons.Filled.KeyboardArrowDown, pick { actions.onMove(1) })
            MenuRow(R.string.duplicate, Icons.Filled.Add, pick(actions.onDuplicate))
            actions.onPickToGroup?.let { MenuRow(R.string.select_to_group, GroupIcon, pick(it)) }
            actions.onMakeBlock?.let { MenuRow(R.string.block_make, SubsectionIcon, pick(it)) }
            actions.onDetachBlock?.let { MenuRow(R.string.block_detach, SubsectionIcon, pick(it)) }
            actions.onInsertBlock?.let { MenuRow(R.string.block_insert, SubsectionIcon, pick(it)) }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_from_section), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = pick(actions.onDelete),
            )
        }
    }
}

/** Two chevrons up: to the top of the section. */
private val MoveToTopIcon: ImageVector = materialIcon("DhikraMoveToTop") {
    materialPath {
        moveTo(7.41f, 18.41f); lineTo(12f, 13.83f); lineTo(16.59f, 18.41f); lineTo(18f, 17f); lineTo(12f, 11f); lineTo(6f, 17f); close()
        moveTo(7.41f, 11.41f); lineTo(12f, 6.83f); lineTo(16.59f, 11.41f); lineTo(18f, 10f); lineTo(12f, 4f); lineTo(6f, 10f); close()
    }
}

@Composable
private fun MenuRow(label: Int, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, leadingIcon = { Icon(icon, null) }, onClick = onClick)
}

/**
 * Asked on saving when texts or groups changed are read by other sections too: which ones, and how
 * many steps would change — then updating them everywhere, saving copies for this section only, or
 * going back to editing.
 */
@Composable
private fun SharedSaveDialog(impact: SharedImpact, onUpdateAll: () -> Unit, onSaveCopy: () -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Info, null) },
        title = { Text(stringResource(R.string.shared_save_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.shared_save_message, uiDigits(impact.steps)), style = MaterialTheme.typography.bodyMedium)
                impact.changes.forEach { change ->
                    val accent = change.type.colors().accent
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(change.type.icon, null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            change.title + if (change.isGroup) "  ·  " + stringResource(R.string.step_group) else "",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        MarkPill(stringResource(R.string.section_steps_count, uiDigits(change.steps)), scheme.secondary)
                    }
                }
                Text(stringResource(R.string.shared_save_hint), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = onUpdateAll, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.shared_update_all, uiDigits(impact.steps)))
                }
                OutlinedButton(onClick = onSaveCopy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.shared_save_copy)) }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.keep_editing)) }
            }
        },
    )
}
