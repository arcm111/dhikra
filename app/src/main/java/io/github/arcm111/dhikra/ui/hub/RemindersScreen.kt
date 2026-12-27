package io.github.arcm111.dhikra.ui.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryLocks
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.stepsReadingEntry
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.ReminderIcon
import io.github.arcm111.dhikra.ui.components.SearchBox
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.EditStepCard
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.library.EmptyText
import io.github.arcm111.dhikra.ui.library.EntryEditorDialog
import io.github.arcm111.dhikra.ui.library.rememberSurahNames
import io.github.arcm111.dhikra.ui.library.remindersAccent
import io.github.arcm111.dhikra.ui.library.shownTitle

/**
 * The reminders' texts (ayat of the Quran shown at random times), a screen of their own from the
 * library: searched, each opened full screen; a + to add one.
 */
@Composable
internal fun RemindersScreen(state: UiState, actions: HomeActions, onBack: () -> Unit) {
    val library = state.library
    val surahNames = rememberSurahNames()
    var query by rememberSaveable { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LibraryEntry?>(null) }
    val key = ArabicText.searchKey(query.trim())
    val shown = remember(library, key) {
        library.reminders.filter { key.isEmpty() || ArabicText.searchKey(it.title + " " + it.text).contains(key) }
    }
    // Temporarily: the debug app lets the app's own reminders be edited, to curate the defaults.
    val unlockedDefaults = LocalContext.current.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
    fun editable(entry: LibraryEntry) = !LibraryLocks.isLockedEntry(entry.id) || unlockedDefaults

    Scaffold(
        topBar = {
            PageHeader(
                title = stringResource(R.string.reminders_title),
                onBack = onBack,
                below = {
                    SearchBox(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(R.string.search),
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Filled.Add, stringResource(R.string.reminder_add))
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (shown.isEmpty()) item(key = "empty") { EmptyText(if (key.isEmpty()) R.string.reminders_empty else R.string.no_results) }
            items(shown, key = { it.id }) { entry ->
                ReminderCard(
                    entry = entry,
                    title = shownTitle(entry, surahNames),
                    onOpen = { actions.onOpenItem(Favourites.entry(entry.id)) },
                    // The app's own reminders are kept as they are; in the debug app, for now, they
                    // can be changed too (the changes then go into the app's default reminders).
                    onEdit = if (editable(entry)) ({ editing = entry }) else null,
                )
            }
        }
    }

    // A reminder: ayat of the Quran, so no kind to choose.
    if (adding) EntryEditorDialog(
        type = ItemType.QURAN,
        initial = null,
        reminder = true,
        onDismiss = { adding = false },
        onSave = { actions.onSaveEntry(it); adding = false },
    )
    editing?.let { entry ->
        EntryEditorDialog(
            type = entry.type,
            initial = entry,
            reminder = true,
            usages = state.libraryReaders.stepsReadingEntry(entry.id, library),
            groups = library.groupsWith(entry.id).size,
            onDismiss = { editing = null },
            onSave = { actions.onSaveEntry(it); editing = null },
            onDelete = { actions.onDeleteEntry(entry.id); editing = null },
        )
    }
}

/**
 * A reminder as a card, as the section shows its steps: a box of the reminders' gold with their
 * bell, its surah and ayat, then its first words; a tap opens it, the pencil ([onEdit]) edits it.
 */
@Composable
private fun ReminderCard(entry: LibraryEntry, title: String, onOpen: () -> Unit, onEdit: (() -> Unit)?) {
    val words = remember(entry.text) { entry.text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }
    EditStepCard(
        item = ProgramItem(id = entry.id, type = entry.type, title = title, text = entry.text, entryId = entry.id),
        missing = false,
        onClick = onOpen,
        icon = ReminderIcon,
        label = words,
        panel = remindersAccent(),
    ) {
        if (onEdit != null) {
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, stringResource(R.string.edit_entry), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            Icon(
                Icons.Filled.Lock,
                stringResource(R.string.hub_locked),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 14.dp).size(16.dp),
            )
        }
    }
}
