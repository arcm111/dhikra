package io.github.arcm111.dhikra.ui.hub

import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.LazyRow
import io.github.arcm111.dhikra.ui.library.label
import io.github.arcm111.dhikra.data.categoryOf
import io.github.arcm111.dhikra.data.byCategory
import io.github.arcm111.dhikra.data.ShelfCategory
import io.github.arcm111.dhikra.data.LibraryCategory
import io.github.arcm111.dhikra.data.Library
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.LibraryLocks
import io.github.arcm111.dhikra.data.Shelf
import io.github.arcm111.dhikra.data.ShelfFilter
import io.github.arcm111.dhikra.data.ShelfKind
import io.github.arcm111.dhikra.data.ShelfSource
import io.github.arcm111.dhikra.data.TemplateItem
import io.github.arcm111.dhikra.data.reads
import io.github.arcm111.dhikra.data.readsGroup
import io.github.arcm111.dhikra.data.shelf
import io.github.arcm111.dhikra.data.stepsReadingGroup
import io.github.arcm111.dhikra.data.templateShelf
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.FilterIcon
import io.github.arcm111.dhikra.ui.components.HeaderSearchField
import io.github.arcm111.dhikra.ui.components.SearchBoxHeight
import io.github.arcm111.dhikra.ui.components.SearchBoxShape
import io.github.arcm111.dhikra.ui.components.IconTabs
import io.github.arcm111.dhikra.ui.components.TemplatesIcon
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.library.EmptyText
import io.github.arcm111.dhikra.ui.library.EntryEditorDialog
import io.github.arcm111.dhikra.ui.library.LibraryCard
import io.github.arcm111.dhikra.ui.library.GroupEditorDialog
import io.github.arcm111.dhikra.ui.library.QuranSourceNote
import io.github.arcm111.dhikra.ui.library.SelectionBar
import io.github.arcm111.dhikra.ui.library.collectionName
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.today.TemplateEditor
import io.github.arcm111.dhikra.ui.today.TemplateKindItems
import io.github.arcm111.dhikra.ui.today.TemplateStepCard
import io.github.arcm111.dhikra.ui.today.TemplateTarget
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.flow.drop

/** The collections, in the order of the library's (and the favourites') tabs. */
internal val LibraryTypes = listOf(ItemType.DHIKR, ItemType.DUA, ItemType.QURAN)

/** A collection's name on its tab, short. */
internal val ItemType.tabName: Int get() = if (this == ItemType.QURAN) R.string.tab_quran else collectionName

/**
 * «المكتبة», a tab of the main view: the adhkar, the du'a, the Quran's passages (whole ayat) and the
 * program's templates, a tab each, tapped or swiped to; searched and filtered (single texts or groups, the user's own or
 * the app's) from the header, and listed apart: the user's own, then those that come with the app. The
 * app's own texts are locked: copied, the copy is the user's to edit ([LibraryLocks]). A «+» adds to
 * the tab shown; a long press picks texts to share.
 */
@Composable
internal fun LibraryTab(
    state: UiState,
    actions: HomeActions,
    /** The main view's header, given what goes under its title. */
    header: @Composable (below: @Composable ColumnScope.() -> Unit) -> Unit,
) {
    val library = state.library
    val resources = LocalResources.current
    val surahNames = io.github.arcm111.dhikra.ui.library.rememberSurahNames()
    // The tabs, a page each, side by side.
    val pager = rememberPagerState { LibraryTypes.size + 1 }
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(ShelfKind.ALL) }
    var source by rememberSaveable { mutableStateOf(ShelfSource.ALL) }
    val filter = ShelfFilter(kind, source)
    // What each tab's texts shown are about: a category's key, [NO_CATEGORY], or empty for all.
    var categories by rememberSaveable { mutableStateOf(LibraryTypes.map { "" }) }
    fun categoryOn(page: Int): ShelfCategory = shelfCategory(LibraryTypes.getOrNull(page), categories.getOrElse(page) { "" })
    // Everything of the tab shown again: what was just added is in view.
    val showAll = { query = ""; kind = ShelfKind.ALL; source = ShelfSource.ALL; categories = LibraryTypes.map { "" } }
    val key = ArabicText.searchKey(query.trim())
    val type = LibraryTypes.getOrNull(pager.currentPage)
    // The texts or groups picked to share ([Favourites] references); empty when not selecting.
    var picked by rememberSaveable { mutableStateOf(listOf<String>()) }
    val selecting = picked.isNotEmpty()
    BackHandler(enabled = selecting) { picked = emptyList() }
    fun toggle(ref: String) { picked = if (ref in picked) picked - ref else picked + ref }

    var adding by remember { mutableStateOf(false) }
    var newEntry by remember { mutableStateOf<ItemType?>(null) }
    var newGroup by remember { mutableStateOf<ItemType?>(null) }
    var editingGroup by remember { mutableStateOf<LibraryGroup?>(null) }
    var template by remember { mutableStateOf<TemplateTarget?>(null) }
    // Each tab's list keeps its place; another search or filter starts them at the top.
    val lists = List(pager.pageCount) { rememberLazyListState() }
    LaunchedEffect(Unit) {
        snapshotFlow { listOf(query, kind, source) }.drop(1).collect { lists.forEach { it.requestScrollToItem(0) } }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { categories }.drop(1).collect { lists.getOrNull(pager.currentPage)?.requestScrollToItem(0) }
    }
    // A selection stays within one collection.
    LaunchedEffect(Unit) { snapshotFlow { pager.currentPage }.drop(1).collect { picked = emptyList() } }

    Scaffold(
        topBar = {
            header {
                IconTabs(
                    tabs = LibraryTypes.map { it.icon to stringResource(it.tabName) } + (TemplatesIcon to stringResource(R.string.templates_title)),
                    selected = pager.currentPage,
                    onSelect = { scope.launch { pager.animateScrollToPage(it) } },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onHeader = true,
                )
                Row(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeaderSearchField(query, stringResource(R.string.library_search), { query = it; picked = emptyList() }, Modifier.weight(1f))
                    FilterButton(filter, templates = type == null) { kind = it.kind; source = it.source; picked = emptyList() }
                }
            }
        },
        floatingActionButton = {
            if (!selecting) Box {
                FloatingActionButton(onClick = { adding = true }, containerColor = MaterialTheme.colorScheme.primary) {
                    Icon(Icons.Filled.Add, stringResource(if (type == null) R.string.template_add else R.string.hub_add))
                }
                DropdownMenu(expanded = adding, onDismissRequest = { adding = false }) {
                    if (type == null) {
                        TemplateKindItems(
                            onNew = { adding = false; template = TemplateTarget.Section(null, it) },
                            onNewBlock = { adding = false; template = TemplateTarget.Block(null) },
                        )
                    } else {
                        DropdownMenuItem(text = { Text(stringResource(R.string.add_entry)) }, onClick = { adding = false; newEntry = type })
                        DropdownMenuItem(text = { Text(stringResource(R.string.add_group)) }, onClick = { adding = false; newGroup = type })
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val accent = type?.colors()?.accent ?: MaterialTheme.colorScheme.primary
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (selecting) SelectionBar(
                count = picked.size,
                accent = accent,
                onClose = { picked = emptyList() },
                onSelectAll = { picked = type?.let { library.shelf(it, filter, key, category = categoryOn(pager.currentPage)).all }.orEmpty() },
                onShare = { actions.onShareItems(picked); picked = emptyList() },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                // What is picked is of the tab shown.
                userScrollEnabled = !selecting,
            ) { page ->
                val shown = LibraryTypes.getOrNull(page)
                val category = categoryOn(page)
                val texts = remember(library, shown, filter, key, category) { shown?.let { library.shelf(it, filter, key, category = category) } }
                val templates = remember(state.store.bundle, shown, filter, key) { if (shown == null) state.store.bundle.templateShelf(filter, key) else null }
                // One of the user's own added (they come first): brought into view, the list otherwise keeping its place under it.
                val own = texts?.mine?.size ?: templates?.mine?.size ?: 0
                var ownBefore by rememberSaveable { mutableIntStateOf(own) }
                LaunchedEffect(own) {
                    if (own > ownBefore) lists[page].scrollToItem(0)
                    ownBefore = own
                }
                Column(Modifier.fillMaxSize()) {
                // (The Quran's few passages have headings enough.)
                if (shown != null && shown != ItemType.QURAN) {
                    CategoryChips(library, shown, category, accent = shown.colors().accent) { picked = emptyList(); categories = categories.toMutableList().also { list -> list[page] = it } }
                }
                LazyColumn(
                    state = lists[page],
                    // Room under the last row for the «+».
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val filtered = key.isNotEmpty() || filter.isActive || category != ShelfCategory.All
                    if (texts != null) {
                        if (texts.isEmpty) item(key = "empty") { EmptyText(if (filtered) R.string.no_results else R.string.collection_empty) }
                        shelf(texts, itemKey = { it }, categoryOf = if (category == ShelfCategory.All) library::categoryOf else null) { ref ->
                            val id = ref.substringAfter(':')
                            val group = if (ref.startsWith("group:")) library.group(id) else null
                            LibraryCard(
                                ref = ref,
                                library = library,
                                favourite = ref in state.favourites,
                                onToggleFavourite = { actions.onToggleFavourite(ref) },
                                onClick = { if (selecting) toggle(ref) else actions.onOpenItem(ref) },
                                modifier = Modifier.padding(bottom = 10.dp),
                                inProgram = if (group != null) state.libraryReaders.readsGroup(id, library) else state.libraryReaders.reads(id, library),
                                selected = if (selecting) ref in picked else null,
                                onLongClick = { toggle(ref) },
                                onEdit = if (LibraryLocks.isLocked(ref)) null else ({ editingGroup = group }),
                                onDuplicate = if (group == null) null else ({
                                    library.duplicateGroup(id) { resources.getString(R.string.section_copy, it) }?.let { (_, copy) ->
                                        actions.onSaveGroupCopy(copy, id)
                                        showAll()
                                        editingGroup = copy
                                    }
                                }),
                                surahNames = surahNames,
                            )
                        }
                        // Where the Quran's text comes from, after its passages.
                        if (shown == ItemType.QURAN && !texts.isEmpty) {
                            item(key = "source") { QuranSourceNote(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) }
                        }
                    }
                    if (templates != null) {
                        if (templates.isEmpty) item(key = "empty") { EmptyText(if (filtered) R.string.no_results else R.string.templates_empty) }
                        shelf(templates, itemKey = { (if (it is TemplateItem.Block) "block/" else "template/") + it.id }) { item ->
                            TemplateStepCard(
                                item = item,
                                onClick = {
                                    template = when (item) {
                                        is TemplateItem.Section -> TemplateTarget.Section(item.id, item.template.forPrayer)
                                        is TemplateItem.Block -> TemplateTarget.Block(item.id)
                                    }
                                },
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }
                    }
                }
                }
            }
        }
    }

    newEntry?.let {
        EntryEditorDialog(
            type = it, initial = null,
            onDismiss = { newEntry = null },
            onSave = { entry -> actions.onSaveEntry(entry); newEntry = null; showAll() },
        )
    }
    newGroup?.let {
        GroupEditorDialog(
            type = it, initial = null, library = library,
            onDismiss = { newGroup = null },
            onSave = { group -> actions.onSaveGroup(group); newGroup = null; showAll() },
            onSaveEntry = actions.onSaveEntry,
        )
    }
    editingGroup?.let { group ->
        GroupEditorDialog(
            type = group.type, initial = group, library = library,
            usages = state.libraryReaders.stepsReadingGroup(group.id, library),
            onDismiss = { editingGroup = null },
            onSave = { actions.onSaveGroup(it); editingGroup = null },
            onSaveEntry = actions.onSaveEntry,
            onDelete = { actions.onDeleteGroup(group.id); editingGroup = null },
        )
    }
    template?.let { TemplateEditor(it, state, actions, onClose = { template = null }) }
}

/** A row of a list in parts ([shelfRows]): a part's heading, a category's under it, or a card. */
internal sealed interface ShelfRow<out T> {
    data class Part(val title: Int, val size: Int) : ShelfRow<Nothing>
    data class Category(val category: LibraryCategory?, val size: Int) : ShelfRow<Nothing>
    data class Card<T>(val item: T) : ShelfRow<T>
}

/**
 * The rows of a list in its two parts, those that have any: «Mine» then «Default», each its heading
 * (with how many) over its cards; those that come with the app under what they are about, when
 * [categoryOf] says it of any.
 */
internal fun <T> shelfRows(shelf: Shelf<T>, categoryOf: ((T) -> LibraryCategory?)? = null): List<ShelfRow<T>> = buildList {
    if (shelf.mine.isNotEmpty()) {
        add(ShelfRow.Part(R.string.library_mine, shelf.mine.size))
        shelf.mine.forEach { add(ShelfRow.Card(it)) }
    }
    if (shelf.defaults.isNotEmpty()) {
        add(ShelfRow.Part(R.string.library_default, shelf.defaults.size))
        val parts = shelf.defaults.byCategory(categoryOf ?: { null })
        parts.forEach { part ->
            if (parts.size > 1 || part.category != null) add(ShelfRow.Category(part.category, part.items.size))
            part.items.forEach { add(ShelfRow.Card(it)) }
        }
    }
}

/** The list [shelfRows] makes, each item drawn by [card]. */
internal fun <T> LazyListScope.shelf(
    shelf: Shelf<T>,
    itemKey: (T) -> String,
    categoryOf: ((T) -> LibraryCategory?)? = null,
    card: @Composable (T) -> Unit,
) {
    items(
        shelfRows(shelf, categoryOf),
        key = {
            when (it) {
                is ShelfRow.Part -> "heading/${it.title}"
                is ShelfRow.Category -> "category/${it.category?.key.orEmpty()}"
                is ShelfRow.Card -> itemKey(it.item)
            }
        },
        contentType = { it::class },
    ) { row ->
        when (row) {
            is ShelfRow.Part -> Text(
                stringResource(row.title) + "  ·  " + uiDigits(row.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
            )
            is ShelfRow.Category -> Text(
                stringResource(row.category.label) + "  ·  " + uiDigits(row.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp).semantics { heading() },
            )
            is ShelfRow.Card -> card(row.item)
        }
    }
}

/** Kept as the category picked, for the texts of none. */
private const val NO_CATEGORY = "-"

private fun shelfCategory(type: ItemType?, key: String): ShelfCategory = when {
    type == null || key.isEmpty() -> ShelfCategory.All
    key == NO_CATEGORY -> ShelfCategory.Of(null)
    else -> LibraryCategory.fromKey(key, type)?.let { ShelfCategory.Of(it) } ?: ShelfCategory.All
}

/**
 * Over a collection's list: what its texts are about, a chip each — those it has any of — after «all».
 * One shows its texts alone; tapped again, all of them.
 */
@Composable
private fun CategoryChips(library: Library, type: ItemType, picked: ShelfCategory, accent: Color, onPick: (String) -> Unit) {
    val shown = remember(library, type) { library.shelf(type).all.byCategory(library::categoryOf).map { it.category } }
    // The last text of the category picked gone: all of them again.
    LaunchedEffect(shown, picked) { if (picked is ShelfCategory.Of && picked.category !in shown) onPick("") }
    if (shown.none { it != null }) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        @Composable
        fun chip(label: Int, on: Boolean, key: String) = FilterChip(
            selected = on,
            onClick = { onPick(if (on) "" else key) },
            label = { Text(stringResource(label)) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.18f), selectedLabelColor = MaterialTheme.colorScheme.onSurface),
        )
        item(key = "all") { chip(R.string.hub_all, picked == ShelfCategory.All, "") }
        items(shown, key = { it?.key ?: NO_CATEGORY }) { category ->
            chip(category.label, picked == ShelfCategory.Of(category), category?.key ?: NO_CATEGORY)
        }
    }
}

/**
 * Beside the search, on the header: what the list shows — single texts or groups (among the
 * [templates]: section templates or subsections), the user's own or the app's. Lit, with a dot, while
 * something is left out; the menu stays open so both can be chosen.
 */
@Composable
private fun FilterButton(filter: ShelfFilter, templates: Boolean, onFilter: (ShelfFilter) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val active = filter.isActive
    Box {
        Box(
            Modifier
                .size(SearchBoxHeight)
                .clip(SearchBoxShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(BorderStroke(1.dp, if (active) MustardLight.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.22f)), SearchBoxShape),
            contentAlignment = Alignment.Center,
        ) {
            val label = stringResource(if (active) R.string.library_filter_on else R.string.library_filter)
            IconButton(onClick = { open = true }) { Icon(FilterIcon, label, tint = if (active) MustardLight else Color.White) }
            if (active) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(7.dp).background(MustardLight, CircleShape))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun choice(label: Int, on: Boolean, to: ShelfFilter) = DropdownMenuItem(
                text = { Text(stringResource(label)) },
                leadingIcon = { RadioButton(selected = on, onClick = null) },
                onClick = { onFilter(to) },
                modifier = Modifier.semantics { selected = on; role = Role.RadioButton },
            )
            choice(R.string.hub_all, filter.kind == ShelfKind.ALL, filter.copy(kind = ShelfKind.ALL))
            choice(if (templates) R.string.library_section_templates else R.string.library_singles, filter.kind == ShelfKind.SINGLES, filter.copy(kind = ShelfKind.SINGLES))
            choice(if (templates) R.string.library_subsections else R.string.library_groups, filter.kind == ShelfKind.GROUPS, filter.copy(kind = ShelfKind.GROUPS))
            HorizontalDivider()
            choice(R.string.library_any_source, filter.source == ShelfSource.ALL, filter.copy(source = ShelfSource.ALL))
            choice(R.string.library_mine, filter.source == ShelfSource.MINE, filter.copy(source = ShelfSource.MINE))
            choice(R.string.library_default, filter.source == ShelfSource.DEFAULT, filter.copy(source = ShelfSource.DEFAULT))
        }
    }
}
