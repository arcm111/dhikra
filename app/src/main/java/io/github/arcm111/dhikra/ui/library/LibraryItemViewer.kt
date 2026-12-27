package io.github.arcm111.dhikra.ui.library

import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.foundation.layout.fillMaxHeight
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
import io.github.arcm111.dhikra.data.stepsReadingEntry
import io.github.arcm111.dhikra.data.stepsReadingGroup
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
 * its repetitions. Swiped up and down, the next or previous text (or group) of its collection, in
 * the library's order: where it stands among them in the header ("3 / 24") and on a thin bar at the
 * side, and the next and previous ones named at the ends of the page. Closes by itself when what it
 * shows is deleted.
 */
@Composable
internal fun LibraryItemViewer(
    ref: String,
    library: Library,
    /** The favourites ([io.github.arcm111.dhikra.data.Favourites] references), and marking or unmarking one. */
    favourites: List<String>,
    onToggleFavourite: (String) -> Unit,
    /** All the programs, to tell the editors how many steps read the text or group. */
    programs: List<io.github.arcm111.dhikra.data.Program>,
    onSaveEntry: (LibraryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSaveGroup: (io.github.arcm111.dhikra.data.LibraryGroup) -> Unit,
    onDeleteGroup: (String) -> Unit,
    /** Shares a text or group (its reference) as a Dhikra file; null when not offered. */
    onShareFile: ((String) -> Unit)?,
    onDismiss: () -> Unit,
    textScale: Float = 1f,
    /** From the library hub: the app's own texts and groups locked — no editing, «نسخ للتعديل» instead ([io.github.arcm111.dhikra.data.LibraryLocks]). */
    lockOriginals: Boolean = false,
) {
    // The one in view (swiped to), and the others of its collection round it, in the library's order.
    var shown by androidx.compose.runtime.saveable.rememberSaveable(ref) { mutableStateOf(ref) }
    val siblings = remember(library, shown) { siblingsOf(shown, library) }
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = siblings.indexOf(shown).coerceAtLeast(0)) { siblings.size }
    val latestSiblings by androidx.compose.runtime.rememberUpdatedState(siblings)
    androidx.compose.runtime.LaunchedEffect(pager) {
        androidx.compose.runtime.snapshotFlow { pager.currentPage }.collect { page -> latestSiblings.getOrNull(page)?.let { shown = it } }
    }
    // Edited (its title, so its place in the order, changed): kept in view.
    androidx.compose.runtime.LaunchedEffect(siblings) {
        val at = siblings.indexOf(shown)
        if (at >= 0 && at != pager.currentPage) pager.scrollToPage(at)
    }
    val id = shown.substringAfter(':')
    val group = if (shown.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    if (group == null && entry == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val type = group?.type ?: entry!!.type
    val colors = type.colors()
    val surahNames = rememberSurahNames()
    val title = group?.title ?: shownTitle(entry!!, surahNames)
    val position = siblings.indexOf(shown)
    val favourite = shown in favourites
    val context = LocalContext.current
    val resources = LocalResources.current
    // Editing it: its editor over the view (deleting it closes the view).
    var editing by remember { mutableStateOf(false) }
    // A reminder of the app's own is not copied to be changed: in the debug app it is edited itself
    // (temporarily, to curate the default reminders), elsewhere it is only read.
    val reminder = group == null && entry?.reminder == true
    val unlockedDefaults = reminder &&
        LocalContext.current.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
    val locked = lockOriginals && io.github.arcm111.dhikra.data.LibraryLocks.isLocked(shown) && !unlockedDefaults
    // A locked one copied: the copy's editor (nothing kept unless saved), the copy shown once saved.
    var copying by remember { mutableStateOf(false) }
    if (copying) {
        val copyTitle = { t: String -> resources.getString(R.string.section_copy, t) }
        if (group != null) {
            val copy = remember(group.id) { io.github.arcm111.dhikra.data.LibraryLocks.copyOf(group, copyTitle) }
            GroupEditorDialog(
                type = copy.type,
                initial = copy,
                library = library,
                onDismiss = { copying = false },
                onSave = { onSaveGroup(it); copying = false; shown = io.github.arcm111.dhikra.data.Favourites.group(it.id) },
                onSaveEntry = onSaveEntry,
            )
        } else {
            val copy = remember(entry!!.id) { io.github.arcm111.dhikra.data.LibraryLocks.copyOf(entry, copyTitle) }
            EntryEditorDialog(
                type = copy.type,
                initial = copy,
                reminder = copy.reminder,
                onDismiss = { copying = false },
                onSave = { onSaveEntry(it); copying = false; shown = io.github.arcm111.dhikra.data.Favourites.entry(it.id) },
            )
        }
    }
    if (editing) {
        if (group != null) {
            GroupEditorDialog(
                type = group.type,
                initial = group,
                library = library,
                usages = programs.stepsReadingGroup(group.id, library),
                onDismiss = { editing = false },
                onSave = { onSaveGroup(it); editing = false },
                onSaveEntry = onSaveEntry,
                onDelete = { editing = false; onDeleteGroup(group.id) },
            )
        } else {
            EntryEditorDialog(
                type = entry!!.type,
                initial = entry,
                usages = programs.stepsReadingEntry(entry.id, library),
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
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // Its top, on the page: its collection and title, and what can be done with it.
            PageHeader(
                title = {
                    Column(Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            stringResource(if (group != null) R.string.viewer_group else type.collectionName) +
                                if (siblings.size > 1 && position >= 0) {
                                    "  ·  " + stringResource(R.string.viewer_position, uiDigits(position + 1), uiDigits(siblings.size))
                                } else "",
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
                    IconButton(onClick = { onToggleFavourite(shown) }) {
                        Icon(
                            if (favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            stringResource(if (favourite) R.string.favourite_remove else R.string.favourite_add),
                            tint = colors.accent,
                        )
                    }
                    if (locked && reminder) {
                        Icon(
                            Icons.Filled.Lock,
                            stringResource(R.string.hub_locked),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 12.dp).size(16.dp),
                        )
                    } else if (locked) {
                        // The app's own: copied to edit.
                        androidx.compose.material3.TextButton(onClick = { copying = true }) {
                            Icon(Icons.Filled.Lock, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.hub_copy_edit), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        IconButton(onClick = { editing = true }) { Icon(Icons.Outlined.Edit, stringResource(R.string.action_edit)) }
                    }
                    var sharing by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { if (onShareFile == null) shareText() else sharing = true }) {
                            Icon(Icons.Outlined.Share, stringResource(R.string.action_share))
                        }
                        DropdownMenu(expanded = sharing, onDismissRequest = { sharing = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.share_as_text)) }, onClick = { sharing = false; shareText() })
                            onShareFile?.let { share ->
                                DropdownMenuItem(text = { Text(stringResource(R.string.share_as_file)) }, onClick = { sharing = false; share(shown) })
                            }
                        }
                    }
                },
            )
            // The text, or the group's texts, read-only; swiped past its end (a short pull is
            // enough), the next one; and where it stands among them, on a thin bar at the side.
            Box(Modifier.fillMaxSize()) {
                androidx.compose.foundation.pager.VerticalPager(
                    state = pager,
                    key = { siblings.getOrElse(it) { it } },
                    flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(state = pager, snapPositionalThreshold = 0.15f),
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    siblings.getOrNull(page)?.let {
                        ItemPage(
                            it,
                            library,
                            textScale,
                            previous = siblings.getOrNull(page - 1)?.let { ref -> titleOf(ref, library, surahNames) },
                            next = siblings.getOrNull(page + 1)?.let { ref -> titleOf(ref, library, surahNames) },
                        )
                    }
                }
                if (siblings.size > 1) PositionBar(pager, colors.accent, Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

/**
 * The texts of [ref]'s collection, or its groups, in the library's order (the random reminders
 * apart, as the library shows them), as references; [ref] alone when it can't be found.
 */
internal fun siblingsOf(ref: String, library: Library): List<String> {
    val id = ref.substringAfter(':')
    library.group(id)?.takeIf { ref.startsWith("group:") }?.let { group ->
        return library.groupsOfType(group.type).map { io.github.arcm111.dhikra.data.Favourites.group(it.id) }
    }
    val entry = library.entry(id)?.takeIf { !ref.startsWith("group:") } ?: return listOf(ref)
    val texts = if (entry.reminder) library.reminders else library.ofType(entry.type)
    return texts.map { io.github.arcm111.dhikra.data.Favourites.entry(it.id) }.takeIf { ref in it } ?: listOf(ref)
}

/** The title [ref] is shown by (a group's, a text's: a Quran reminder's its surah and ayat). */
@Composable
private fun titleOf(ref: String, library: Library, surahNames: Map<Int, String>): String? {
    val id = ref.substringAfter(':')
    if (ref.startsWith("group:")) return library.group(id)?.title
    return library.entry(id)?.let { shownTitle(it, surahNames) }
}

/**
 * Where the page in view stands among them all: a thin track at the side, its thumb as long as one
 * page's share of it, moving as the pages are swiped.
 */
@Composable
private fun PositionBar(pager: androidx.compose.foundation.pager.PagerState, accent: Color, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier.padding(end = 3.dp, top = 24.dp, bottom = 24.dp).width(4.dp).fillMaxHeight(0.6f)) {
        val count = pager.pageCount.coerceAtLeast(1)
        val thumb = (size.height / count).coerceAtLeast(18.dp.toPx())
        val at = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, (count - 1).toFloat())
        val top = if (count > 1) at / (count - 1) * (size.height - thumb) else 0f
        val r = androidx.compose.ui.geometry.CornerRadius(size.width / 2)
        drawRoundRect(accent.copy(alpha = 0.15f), cornerRadius = r)
        drawRoundRect(accent.copy(alpha = 0.7f), topLeft = androidx.compose.ui.geometry.Offset(0f, top), size = androidx.compose.ui.geometry.Size(size.width, thumb), cornerRadius = r)
    }
}

/** The previous or next one, named at an end of the page, an arrow the way to swipe. */
@Composable
private fun NeighbourHint(text: String, up: Boolean, accent: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (up) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            null,
            tint = accent.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One text or group ([ref]) as read, scrolling on its own; the [previous] and [next] ones named at its ends. */
@Composable
private fun ItemPage(ref: String, library: Library, textScale: Float, previous: String?, next: String?) {
    val id = ref.substringAfter(':')
    val group = if (ref.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    if (group == null && entry == null) return
    val colors = (group?.type ?: entry!!.type).colors()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        previous?.let { item(key = "previous") { NeighbourHint(stringResource(R.string.viewer_previous, it), up = false, accent = colors.accent) } }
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
            // A reminder shows its ayat alone (an old description it may still carry is not shown).
            if (!entry!!.reminder && entry.description.isNotBlank()) item(key = "description") { Note(entry.description) }
        }
        next?.let { item(key = "next") { NeighbourHint(stringResource(R.string.viewer_next, it), up = true, accent = colors.accent) } }
        item(key = "bottom") { Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(8.dp)) }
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
    if (!entry.reminder && entry.description.isNotBlank()) append("\n\n").append(entry.description)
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
