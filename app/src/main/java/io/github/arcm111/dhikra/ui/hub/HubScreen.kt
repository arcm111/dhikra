package io.github.arcm111.dhikra.ui.hub

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import io.github.arcm111.dhikra.data.stepsReadingEntry
import io.github.arcm111.dhikra.data.stepsReadingGroup
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.ui.home.EditStepCard
import io.github.arcm111.dhikra.ui.library.remindersAccent
import io.github.arcm111.dhikra.ui.components.ReminderIcon
import androidx.compose.foundation.layout.ColumnScope
import io.github.arcm111.dhikra.ui.components.HeaderSearchField
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.LibraryLocks
import io.github.arcm111.dhikra.data.reads
import io.github.arcm111.dhikra.data.readsGroup
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.BeadsIcon
import io.github.arcm111.dhikra.ui.components.BookmarkFilledIcon
import io.github.arcm111.dhikra.ui.components.DropIcon
import io.github.arcm111.dhikra.ui.components.FavouriteIcon
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.library.EntryEditorDialog
import io.github.arcm111.dhikra.ui.library.GroupEditorDialog
import io.github.arcm111.dhikra.ui.library.collectionName
import io.github.arcm111.dhikra.ui.library.shownTitle
import io.github.arcm111.dhikra.ui.library.rememberSurahNames
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * «المجموعات»: one place for the adhkar and du'a — the user's (their own and the app's), Hisn
 * al-Muslim, the purification and prayer guide, and the reminders (the Quran has a tab of its own).
 * On top a search through the texts, then the sections, the favourites first. The app's own texts (the built-in ones, Hisn al-Muslim's) are
 * locked: copied, the copy is the user's to edit ([LibraryLocks]).
 */
@Composable
fun HubScreen(
    state: UiState,
    actions: HomeActions,
    onBack: () -> Unit,
    onOpenHisn: () -> Unit,
    onOpenGuide: () -> Unit,
    /** A library text or group ([Favourites] reference), full screen. */
    onOpenItem: (String) -> Unit,
    /** In the main view's tab: its header (given what goes under its title), in place of the page's own. */
    header: (@Composable (below: @Composable ColumnScope.() -> Unit) -> Unit)? = null,
) {
    // The page shown: the hub's own (null), or the texts (by their filter).
    var textsFilter by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = textsFilter != null) { textsFilter = null }
    val filter = textsFilter
    if (filter != null) {
        HubTextsPage(state, actions, filter, onFilter = { textsFilter = it }, onBack = { textsFilter = null }, onOpen = onOpenItem)
    } else {
        HubHome(state, onBack, onOpenHisn, onOpenGuide, onFavourites = actions.onOpenFavourites, onTexts = { textsFilter = it }, onOpen = onOpenItem, header = header)
    }
}

/** The texts' filters: all, a collection's, the groups, the reminders. */
internal const val FILTER_ALL = "all"
internal const val FILTER_GROUPS = "groups"
internal const val FILTER_REMINDERS = "reminders"

@Composable
private fun HubHome(
    state: UiState,
    onBack: () -> Unit,
    onOpenHisn: () -> Unit,
    onOpenGuide: () -> Unit,
    onFavourites: () -> Unit,
    onTexts: (String) -> Unit,
    onOpen: (String) -> Unit,
    header: (@Composable (below: @Composable ColumnScope.() -> Unit) -> Unit)? = null,
) {
    val library = state.library
    val surahNames = rememberSurahNames()
    var query by rememberSaveable { mutableStateOf("") }
    val favourites = state.favourites.count { refExists(it, library) }

    // In the tab: the search on the green header; on the page of its own, atop the list.
    Scaffold(topBar = {
        if (header != null) header { HeaderSearchField(query, stringResource(R.string.hub_search), { query = it }, Modifier.padding(horizontal = 16.dp)) }
        else PageHeader(title = stringResource(R.string.hub_title), onBack = onBack)
    }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (header == null) item(key = "search") { SearchField(query, stringResource(R.string.hub_search)) { query = it } }
            val key = ArabicText.searchKey(query.trim())
            if (key.isNotEmpty()) {
                val foundTexts = searchTexts(library, key)
                if (foundTexts.isEmpty()) item(key = "none") { Muted(stringResource(R.string.no_results)) }
                if (foundTexts.isNotEmpty()) {
                    item(key = "h-texts") { Heading(stringResource(R.string.hub_my_texts)) }
                    items(foundTexts.take(20), key = { "t" + it }) { ref -> RefCard(ref, state, surahNames, onOpen) }
                }
                return@LazyColumn
            }
            // The sections.
            item(key = "h-sections") { Heading(stringResource(R.string.hub_sections)) }
            item(key = "sections") {
                val own = library.entries.count { !it.reminder } + library.groups.size
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubCard(
                        title = stringResource(R.string.favourites_title),
                        line = if (favourites > 0) stringResource(R.string.hub_count, uiDigits(favourites)) else stringResource(R.string.favourites_subtitle),
                        icon = FavouriteIcon,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onFavourites,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionCard(stringResource(R.string.hub_my_texts), stringResource(R.string.hub_count, uiDigits(own)), BeadsIcon, ItemType.DHIKR.colors().accent, Modifier.weight(1f)) { onTexts(FILTER_ALL) }
                        SectionCard(stringResource(R.string.hisn_source), stringResource(R.string.hub_hisn_note), ItemType.DUA.icon, ItemType.DUA.colors().accent, Modifier.weight(1f), onClick = onOpenHisn)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionCard(stringResource(R.string.guide_title), stringResource(R.string.hub_guide_note), DropIcon, MaterialTheme.colorScheme.primary, Modifier.weight(1f), onClick = onOpenGuide)
                        SectionCard(stringResource(R.string.reminders_title), stringResource(R.string.hub_count, uiDigits(library.reminders.size)), ReminderIcon, remindersAccent(), Modifier.weight(1f)) { onTexts(FILTER_REMINDERS) }
                    }
                }
            }
        }
    }
}

/** The library's texts and groups whose title or words hold [key] (a search key), as references. */
private fun searchTexts(library: io.github.arcm111.dhikra.data.Library, key: String): List<String> =
    library.entries.filter { ArabicText.searchKey(it.title + " " + it.text).contains(key) }.map { Favourites.entry(it.id) } +
        library.groups.filter { ArabicText.searchKey(it.title + " " + it.description).contains(key) }.map { Favourites.group(it.id) }

private fun refExists(ref: String, library: io.github.arcm111.dhikra.data.Library): Boolean {
    val id = ref.substringAfter(':')
    return if (ref.startsWith("group:")) library.group(id) != null else library.entry(id) != null
}

/**
 * The texts (a collection's, all, the groups or the reminders: [filter]) under chips to switch,
 * a search; each a card — locked (the app's own: «نسخ للتعديل») or the user's (to edit) — opened
 * full screen; a + to add a text, a group or a reminder.
 */
@Composable
private fun HubTextsPage(
    state: UiState,
    actions: HomeActions,
    filter: String,
    onFilter: (String) -> Unit,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val library = state.library
    val resources = LocalResources.current
    val surahNames = rememberSurahNames()
    var query by rememberSaveable(filter) { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var newEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    var newGroupType by remember { mutableStateOf<ItemType?>(null) }
    var pickingReminder by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    var editingGroup by remember { mutableStateOf<LibraryGroup?>(null) }
    val types = listOf(ItemType.DHIKR, ItemType.DUA, ItemType.QURAN)
    val key = ArabicText.searchKey(query.trim())
    val refs = remember(library, filter, key) {
        val entries = when (filter) {
            FILTER_ALL -> types.flatMap { library.ofType(it) }.sortedBy { ArabicText.searchKey(it.title) }
            FILTER_GROUPS -> emptyList()
            FILTER_REMINDERS -> library.reminders
            else -> library.ofType(ItemType.fromKey(filter))
        }.filter { key.isEmpty() || ArabicText.searchKey(it.title + " " + it.text).contains(key) }
        val groups = when (filter) {
            FILTER_ALL, FILTER_GROUPS -> types.flatMap { library.groupsOfType(it) }
            FILTER_REMINDERS -> emptyList()
            else -> library.groupsOfType(ItemType.fromKey(filter))
        }.filter { key.isEmpty() || ArabicText.searchKey(it.title + " " + it.description).contains(key) }
        groups.map { Favourites.group(it.id) } + entries.map { Favourites.entry(it.id) }
    }
    val copyTitle = { title: String -> resources.getString(R.string.section_copy, title) }
    // Temporarily: the debug app lets the app's own reminders be edited, to curate the defaults.
    val unlockedDefaults = LocalContext.current.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0

    Scaffold(
        topBar = { PageHeader(title = stringResource(if (filter == FILTER_REMINDERS) R.string.reminders_title else R.string.hub_my_texts), onBack = onBack) },
        floatingActionButton = {
            Box {
                // On the reminders: straight to a new one (ayat of the Quran, the only kind); elsewhere, what to add.
                FloatingActionButton(
                    onClick = { if (filter == FILTER_REMINDERS) pickingReminder = true else adding = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(Icons.Filled.Add, stringResource(R.string.hub_add))
                }
                DropdownMenu(expanded = adding, onDismissRequest = { adding = false }) {
                    run {
                        types.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.hub_add_text, stringResource(type.collectionName))) },
                                leadingIcon = { Icon(type.icon, null, tint = type.colors().accent) },
                                onClick = { adding = false; newEntry = LibraryEntry(type = type, title = "", text = "") },
                            )
                        }
                        val groupType = types.firstOrNull { it.key == filter } ?: ItemType.DHIKR
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.hub_add_group)) },
                            onClick = { adding = false; newGroupType = groupType },
                        )
                        DropdownMenuItem(text = { Text(stringResource(R.string.hub_add_reminder)) }, onClick = { adding = false; pickingReminder = true })
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "search") { SearchField(query, stringResource(R.string.hub_search)) { query = it } }
            if (filter != FILTER_REMINDERS) {
                item(key = "chips") {
                    val chips = listOf(FILTER_ALL to stringResource(R.string.hub_all)) +
                        types.map { it.key to stringResource(it.collectionName) } +
                        listOf(FILTER_GROUPS to stringResource(R.string.hub_groups))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        chips.forEach { (k, label) -> FilterChip(selected = k == filter, onClick = { onFilter(k) }, label = { Text(label) }) }
                    }
                }
            }
            if (refs.isEmpty()) item(key = "empty") { Muted(stringResource(if (key.isEmpty()) R.string.hub_empty else R.string.no_results)) }
            if (filter == FILTER_REMINDERS) items(refs, key = { it }) { ref ->
                val entry = library.entry(ref.substringAfter(':')) ?: return@items
                ReminderCard(
                    entry = entry,
                    title = shownTitle(entry, surahNames),
                    onOpen = { onOpen(ref) },
                    // The app's own reminders are kept as they are; in the debug app, for now, they
                    // can be changed too (the changes then go into the app's default reminders).
                    onEdit = if (!LibraryLocks.isLocked(ref) || unlockedDefaults) ({ editingEntry = entry }) else null,
                )
            } else items(refs, key = { it }) { ref ->
                val id = ref.substringAfter(':')
                val locked = LibraryLocks.isLocked(ref)
                RefCard(
                    ref, state, surahNames, onOpen,
                    trailing = {
                        if (locked) {
                            TextButton(onClick = {
                                if (ref.startsWith("group:")) library.group(id)?.let { editingGroup = LibraryLocks.copyOf(it, copyTitle) }
                                else library.entry(id)?.let { editingEntry = LibraryLocks.copyOf(it, copyTitle) }
                            }) { Text(stringResource(R.string.hub_copy_edit), style = MaterialTheme.typography.labelMedium) }
                        } else {
                            IconButton(onClick = {
                                if (ref.startsWith("group:")) editingGroup = library.group(id) else editingEntry = library.entry(id)
                            }) { Icon(Icons.Outlined.Edit, stringResource(R.string.edit_entry), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    },
                )
            }
        }
    }

    // Adding: a text (of a collection), a group, a reminder (its kind first).
    newEntry?.let { blank ->
        EntryEditorDialog(type = blank.type, initial = null, onDismiss = { newEntry = null }, onSave = { actions.onSaveEntry(it); newEntry = null })
    }
    newGroupType?.let { type ->
        GroupEditorDialog(
            type = type, initial = null, library = library,
            onDismiss = { newGroupType = null },
            onSave = { actions.onSaveGroup(it); newGroupType = null },
            onSaveEntry = actions.onSaveEntry,
        )
    }
    if (pickingReminder) {
        // A reminder: ayat of the Quran, so no kind to choose.
        LaunchedEffect(Unit) { pickingReminder = false; editingEntry = LibraryEntry(type = ItemType.QURAN, title = "", text = "", reminder = true) }
    }
    // Editing the user's own (or a copy of the app's, new until saved).
    editingEntry?.let { entry ->
        val existing = library.entry(entry.id) != null
        EntryEditorDialog(
            type = entry.type,
            initial = entry.takeIf { existing || entry.title.isNotEmpty() || entry.text.isNotEmpty() },
            reminder = entry.reminder,
            usages = state.libraryReaders.stepsReadingEntry(entry.id, library),
            groups = library.groupsWith(entry.id).size,
            onDismiss = { editingEntry = null },
            onSave = { saved -> actions.onSaveEntry(if (existing || entry.title.isNotEmpty() || entry.text.isNotEmpty()) saved else saved.copy(reminder = entry.reminder)); editingEntry = null },
            onDelete = if (existing && (!LibraryLocks.isLockedEntry(entry.id) || (unlockedDefaults && entry.reminder))) ({ actions.onDeleteEntry(entry.id); editingEntry = null }) else null,
        )
    }
    editingGroup?.let { group ->
        val existing = library.group(group.id) != null
        GroupEditorDialog(
            type = group.type, initial = group, library = library,
            usages = state.libraryReaders.stepsReadingGroup(group.id, library),
            onDismiss = { editingGroup = null },
            onSave = { actions.onSaveGroup(it); editingGroup = null },
            onSaveEntry = actions.onSaveEntry,
            onDelete = if (existing && !LibraryLocks.isLockedGroup(group.id)) ({ actions.onDeleteGroup(group.id); editingGroup = null }) else null,
        )
    }
}

@Composable
private fun SearchField(value: String, hint: String, onChange: (String) -> Unit) =
    io.github.arcm111.dhikra.ui.components.SearchBox(value = value, onValueChange = onChange, placeholder = hint)

@Composable
private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp, start = 4.dp))

@Composable
private fun Muted(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))

/** A section of the hub: its icon, name and a line about it. */
@Composable
private fun SectionCard(title: String, line: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = modifier.heightIn(min = 104.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(line, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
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

/** A text or group of the library as a card: its collection's mark, title, first words and badges; [trailing] at its end. */
@Composable
private fun RefCard(ref: String, state: UiState, surahNames: Map<Int, String>, onOpen: (String) -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val library = state.library
    val id = ref.substringAfter(':')
    val group = if (ref.startsWith("group:")) library.group(id) else null
    val entry = if (group == null) library.entry(id) else null
    if (group == null && entry == null) return
    val type = group?.type ?: entry!!.type
    val title = group?.title ?: shownTitle(entry!!, surahNames)
    val line = group?.let { stringResource(R.string.hub_group_line, uiDigits(it.items.size)) } ?: entry!!.text.lineSequence().firstOrNull().orEmpty()
    val inProgram = if (group != null) state.libraryReaders.readsGroup(id, library) else state.libraryReaders.reads(id, library)
    HubCard(
        title = title,
        line = line,
        icon = type.icon,
        accent = type.colors().accent,
        locked = LibraryLocks.isLocked(ref),
        badge = if (inProgram) stringResource(R.string.hub_in_program) else null,
        onClick = { onOpen(ref) },
        trailing = trailing,
    )
}

@Composable
private fun HubCard(
    title: String,
    line: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    locked: Boolean = false,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (locked) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Lock, stringResource(R.string.hub_locked), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                    }
                }
                if (line.isNotBlank()) {
                    Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                badge?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(top = 2.dp))
                }
            }
            trailing?.invoke()
        }
    }
}
