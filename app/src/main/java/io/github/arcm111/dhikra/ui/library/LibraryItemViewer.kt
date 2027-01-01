package io.github.arcm111.dhikra.ui.library

import io.github.arcm111.dhikra.ui.hub.shelfRows
import io.github.arcm111.dhikra.ui.hub.ShelfRow
import io.github.arcm111.dhikra.data.categoryOf
import io.github.arcm111.dhikra.data.LibraryCategory
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryLocks
import io.github.arcm111.dhikra.data.Shelf
import io.github.arcm111.dhikra.data.reads
import io.github.arcm111.dhikra.data.readsGroup
import io.github.arcm111.dhikra.data.shelf
import io.github.arcm111.dhikra.data.stepsReadingEntry
import io.github.arcm111.dhikra.data.stepsReadingGroup
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.NightInk
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.ui.home.SwipeHint
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.hub.shelf
import io.github.arcm111.dhikra.ui.hub.tabName
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlinx.coroutines.launch

/**
 * A library text or group ([ref]: "entry:<id>" or "group:<id>", as [Favourites] keeps them) read full
 * screen on the night of a section's steps, by their reader ([StepReader]): its title on top, its notes
 * under it, a long text cut into pages and a group's texts swiped sideways. On the bar its favourite
 * mark, and a menu with the rest: editing it (the app's own are copied to be edited, see
 * [LibraryLocks]) and sharing it, as words or as a Dhikra file another phone imports. Nothing scrolls
 * up or down: a swipe up opens the collection's cards ([ItemsSheet]), to pick another. Closes by
 * itself when what it shows is deleted.
 */
@Composable
internal fun LibraryItemViewer(
    ref: String,
    state: UiState,
    actions: HomeActions,
    /** Shares a text or group (its reference) as a Dhikra file. */
    onShareFile: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val library = state.library
    val programs = state.libraryReaders
    // The one in view (picked from the cards).
    var shown by rememberSaveable(ref) { mutableStateOf(ref) }
    var listOpen by rememberSaveable { mutableStateOf(false) }
    val id = shown.substringAfter(':')
    val group = if (shown.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    if (group == null && entry == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val surahNames = rememberSurahNames()
    val title = group?.title ?: shownTitle(entry!!, surahNames)
    val context = LocalContext.current
    val resources = LocalResources.current
    // Editing it: its editor over the view (deleting it closes the view).
    var editing by remember { mutableStateOf(false) }
    // A reminder of the app's own is not copied to be changed: in the debug app it is edited itself
    // (temporarily, to curate the default reminders), elsewhere it is only read.
    val reminder = group == null && entry?.reminder == true
    val unlockedDefaults = reminder &&
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val locked = LibraryLocks.isLocked(shown) && !unlockedDefaults
    // A locked one copied: the copy's editor (nothing kept unless saved), the copy shown once saved.
    var copying by remember { mutableStateOf(false) }
    if (copying) {
        val copyTitle = { t: String -> resources.getString(R.string.section_copy, t) }
        if (group != null) {
            val copy = remember(group.id) { LibraryLocks.copyOf(group, copyTitle) }
            GroupEditorDialog(
                type = copy.type,
                initial = copy,
                library = library,
                onDismiss = { copying = false },
                onSave = { actions.onSaveGroup(it); copying = false; shown = Favourites.group(it.id) },
                onSaveEntry = actions.onSaveEntry,
            )
        } else {
            val copy = remember(entry!!.id) { LibraryLocks.copyOf(entry, copyTitle) }
            EntryEditorDialog(
                type = copy.type,
                initial = copy,
                reminder = copy.reminder,
                onDismiss = { copying = false },
                onSave = { actions.onSaveEntry(it); copying = false; shown = Favourites.entry(it.id) },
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
                onSave = { actions.onSaveGroup(it); editing = false },
                onSaveEntry = actions.onSaveEntry,
                onDelete = { editing = false; actions.onDeleteGroup(group.id) },
            )
        } else {
            EntryEditorDialog(
                type = entry!!.type,
                initial = entry,
                usages = programs.stepsReadingEntry(entry.id, library),
                groups = library.groupsWith(entry.id).size,
                onDismiss = { editing = false },
                onSave = { actions.onSaveEntry(it); editing = false },
                onDelete = { editing = false; actions.onDeleteEntry(entry.id) },
            )
        }
    }
    val shareText = {
        val words = group?.let { shareTextOf(it.title, it.description, it.items.mapNotNull { item -> library.entry(item.entryId)?.let { e -> e to item.count } }) }
            ?: shareTextOf(entry!!)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words).putExtra(Intent.EXTRA_SUBJECT, title)
        runCatching { context.startActivity(Intent.createChooser(send, resources.getString(R.string.action_share))) }
    }

    // The library's item as the one step of a section, for the reader (a Quran reminder by its surah and ayat, without the description it may carry).
    val section = remember(shown, library, title) {
        Favourites.section(listOf(shown), library, title).let { s ->
            s.copy(items = s.items.map { if (entry?.reminder == true) it.copy(title = title, source = "") else it })
        }
    }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    val swipeUp = remember(threshold) { SwipeUp(threshold) { listOpen = true } }
    key(shown) {
        StepReader(
            section = section,
            startId = Favourites.STEP_PREFIX + shown,
            state = state,
            actions = actions,
            onClose = { onDismiss() },
            readOnly = true,
            showCounts = true,
            readOnlyActions = {
                val favourite = shown in state.favourites
                IconButton(onClick = { actions.onToggleFavourite(shown) }) {
                    Icon(
                        if (favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        stringResource(if (favourite) R.string.favourite_remove else R.string.favourite_add),
                        tint = if (favourite) MustardLight else NightInk,
                    )
                }
                var open by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more), tint = NightInk) }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        // (The app's own reminders are only read.)
                        if (!(locked && reminder)) DropdownMenuItem(
                            text = { Text(stringResource(if (locked) R.string.hub_copy_edit else R.string.action_edit_short)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = { open = false; if (locked) copying = true else editing = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_as_text)) },
                            leadingIcon = { Icon(Icons.Outlined.Share, null) },
                            onClick = { open = false; shareText() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_as_file)) },
                            leadingIcon = { Icon(io.github.arcm111.dhikra.ui.components.ScrollIcon, null) },
                            onClick = { open = false; onShareFile(shown) },
                        )
                    }
                }
            },
            // The way to the cards, for a tap too.
            readOnlyFooter = {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { listOpen = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) { SwipeHint(stringResource(R.string.viewer_all)) }
            },
            modifier = Modifier.nestedScroll(swipeUp),
        )
    }
    if (listOpen) {
        ItemsSheet(
            shown = shown,
            state = state,
            onToggleFavourite = actions.onToggleFavourite,
            onPick = { shown = it },
            onDismiss = { listOpen = false },
            surahNames = surahNames,
        )
    }
}

/** Notices a swipe up of more than [threshold], or a quick one, that nothing under the finger scrolls with; once per swipe. */
private class SwipeUp(private val threshold: Float, private val onSwipe: () -> Unit) : NestedScrollConnection {
    private var pulled = 0f
    private var fired = false

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) {
            pulled = (pulled - available.y).coerceAtLeast(0f)
            if (!fired && pulled > threshold) {
                fired = true
                onSwipe()
            }
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!fired && available.y < -1_500f) onSwipe()
        pulled = 0f
        fired = false
        return Velocity.Zero
    }
}

/**
 * The cards of the collection [shown] is of, over the reader, as the library tab lists them (the
 * reminders on their own): the user's own, then the app's, the one shown outlined and in view. A tap
 * shows another.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemsSheet(
    shown: String,
    state: UiState,
    onToggleFavourite: (String) -> Unit,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    surahNames: Map<Int, String>,
) {
    val library = state.library
    val id = shown.substringAfter(':')
    val entry = if (shown.startsWith("group:")) null else library.entry(id)
    val type = entry?.type ?: library.group(id)?.type ?: return
    val reminders = entry?.reminder == true
    val items = remember(library, type, reminders) {
        if (reminders) library.reminders.map { Favourites.entry(it.id) }.partition { !LibraryLocks.isLocked(it) }.let { (mine, app) -> Shelf(mine, app) }
        else library.shelf(type)
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val categoryOf: ((String) -> LibraryCategory?)? = if (reminders) null else library::categoryOf
    val at = remember(items) { shelfRows(items, categoryOf).indexOfFirst { it is ShelfRow.Card && it.item == shown } }
    // (A little of the one before it in view.)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (at - 1).coerceAtLeast(0))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.background) {
        Text(
            stringResource(if (reminders) R.string.reminders_title else type.tabName),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 4.dp).semantics { heading() },
        )
        LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), modifier = Modifier.fillMaxWidth()) {
            shelf(items, itemKey = { it }, categoryOf = categoryOf) { ref ->
                val itemId = ref.substringAfter(':')
                Box(Modifier.padding(bottom = 10.dp)) {
                    LibraryCard(
                        ref = ref,
                        library = library,
                        favourite = ref in state.favourites,
                        onToggleFavourite = { onToggleFavourite(ref) },
                        onClick = {
                            onPick(ref)
                            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
                        },
                        inProgram = if (ref.startsWith("group:")) state.libraryReaders.readsGroup(itemId, library) else state.libraryReaders.reads(itemId, library),
                        surahNames = surahNames,
                        modifier = if (ref == shown) Modifier.border(BorderStroke(2.dp, type.colors().accent), MaterialTheme.shapes.large) else Modifier,
                    )
                }
            }
        }
    }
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
