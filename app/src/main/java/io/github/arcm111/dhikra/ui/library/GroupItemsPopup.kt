package io.github.arcm111.dhikra.ui.library

import io.github.arcm111.dhikra.ui.components.PopupAction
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.GroupItem
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.ProgramJson
import io.github.arcm111.dhikra.ui.components.EditorPopup
import io.github.arcm111.dhikra.ui.components.EditorPopupTitle
import io.github.arcm111.dhikra.ui.components.PopupNotice
import io.github.arcm111.dhikra.ui.components.reorderable
import io.github.arcm111.dhikra.ui.components.rememberReorderState
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.uiDigits

/** The usual repeat counts, offered under the count's stepper. */
internal val CountPresets = listOf(1, 3, 7, 10, 33, 34, 100)

/**
 * The texts of a group, edited in a popup of their own over the section editor (where they are only
 * listed): each one a card with its number, title and opening words — a tap opens the text — and,
 * on its own line, its repetitions as a clear stepper. Cards are held and dragged to reorder (or
 * moved from their menu, which also takes a text out of the group, as a step above or below it, or
 * removes it); texts are added from the collection or written new. Nothing is kept until "Done".
 */
@Composable
internal fun GroupItemsPopup(
    group: LibraryGroup,
    library: Library,
    onDismiss: () -> Unit,
    /** The texts as edited, and the number of them required (0: all). */
    onDone: (LibraryGroup) -> Unit,
    /** A text edited or written here, kept with the section's draft. */
    onSaveEntry: (LibraryEntry) -> Unit,
    /** Opens the text [entryId] in its editor (over this popup). */
    onEditEntry: (String) -> Unit,
    /**
     * Takes the text [entryId] out of the group, as a step above it or ([below]) under it, once
     * the group as edited here ([edited]) is kept; null when not offered.
     */
    onMoveOut: ((edited: LibraryGroup, entryId: String, below: Boolean) -> Unit)? = null,
    /** Something to know at the top: the group is read by other steps too. */
    notice: String? = null,
) {
    var items by rememberSaveable(stateSaver = GroupItemsListSaver) { mutableStateOf(group.items) }
    var adding by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    val type = group.type
    val accent = type.surfaceAccent()

    fun edited(): LibraryGroup = group.copy(items = items, required = group.required.takeIf { it in 1 until items.size } ?: 0)

    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val reorder = rememberReorderState(
        listState = listState,
        canMove = { from, to -> (from as String).startsWith(ITEM_KEY) && (to as String).startsWith(ITEM_KEY) },
        onMove = { from, to ->
            val moved = (from as String).removePrefix(ITEM_KEY)
            val target = (to as String).removePrefix(ITEM_KEY)
            val fromIndex = items.indexOfFirst { it.entryId == moved }
            val toIndex = items.indexOfFirst { it.entryId == target }
            if (fromIndex >= 0 && toIndex >= 0) items = items.toMutableList().also { it.add(toIndex, it.removeAt(fromIndex)) }
        },
    )

    EditorPopup(
        title = {
            EditorPopupTitle(
                title = stringResource(R.string.group_texts_title),
                subtitle = group.title,
                subtitleColor = accent,
            )
        },
        onDismiss = onDismiss,
        onSave = { if (items.isNotEmpty()) onDone(edited()) },
        saveEnabled = items.isNotEmpty(),
        dirty = items != group.items,
        accent = accent,
        saveLabel = stringResource(R.string.done),
        actions = listOf(PopupAction(stringResource(R.string.group_add_text), Icons.Filled.Add) { adding = true }),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            notice?.let { text -> item(key = "notice") { PopupNotice(text) } }
            item(key = "hint") {
                Text(
                    stringResource(if (items.size > 1) R.string.group_texts_hint else R.string.group_texts_hint_one),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.group_items_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            itemsIndexed(items, key = { _, item -> ITEM_KEY + item.entryId }) { index, item ->
                val key = ITEM_KEY + item.entryId
                GroupTextCard(
                    number = index + 1,
                    entry = library.entry(item.entryId),
                    accent = accent,
                    container = type.colors().container,
                    count = item.count,
                    onCountChange = { count -> items = items.map { if (it.entryId == item.entryId) it.copy(count = count) else it } },
                    onEdit = { onEditEntry(item.entryId) },
                    canMoveUp = index > 0,
                    canMoveDown = index < items.lastIndex,
                    onMove = { delta ->
                        val to = index + delta
                        if (to in items.indices) items = items.toMutableList().also { it.add(to, it.removeAt(index)) }
                    },
                    onMoveOut = onMoveOut?.let { move -> { below: Boolean -> move(edited(), item.entryId, below) } },
                    onRemove = { items = items.filterNot { it.entryId == item.entryId } },
                    modifier = Modifier
                        .animateItem(
                            placementSpec = if (reorder.isDragging(key)) null
                            else spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
                        )
                        .reorderable(reorder, key) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                )
            }
        }
    }

    if (adding) {
        AddGroupTextDialog(
            library = library,
            group = group.copy(items = items),
            onDismiss = { adding = false },
            onPick = { entryId -> items = items + GroupItem(entryId); adding = false },
            onWrite = { adding = false; writing = true },
        )
    }
    if (writing) {
        EntryEditorDialog(
            type = type,
            initial = null,
            onDismiss = { writing = false },
            onSave = { entry ->
                onSaveEntry(entry)
                items = items + GroupItem(entry.id)
                writing = false
            },
            saveLabel = stringResource(R.string.done),
        )
    }
}

private const val ITEM_KEY = "text/"

/** Keeps the texts being edited across recreation, as "count:entryId" strings. */
private val GroupItemsListSaver = androidx.compose.runtime.saveable.listSaver<List<GroupItem>, String>(
    save = { items -> items.map { "${it.count}:${it.entryId}" } },
    restore = { saved -> saved.map { GroupItem(entryId = it.substringAfter(':'), count = it.substringBefore(':').toInt()) } },
)

/**
 * A text of the group being edited: in its header, its number and title (a tap edits the text) and
 * its menu; in its body, the whole text (with its opening line); under it, its repetitions on a
 * stepper of their own.
 */
@Composable
private fun GroupTextCard(
    number: Int,
    entry: LibraryEntry?,
    accent: Color,
    container: Color,
    count: Int,
    onCountChange: (Int) -> Unit,
    onEdit: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onMoveOut: ((below: Boolean) -> Unit)?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEdit)
                    .background(container)
                    .padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_drag_handle),
                    stringResource(R.string.reorder_handle),
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f).compositeOver(scheme.surfaceContainerLowest)),
                    contentAlignment = Alignment.Center,
                ) { Text(uiDigits(number), style = MaterialTheme.typography.labelLarge, color = accent) }
                Spacer(Modifier.width(10.dp))
                Text(
                    entry?.title ?: stringResource(R.string.untitled),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Filled.Edit, stringResource(R.string.edit_entry), tint = accent.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                TextCardMenu(canMoveUp, canMoveDown, onMove, onMoveOut, onRemove)
            }
            // The whole text, as it is read (a tap edits it too).
            if (entry != null) {
                Column(
                    Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (entry.displayOpening.isNotBlank()) {
                        Text(
                            entry.displayOpening,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(entry.previewText, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                    if (entry.description.isNotBlank()) {
                        Text(entry.description, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }
            HorizontalDivider(color = accent.copy(alpha = 0.15f))
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.repetitions), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                CountStepper(count = count, accent = accent, onCountChange = onCountChange)
            }
        }
    }
}

/**
 * A repeat count, plainly editable: − and + round the count in an outlined pill, and a tap on the
 * count itself opens the usual counts (with its arrow saying so).
 */
@Composable
internal fun CountStepper(
    count: Int,
    accent: Color,
    onCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Stands for several counts that differ: a dash until one is chosen for all. */
    mixed: Boolean = false,
) {
    var presets by remember { mutableStateOf(false) }
    val decrease = stringResource(R.string.decrease)
    val increase = stringResource(R.string.increase)
    val countLabel = stringResource(R.string.repetitions_value, uiDigits(count))
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onCountChange((count - 1).coerceAtLeast(1)) },
                enabled = count > 1,
                modifier = Modifier.size(40.dp).semantics { contentDescription = decrease },
            ) { Text("−", fontSize = 22.sp, color = if (count > 1) accent else accent.copy(alpha = 0.3f)) }
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { presets = true }
                        .semantics { contentDescription = countLabel }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "×" + if (mixed) "–" else uiDigits(count),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 36.dp),
                    )
                    Icon(Icons.Filled.ArrowDropDown, null, tint = accent, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = presets, onDismissRequest = { presets = false }) {
                    CountPresets.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text("×" + uiDigits(preset)) },
                            trailingIcon = if (preset == count && !mixed) ({ Icon(Icons.Filled.Check, null, tint = accent) }) else null,
                            onClick = { onCountChange(preset); presets = false },
                        )
                    }
                }
            }
            IconButton(
                onClick = { onCountChange((count + 1).coerceAtMost(ProgramJson.MAX_COUNT)) },
                modifier = Modifier.size(40.dp).semantics { contentDescription = increase },
            ) { Text("+", fontSize = 22.sp, color = accent) }
        }
    }
}

/** A text's menu in the texts popup: move it, take it out of the group, or remove it. */
@Composable
private fun TextCardMenu(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onMoveOut: ((below: Boolean) -> Unit)?,
    onRemove: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.text_actions)) }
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
            if (onMoveOut != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_out_above)) },
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, null) },
                    onClick = { open = false; onMoveOut(false) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_out_below)) },
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) },
                    onClick = { open = false; onMoveOut(true) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_from_group), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onRemove() },
            )
        }
    }
}

/** Adding a text to the group: one of the collection's not in it yet (searchable), or a new one. */
@Composable
internal fun AddGroupTextDialog(
    library: Library,
    group: LibraryGroup,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onWrite: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val accent = group.type.surfaceAccent()
    val available = library.ofType(group.type).filter { entry -> group.items.none { it.entryId == entry.id } }
    val key = ArabicText.searchKey(query)
    val shown = if (key.isEmpty()) available else available.filter { it.matches(key) }
    EditorPopup(
        title = { EditorPopupTitle(title = stringResource(R.string.group_add_text), subtitle = stringResource(group.type.collectionName), subtitleColor = accent) },
        onDismiss = onDismiss,
        // Picking adds at once: nothing to save, only to close.
        onSave = null,
        dirty = false,
        accent = accent,
        actions = listOf(PopupAction(stringResource(R.string.add_entry), Icons.Filled.Add, onClick = onWrite)),
        bottomBar = if (available.size > 4) ({ Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { SearchField(query) { query = it } } }) else null,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (available.isEmpty()) {
                item(key = "none") {
                    Text(stringResource(R.string.group_all_added), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(shown, key = { it.id }) { entry ->
                AvailableEntryRow(entry = entry, accent = accent, onAdd = { onPick(entry.id) })
            }
            item(key = "end") { Spacer(Modifier.height(4.dp)) }
        }
    }
}
