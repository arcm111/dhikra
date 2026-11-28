package io.github.arcm111.dhikra.ui.library

import io.github.arcm111.dhikra.ui.components.PageHeader
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.ui.components.starLattice
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * A library text or group ([ref]: "entry:<id>" or "group:<id>", as [io.github.arcm111.dhikra.data.Favourites]
 * keeps them) read full screen (a screen of its own, back going back), read-only: in the header its collection and title, its favourite
 * mark (always in view), editing it, and sharing it (as words, or as a Dhikra file another phone
 * imports); below, the text in its reading style — a group's texts one after the other, each with
 * its repetitions. Closes by itself when what it shows is deleted.
 */
@Composable
internal fun LibraryItemViewer(
    ref: String,
    library: Library,
    favourite: Boolean,
    onToggleFavourite: () -> Unit,
    /** All the programs, to tell the editors how many steps read the text or group. */
    programs: List<io.github.arcm111.dhikra.data.Program>,
    onSaveEntry: (LibraryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSaveGroup: (io.github.arcm111.dhikra.data.LibraryGroup) -> Unit,
    onDeleteGroup: (String) -> Unit,
    /** Shares it as a Dhikra file; null when not offered. */
    onShareFile: (() -> Unit)?,
    onDismiss: () -> Unit,
    textScale: Float = 1f,
) {
    val id = ref.substringAfter(':')
    val group = if (ref.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    if (group == null && entry == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val type = group?.type ?: entry!!.type
    val colors = type.colors()
    val title = group?.title ?: shownTitle(entry!!, rememberSurahNames())
    val context = LocalContext.current
    val resources = LocalResources.current
    // Editing it: its editor over the view (deleting it closes the view).
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        if (group != null) {
            GroupEditorDialog(
                type = group.type,
                initial = group,
                library = library,
                usages = programs.sumOf { it.groupUsages(group.id) },
                onDismiss = { editing = false },
                onSave = { onSaveGroup(it); editing = false },
                onSaveEntry = onSaveEntry,
                onDelete = { editing = false; onDeleteGroup(group.id) },
            )
        } else {
            EntryEditorDialog(
                type = entry!!.type,
                initial = entry,
                usages = programs.sumOf { it.usages(entry.id) },
                groups = library.groupsWith(entry.id).size,
                onDismiss = { editing = false },
                onSave = { onSaveEntry(it); editing = false },
                onDelete = { editing = false; onDeleteEntry(entry.id) },
            )
        }
    }
    val shareText = {
        val words = group?.let { shareTextOf(it.title, it.description, it.items.mapNotNull { item -> library.entry(item.entryId)?.let { e -> e to item.count } }) }
            ?: shareTextOf(entry!!)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words).putExtra(Intent.EXTRA_SUBJECT, title)
        runCatching { context.startActivity(Intent.createChooser(send, resources.getString(R.string.action_share))) }
    }

    run {
        val palette = LocalDhikraPalette.current
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // Its top, on the page: its collection and title, and what can be done with it.
            PageHeader(
                title = {
                    Column(Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            stringResource(if (group != null) R.string.viewer_group else type.collectionName),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            maxLines = 1,
                        )
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                onBack = onDismiss,
                actions = {
                    IconButton(onClick = onToggleFavourite) {
                        Icon(
                            if (favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            stringResource(if (favourite) R.string.favourite_remove else R.string.favourite_add),
                            tint = colors.accent,
                        )
                    }
                    IconButton(onClick = { editing = true }) { Icon(Icons.Outlined.Edit, stringResource(R.string.action_edit)) }
                    var sharing by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { if (onShareFile == null) shareText() else sharing = true }) {
                            Icon(Icons.Outlined.Share, stringResource(R.string.action_share))
                        }
                        DropdownMenu(expanded = sharing, onDismissRequest = { sharing = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.share_as_text)) }, onClick = { sharing = false; shareText() })
                            onShareFile?.let { share ->
                                DropdownMenuItem(text = { Text(stringResource(R.string.share_as_file)) }, onClick = { sharing = false; share() })
                            }
                        }
                    }
                },
            )
            // The text, or the group's texts, read-only.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (group != null) {
                    if (group.description.isNotBlank()) {
                        item(key = "description") { Note(group.description) }
                    }
                    if (group.isChoice) {
                        item(key = "choice") {
                            Text(
                                stringResource(R.string.required_custom_hint, uiDigits(group.required)),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                            )
                        }
                    }
                    val members = group.items.mapNotNull { item -> library.entry(item.entryId)?.let { it to item.count } }
                    itemsIndexed(members, key = { _, (e, _) -> e.id }) { index, (member, count) ->
                        TextCard(member, number = index + 1, count = count, textScale = textScale)
                    }
                } else {
                    item(key = "text") { TextCard(entry!!, number = null, count = 1, textScale = textScale) }
                    if (entry!!.description.isNotBlank()) item(key = "description") { Note(entry.description) }
                }
                item(key = "bottom") { Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(8.dp)) }
            }
        }
    }
}

/** A text as read: in its collection's colours, its number and repetitions in a group, the opening line, the words. */
@Composable
private fun TextCard(entry: LibraryEntry, number: Int?, count: Int, textScale: Float) {
    val colors = entry.type.colors()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        border = if (colors.border.alpha > 0f) BorderStroke(1.dp, colors.border) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (number != null || count > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (number != null) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) { Text(uiDigits(number), style = MaterialTheme.typography.labelLarge, color = colors.accent) }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (count > 1) {
                        Text(
                            stringResource(R.string.times_count, uiDigits(count)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.widthIn(min = 32.dp),
                        )
                    }
                }
            }
            if (entry.displayOpening.isNotBlank()) {
                Text(
                    entry.displayOpening,
                    style = if (entry.type == ItemType.QURAN) ReadingStyles.quranOpening(textScale) else ReadingStyles.dua(textScale).copy(textAlign = TextAlign.Center),
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                if (entry.type == ItemType.QURAN) uiDigits(entry.text) else entry.text,
                style = readingStyle(entry.type, textScale),
                color = colors.ink,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun readingStyle(type: ItemType, scale: Float): TextStyle = when (type) {
    ItemType.QURAN -> ReadingStyles.quran(scale)
    ItemType.DHIKR -> ReadingStyles.dhikr(scale)
    else -> ReadingStyles.dua(scale)
}

/** The description of a text or group: its source, its virtue. */
@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A text as words to share: its title, opening line, text and description. */
internal fun shareTextOf(entry: LibraryEntry): String = buildString {
    append(entry.title)
    if (entry.displayOpening.isNotBlank()) append("\n\n").append(entry.displayOpening)
    append("\n\n").append(entry.text)
    if (entry.description.isNotBlank()) append("\n\n").append(entry.description)
}

/** A group as words to share: its title and description, then each text with its repetitions. */
internal fun shareTextOf(title: String, description: String, texts: List<Pair<LibraryEntry, Int>>): String = buildString {
    append(title)
    if (description.isNotBlank()) append("\n").append(description)
    texts.forEachIndexed { index, (entry, count) ->
        append("\n\n").append(index + 1).append(". ").append(entry.title)
        if (count > 1) append(" (×").append(count).append(")")
        append("\n").append(entry.text)
    }
}
