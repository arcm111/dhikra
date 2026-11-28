package io.github.arcm111.dhikra.ui.home

import io.github.arcm111.dhikra.ui.components.FieldShape
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.usages
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.library.CountStepper
import io.github.arcm111.dhikra.ui.components.GoldInk
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * A step of the reader edited in place, on its own night background: what can be changed is framed
 * in gold — the text's title, words (not a Quran passage's: its words are the Mushaf's), source and
 * note, how many times it is read, a group's texts required, a task's title, details and
 * instructions — under a gold «تعديل» mark; at the bottom, a split Cancel | Save button where the
 * reader's button was. Saving changes the library text (wherever it is read: said when it is
 * shared), the group and the section's step; cancelling leaves everything as it was.
 */
@Composable
internal fun ReaderEditScreen(
    section: ProgramSection,
    step: ProgramItem,
    /** The text shown: a group's, or the step itself. */
    text: ProgramItem,
    state: UiState,
    actions: HomeActions,
    topInset: Dp,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val library = state.library
    val programs = state.libraryReaders
    // The step as stored in the program (not inside a subsection or the favourites): its own note and count.
    val stored = state.program.section(section.id)?.items?.firstOrNull { it.id == step.id }
    val entry = library.entry(text.entryId)
    val group = if (step.isGroup) library.group(step.groupId) else null
    val member = group?.items?.firstOrNull { it.entryId == text.entryId }
    val quran = entry?.type == ItemType.QURAN

    var title by rememberSaveable { mutableStateOf(entry?.title ?: stored?.title.orEmpty()) }
    var words by rememberSaveable { mutableStateOf(if (entry != null) entry.text else stored?.text.orEmpty()) }
    var source by rememberSaveable { mutableStateOf(entry?.description.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(stored?.note.orEmpty()) }
    var instructions by rememberSaveable { mutableStateOf(stored?.instructions.orEmpty().joinToString("\n")) }
    var count by rememberSaveable { mutableIntStateOf(member?.count ?: stored?.count ?: 1) }
    var required by rememberSaveable { mutableIntStateOf(group?.required ?: 0) }
    // The group itself, edited here too: its title, description and texts (order, repetitions).
    var groupTitle by rememberSaveable { mutableStateOf(group?.title.orEmpty()) }
    var groupDescription by rememberSaveable { mutableStateOf(group?.description.orEmpty()) }
    var groupItems by remember { mutableStateOf(group?.items.orEmpty()) }
    var addingText by remember { mutableStateOf(false) }
    var writingText by remember { mutableStateOf(false) }
    val task = step.type == ItemType.TASK

    fun save() {
        if (entry != null) {
            val changed = entry.copy(
                title = title.trim().ifEmpty { entry.title },
                text = if (quran) entry.text else words.trim().ifEmpty { entry.text },
                description = source.trim(),
            )
            if (changed != entry) actions.onSaveEntry(changed)
        }
        if (group != null && groupItems.isNotEmpty()) {
            val changed = group.copy(
                title = groupTitle.trim().ifEmpty { group.title },
                description = groupDescription.trim(),
                items = groupItems,
                required = required.takeIf { it in 1 until groupItems.size } ?: 0,
            )
            if (changed != group) actions.onSaveGroup(changed)
        }
        if (stored != null) {
            val changed = when {
                task -> stored.copy(
                    title = title.trim(),
                    text = words.trim(),
                    note = note.trim(),
                    instructions = instructions.lines().map { it.trim() }.filter { it.isNotEmpty() },
                )
                group != null -> stored.copy(note = note.trim())
                else -> stored.copy(note = note.trim(), count = count)
            }
            if (changed != stored) actions.onEditProgram { it.upsertItem(section.id, changed) }
        }
        onClose()
    }

    Column(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .imePadding()
            .padding(top = topInset),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Shared texts change wherever they are read: said before anything is typed.
            val shared = entry?.let { programs.usages(it.id) + library.groupsWith(it.id).size } ?: 0
            if (shared > 1) EditNotice(stringResource(R.string.reader_edit_shared, uiDigits(shared)))
            if (entry != null || task) {
                EditField(title, { title = it }, stringResource(R.string.reader_edit_title), singleLine = true)
            }
            when {
                quran -> EditNotice(stringResource(R.string.reader_edit_quran))
                entry != null || task -> EditField(
                    value = words,
                    onValueChange = { words = it },
                    label = stringResource(if (task) R.string.reader_edit_details else R.string.reader_field_text),
                    style = if (task) MaterialTheme.typography.bodyLarge else ReadingStyles.dua(state.textScale).copy(textAlign = TextAlign.Start),
                    minLines = if (task) 2 else 4,
                )
            }
            if (task) {
                EditField(instructions, { instructions = it }, stringResource(R.string.reader_edit_instructions), minLines = 3)
            }
            if (entry != null) {
                EditField(source, { source = it }, stringResource(R.string.reader_edit_source), minLines = 2)
            }
            // How many times it is read: the group's count for this text, or the step's.
            if (!task && stored != null && group == null) {
                EditRow(stringResource(R.string.repetitions)) { CountStepper(count = count, accent = MustardLight, onCountChange = { count = it }) }
            }
            // The group: its title and description, the texts required, and its texts in a list.
            if (group != null) {
                EditHeading(stringResource(R.string.reader_edit_group_heading))
                EditField(groupTitle, { groupTitle = it }, stringResource(R.string.group_title), singleLine = true)
                EditField(groupDescription, { groupDescription = it }, stringResource(R.string.entry_description), minLines = 2)
                if (groupItems.size > 1) {
                    RequiredRow(required = required, size = groupItems.size, onChange = { required = it })
                }
                groupItems.forEachIndexed { index, item ->
                    GroupTextRow(
                        number = index + 1,
                        title = library.entry(item.entryId)?.title ?: stringResource(R.string.untitled),
                        count = item.count,
                        shown = item.entryId == text.entryId,
                        onCountChange = { c -> groupItems = groupItems.map { if (it.entryId == item.entryId) it.copy(count = c) else it } },
                        onMove = { delta ->
                            val to = index + delta
                            if (to in groupItems.indices) groupItems = groupItems.toMutableList().also { it.add(to, it.removeAt(index)) }
                        },
                        canMoveUp = index > 0,
                        canMoveDown = index < groupItems.lastIndex,
                        // The text shown stays (it is the one being edited); a group keeps one text at least.
                        onRemove = if (item.entryId != text.entryId && groupItems.size > 1) ({ groupItems = groupItems - item }) else null,
                    )
                }
                androidx.compose.material3.TextButton(onClick = { addingText = true }) {
                    Icon(Icons.Filled.Add, null, tint = MustardLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.group_add_text), color = MustardLight)
                }
            }
            if (stored != null && step.type != ItemType.HEADING) {
                EditField(note, { note = it }, stringResource(R.string.reader_edit_note), minLines = 2)
            }
            Spacer(Modifier.height(8.dp))
        }
        SplitSaveCancel(onCancel = onClose, onSave = ::save, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).widthIn(max = 640.dp))
    }
    if (addingText && group != null) {
        io.github.arcm111.dhikra.ui.library.AddGroupTextDialog(
            library = library,
            group = group.copy(items = groupItems),
            onDismiss = { addingText = false },
            onPick = { entryId -> groupItems = groupItems + io.github.arcm111.dhikra.data.GroupItem(entryId); addingText = false },
            onWrite = { addingText = false; writingText = true },
        )
    }
    if (writingText && group != null) {
        io.github.arcm111.dhikra.ui.library.EntryEditorDialog(
            type = group.type,
            initial = null,
            onDismiss = { writingText = false },
            onSave = { entry ->
                actions.onSaveEntry(entry)
                groupItems = groupItems + io.github.arcm111.dhikra.data.GroupItem(entry.id)
                writingText = false
            },
        )
    }
}

/** A heading between the editor's parts (the text, then its group). */
@Composable
private fun EditHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MustardLight,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * A text of the group in the editor: its number and title (the one on screen marked), its
 * repetitions on a stepper, moving it up or down and taking it out of the group.
 */
@Composable
private fun GroupTextRow(
    number: Int,
    title: String,
    count: Int,
    shown: Boolean,
    onCountChange: (Int) -> Unit,
    onMove: (Int) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRemove: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (shown) MustardLight.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(if (shown) 1.5.dp else 1.dp, MustardLight.copy(alpha = if (shown) 0.9f else 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(MustardLight.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) { Text(uiDigits(number), style = MaterialTheme.typography.labelLarge, color = MustardLight) }
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (shown) FontWeight.SemiBold else null,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.IconButton(onClick = { onMove(-1) }, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), tint = Color.White.copy(alpha = if (canMoveUp) 0.85f else 0.25f))
                }
                androidx.compose.material3.IconButton(onClick = { onMove(1) }, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), tint = Color.White.copy(alpha = if (canMoveDown) 0.85f else 0.25f))
                }
                if (onRemove != null) {
                    androidx.compose.material3.IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Close, stringResource(R.string.remove_from_group), tint = Color.White.copy(alpha = 0.7f))
                    }
                } else {
                    Spacer(Modifier.width(36.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 36.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.repetitions), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                CountStepper(count = count, accent = MustardLight, onCountChange = onCountChange)
            }
        }
    }
}

/** The gold mark in the top bar while a step is being edited. */
@Composable
internal fun EditingBadge(modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MustardLight)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Edit, null, tint = GoldInk, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.reader_editing), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = GoldInk)
    }
}

/** A field of the editor, on the night: light text, framed in gold while typed into, softly otherwise. */
@Composable
private fun EditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    singleLine: Boolean = false,
    minLines: Int = 1,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        textStyle = style,
        singleLine = singleLine,
        minLines = minLines,
        shape = FieldShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White.copy(alpha = 0.92f),
            focusedBorderColor = MustardLight,
            unfocusedBorderColor = MustardLight.copy(alpha = 0.45f),
            focusedLabelColor = MustardLight,
            unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
            cursorColor = MustardLight,
            // A shade lighter than the green, as the app's other fields are than what they sit on.
            focusedContainerColor = Color.White.copy(alpha = 0.12f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** A line of the editor: its label, and what changes it (a stepper, a choice). */
@Composable
private fun EditRow(label: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.04f),
        border = BorderStroke(1.dp, MustardLight.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
            content()
        }
    }
}

/** A group's texts required: all of them, or some (the reader choosing which). */
@Composable
private fun RequiredRow(required: Int, size: Int, onChange: (Int) -> Unit) {
    val custom = required in 1 until size
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.04f),
        border = BorderStroke(1.dp, MustardLight.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.choose_title), style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MustardLight,
                    activeContentColor = GoldInk,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = Color.White.copy(alpha = 0.85f),
                    activeBorderColor = MustardLight,
                    inactiveBorderColor = MustardLight.copy(alpha = 0.45f),
                )
                SegmentedButton(selected = !custom, onClick = { onChange(0) }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = colors) {
                    Text(stringResource(R.string.required_all))
                }
                SegmentedButton(selected = custom, onClick = { if (!custom) onChange(size - 1) }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = colors) {
                    Text(stringResource(R.string.required_custom))
                }
            }
            if (custom) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.choose_of, uiDigits(required), uiDigits(size)),
                        style = MaterialTheme.typography.titleSmall,
                        color = MustardLight,
                        modifier = Modifier.weight(1f),
                    )
                    CountStepper(count = required, accent = MustardLight, onCountChange = { onChange(it.coerceIn(1, size - 1)) })
                }
            }
        }
    }
}

/** Something to know before editing, on the night: an info line in soft gold. */
@Composable
private fun EditNotice(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MustardLight.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Info, null, tint = MustardLight, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
    }
}

/**
 * Cancel and Save as one split button, where the reader's own button is: cancel quiet on the start
 * half, save in gold on the end half.
 */
@Composable
internal fun SplitSaveCancel(onCancel: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, MustardLight),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) {
        Row(Modifier.fillMaxSize()) {
            Surface(onClick = onCancel, color = Color.Transparent, modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Close, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cancel), style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
            Box(Modifier.width(1.5.dp).fillMaxHeight().background(MustardLight))
            Surface(onClick = onSave, color = MustardLight, modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, null, tint = GoldInk, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.save), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = GoldInk)
                }
            }
        }
    }
}
