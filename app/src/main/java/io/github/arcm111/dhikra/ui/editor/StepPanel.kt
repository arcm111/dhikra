package io.github.arcm111.dhikra.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.HisnDatabase
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.QuranLookup
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.data.SectionBasket
import io.github.arcm111.dhikra.data.StepFilter
import io.github.arcm111.dhikra.data.StepResults
import io.github.arcm111.dhikra.data.StepSearch
import io.github.arcm111.dhikra.data.StepSource
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.ui.components.CarryState
import io.github.arcm111.dhikra.ui.components.CompactTextField
import io.github.arcm111.dhikra.ui.components.carrySource
import io.github.arcm111.dhikra.ui.components.clearButton
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.hisn.hisnEntry
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.home.label
import io.github.arcm111.dhikra.ui.library.CountStepper
import io.github.arcm111.dhikra.ui.library.LocalQuranLookup
import io.github.arcm111.dhikra.ui.library.quranRangeDescription
import io.github.arcm111.dhikra.ui.library.quranTitle
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What is held by the finger on its way to the section: one thing of the list, or the basket. */
internal sealed interface Carried {
    data class One(val source: StepSource) : Carried
    data class Basket(val size: Int) : Carried
}

/**
 * The section editor's panel while it is open: its search, what it lists, what is picked, and where
 * what it adds goes — right above the step [before], else last.
 */
@Stable
internal class StepPanelState(filter: StepFilter = StepFilter.ALL, val before: String? = null) {
    var query by mutableStateOf("")
    var filter by mutableStateOf(filter)
    var basket by mutableStateOf(SectionBasket())
    /** The title of the group the basket makes; blank for the usual one. */
    var title by mutableStateOf("")
    /** Its search (or the group's title) is being typed in. */
    var focused by mutableStateOf(false)
    /** The basket's list of what is in it, in place of the search's. */
    var basketOpen by mutableStateOf(false)

    fun toggle(source: StepSource) = change(basket.toggle(source))

    fun change(basket: SectionBasket) {
        this.basket = basket
        if (basket.isEmpty) emptied()
    }

    /** What was in it is added: ready for more. */
    fun emptied() {
        basket = SectionBasket()
        title = ""
        basketOpen = false
    }
}

/** The quick search over [library], Hisn al-Muslim and the surahs; null until it is ready. */
@Composable
internal fun rememberStepSearch(library: Library): StepSearch? {
    val context = LocalContext.current
    val resources = LocalResources.current
    val lookup = LocalQuranLookup.current
    val outside by produceState<Pair<List<StepSource.Text>, List<Pair<Surah, StepSource.Text>>>?>(null, lookup) {
        val hisn = withContext(Dispatchers.IO) {
            val database = HisnDatabase.get(context)
            val names = database.chapters().associate { it.id to it.name }
            database.allTexts().groupBy { it.chapter }.flatMap { (chapter, texts) ->
                texts.mapIndexed { index, text ->
                    StepSource.Text(hisnEntry(text, names[chapter].orEmpty(), index, texts.size), count = text.count.coerceAtLeast(1), outside = true)
                }
            }
        }
        val surahs = lookup?.surahs().orEmpty().map { surah ->
            val ref = QuranRef(surah.number, 1, surah.ayahCount)
            surah to StepSource.Text(
                LibraryEntry(
                    id = "quran_sura_${surah.number}",
                    type = ItemType.QURAN,
                    title = quranTitle(resources, surah),
                    text = "",
                    description = quranRangeDescription(resources, ref),
                    quran = ref,
                ),
                outside = true,
            )
        }
        value = hisn to surahs
    }
    val search by produceState<StepSearch?>(null, library, outside) {
        val (hisn, surahs) = outside ?: return@produceState
        value = withContext(Dispatchers.Default) { StepSearch(library, hisn, surahs) }
    }
    return search
}

/** This, with the words of a surah not in the library yet read from the bundled Quran text. */
internal suspend fun StepSource.withText(lookup: QuranLookup?): StepSource {
    if (this !is StepSource.Text || !outside || entry.text.isNotEmpty()) return this
    val passage = entry.quran?.let { lookup?.passage(it) } ?: return this
    return copy(entry = entry.copy(text = passage.text))
}

/**
 * The lower half of the section editor while steps are added: a search, what to list, and the list —
 * a tap on a row picks it into the basket, its + adds it at once, and held it is carried up into the
 * section. The basket, once something is in it, stays at the bottom: one count for all, grouping,
 * and adding (or carrying) everything together.
 */
@Composable
internal fun StepPanel(
    state: StepPanelState,
    search: StepSearch?,
    carry: CarryState<Carried>,
    /** The keys ([StepSource.key]) of what the section reads already. */
    inSection: Set<String>,
    hasBlocks: Boolean,
    onAdd: (StepSource) -> Unit,
    onAddBasket: () -> Unit,
    onPickUp: () -> Unit,
    onDrop: (Carried, gap: Int) -> Unit,
    /** Writing a new text of this collection, titled by what was searched. */
    onWrite: (ItemType) -> Unit,
    /** A step typed in rather than found: a task, a heading, a message. */
    onTyped: (ItemType) -> Unit,
    onNewSubsection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val results = remember(search, state.query, state.filter) { search?.find(state.query, state.filter) ?: StepResults() }
    val byKey = remember(results) { (results.library + results.hisn + results.surahs).associateBy { it.key } }
    val listState = rememberLazyListState()
    LaunchedEffect(state.query, state.filter) { listState.scrollToItem(0) }
    Column(modifier.background(scheme.surfaceContainer).onFocusChanged { state.focused = it.hasFocus }) {
        CompactTextField(
            value = state.query,
            onValueChange = { state.query = it; state.basketOpen = false },
            placeholder = { Text(stringResource(R.string.panel_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = clearButton(state.query) { state.query = "" },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp).testTag(PanelSearchTag),
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StepFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { state.filter = filter; state.basketOpen = false },
                    label = { Text(stringResource(filter.label)) },
                )
            }
        }
        if (state.basketOpen) {
            BasketList(state, Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .carrySource(
                        state = carry,
                        itemAt = { at ->
                            val layout = listState.layoutInfo
                            val y = at.y + layout.viewportStartOffset
                            layout.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }
                                ?.let { byKey[it.key] }?.let(Carried::One)
                        },
                        onPickUp = onPickUp,
                        onDrop = onDrop,
                    )
                    .testTag(PanelListTag),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                fun rows(sources: List<StepSource>) = panelRows(sources, state, inSection, onAdd)
                // What is made rather than found: at hand before anything is typed.
                if (state.query.isBlank()) when (state.filter) {
                    StepFilter.ALL -> item(key = "new") { TypedSteps(onTyped) }
                    StepFilter.BLOCKS -> item(key = "new") {
                        SmallAdd(stringResource(R.string.type_subsection), SubsectionIcon, scheme.primary, onNewSubsection)
                    }
                    StepFilter.GROUPS -> Unit
                    else -> state.filter.type?.let { type ->
                        item(key = "new") {
                            SmallAdd(
                                stringResource(if (type == ItemType.QURAN) R.string.panel_new_ayat else R.string.new_entry),
                                type.icon,
                                type.colors().accent,
                            ) { onWrite(type) }
                        }
                    }
                }
                rows(results.library)
                val surahs = {
                    if (results.surahs.isNotEmpty()) {
                        item(key = "surahsTitle") { ListTitle(R.string.panel_surahs) }
                        rows(results.surahs)
                    }
                }
                if (results.surahsFirst) surahs()
                if (results.hisn.isNotEmpty()) {
                    item(key = "hisnTitle") { ListTitle(R.string.panel_hisn) }
                    rows(results.hisn)
                }
                if (!results.surahsFirst) surahs()
                if (search != null && results.isEmpty) {
                    item(key = "none") {
                        Text(
                            stringResource(if (state.filter == StepFilter.BLOCKS && !hasBlocks) R.string.panel_no_subsections else R.string.no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
                // Searched for and not found, perhaps.
                if (state.query.isNotBlank() || state.filter == StepFilter.ALL) item(key = "write") {
                    if (state.filter == StepFilter.BLOCKS) {
                        NewChips(R.string.panel_not_found) { SmallAdd(stringResource(R.string.type_subsection), SubsectionIcon, scheme.primary, onNewSubsection) }
                    } else if (state.filter != StepFilter.GROUPS) {
                        NewChips(R.string.panel_write) {
                            ItemType.CONTENT.filter { state.filter.type == null || it == state.filter.type }.forEach { type ->
                                SmallAdd(stringResource(type.label), type.icon, type.colors().accent) { onWrite(type) }
                            }
                        }
                    }
                }
            }
        }
        if (!state.basket.isEmpty) BasketBar(state, carry, onAddBasket, onPickUp, onDrop)
    }
}

internal const val PanelSearchTag = "stepPanelSearch"
internal const val PanelListTag = "stepPanelList"

private val StepFilter.label: Int
    get() = when (this) {
        StepFilter.ALL -> R.string.panel_all
        StepFilter.QURAN -> R.string.type_quran
        StepFilter.DUA -> R.string.type_dua
        StepFilter.DHIKR -> R.string.type_dhikr
        StepFilter.GROUPS -> R.string.panel_groups
        StepFilter.BLOCKS -> R.string.panel_subsections
    }

private fun LazyListScope.panelRows(sources: List<StepSource>, state: StepPanelState, inSection: Set<String>, onAdd: (StepSource) -> Unit) =
    items(sources, key = { it.key }) { source ->
        SourceRow(
            source = source,
            picked = source.key in state.basket,
            inSection = source.key in inSection,
            onToggle = { state.toggle(source) },
            onAdd = { onAdd(source) },
        )
    }

/** The icon and colour something is shown with, as the section's own step cards show it. */
@Composable
private fun StepSource.look(): Pair<ImageVector, Color> = when (this) {
    is StepSource.Text -> entry.type.icon to entry.type.colors().accent
    is StepSource.Group -> group.type.icon to group.type.colors().accent
    is StepSource.Block -> SubsectionIcon to MaterialTheme.colorScheme.primary
}

/** What something is in a line: a text's words, how many a group or a subsection has. */
@Composable
private fun StepSource.detail(): String = when (this) {
    // The words, unless they are the title again; a surah's are not read until it is added.
    is StepSource.Text -> entry.text.takeIf { it.isNotBlank() && it.trim() != entry.title.trim() } ?: entry.description
    is StepSource.Group -> stringResource(R.string.step_group) + " · " + stringResource(R.string.group_texts_count, uiDigits(group.items.size))
    is StepSource.Block -> stringResource(R.string.block_summary, uiDigits(block.items.size))
}

/** The round icon of a step, as on its card; a tick while it is picked. */
@Composable
private fun StepDisc(icon: ImageVector, accent: Color, picked: Boolean = false, size: Dp = 32.dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (picked) accent else accent.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (picked) Icons.Filled.Check else icon,
            null,
            tint = if (picked) MaterialTheme.colorScheme.surfaceContainerLowest else accent,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/** Something the panel lists: a tap picks it (again: lets it go), + adds it at once. */
@Composable
private fun SourceRow(source: StepSource, picked: Boolean, inSection: Boolean, onToggle: () -> Unit, onAdd: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (icon, accent) = source.look()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (picked) accent.copy(alpha = 0.10f).compositeOver(scheme.surfaceContainerLowest) else scheme.surfaceContainerLowest,
        border = BorderStroke(if (picked) 1.5.dp else 1.dp, if (picked) accent else scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .clickable(role = Role.Checkbox, onClick = onToggle)
                .semantics { selected = picked }
                .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepDisc(icon, accent, picked)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(source.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (inSection) {
                        Icon(Icons.Filled.Check, null, tint = scheme.primary, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(stringResource(R.string.panel_in_section), style = MaterialTheme.typography.labelSmall, color = scheme.primary, maxLines = 1)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        uiDigits(source.detail()),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (source is StepSource.Text && source.count > 1) {
                Text(
                    stringResource(R.string.times_count, uiDigits(source.count)),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, stringResource(R.string.panel_add_one, source.title), tint = accent) }
        }
    }
}

@Composable
private fun ListTitle(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewChips(title: Int, chips: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

/** The steps typed in rather than searched for: a task, a heading, a message. */
@Composable
private fun TypedSteps(onTyped: (ItemType) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TypedStepTypes.forEach { type -> SmallAdd(stringResource(type.label), type.icon, type.colors().accent) { onTyped(type) } }
    }
}

private val TypedStepTypes = listOf(ItemType.TASK, ItemType.HEADING, ItemType.NOTICE)

/** A small «+» button for a kind of step, in its colour. */
@Composable
private fun SmallAdd(label: String, icon: ImageVector, accent: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accent.copy(alpha = 0.10f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(Modifier.heightIn(min = 38.dp).padding(start = 10.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("+ $label", style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1)
        }
    }
}

// ------------------------------------------------------------------------------ The basket

/** What is picked, one a line: its count, and taking it out. */
@Composable
private fun BasketList(state: StepPanelState, modifier: Modifier) {
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(state.basket.items, key = { it.source.key }) { item ->
            val (icon, accent) = item.source.look()
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    StepDisc(icon, accent, size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        item.source.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (item.hasCount) {
                        Spacer(Modifier.width(6.dp))
                        CountStepper(item.count, accent, { state.change(state.basket.withCount(item.source.key, it)) })
                    }
                    IconButton(onClick = { state.change(state.basket.without(item.source.key)) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Close, stringResource(R.string.panel_take_out, item.source.title), Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * The basket's bar: how many are picked (a tap lists them), a count for all, grouping them — with the
 * group's title — and adding them. Held, the whole basket is carried into the section.
 */
@Composable
private fun ColumnScope.BasketBar(
    state: StepPanelState,
    carry: CarryState<Carried>,
    onAdd: () -> Unit,
    onPickUp: () -> Unit,
    onDrop: (Carried, gap: Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val basket = state.basket
    HorizontalDivider(color = scheme.primary.copy(alpha = 0.35f))
    Column(
        Modifier
            .fillMaxWidth()
            .background(scheme.primary.copy(alpha = 0.10f).compositeOver(scheme.surfaceContainerLowest))
            .carrySource(carry, itemAt = { Carried.Basket(state.basket.items.size) }, onPickUp = onPickUp, onDrop = onDrop)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { state.basketOpen = !state.basketOpen }
                    .heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_drag_handle), null, tint = scheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.panel_picked, uiDigits(basket.items.size)),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    if (state.basketOpen) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    stringResource(R.string.panel_show_picked),
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (basket.hasCounts) {
                Text(stringResource(R.string.panel_count_all), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                CountStepper(basket.sharedCount ?: 1, scheme.primary, { state.change(basket.withCountForAll(it)) }, mixed = basket.sharedCount == null)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = basket.grouped,
                enabled = basket.canGroup,
                onClick = { state.change(basket.copy(grouped = !basket.grouped)) },
                label = { Text(stringResource(R.string.panel_group)) },
                leadingIcon = { Icon(if (basket.grouped) Icons.Filled.Check else GroupIcon, null, Modifier.size(16.dp)) },
            )
            Box(Modifier.weight(1f)) {
                when {
                    basket.grouped -> CompactTextField(
                        value = state.title,
                        onValueChange = { state.title = it },
                        placeholder = { Text(stringResource(basket.defaultTitle), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    basket.hasSubsection && basket.items.size > 1 -> Text(
                        stringResource(R.string.panel_no_nesting),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Button(onClick = onAdd, contentPadding = PaddingValues(horizontal = 18.dp)) { Text(stringResource(R.string.panel_add)) }
        }
        if (basket.grouped && basket.groupsAsSubsection) {
            Text(stringResource(R.string.panel_mixed_hint), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** The title of a group made of the basket when none is typed. */
internal val SectionBasket.defaultTitle: Int
    get() = if (groupsAsSubsection) R.string.panel_subsection_default else R.string.panel_group_default

// ------------------------------------------------------------------------------ The section's side

/** What is carried, under the finger: a small card like the one picked up, or the basket's count. */
@Composable
internal fun CarriedCard(carry: CarryState<Carried>) {
    val carried = carry.carried ?: return
    val scheme = MaterialTheme.colorScheme
    val (icon, accent) = when (carried) {
        is Carried.One -> carried.source.look()
        is Carried.Basket -> GroupIcon to scheme.primary
    }
    val shape = MaterialTheme.shapes.medium
    // Placed from the left edge, whatever the language: the finger's place is measured so.
    Box(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        Surface(
            shape = shape,
            color = scheme.surfaceContainerLowest,
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier
                .carriedWith(carry)
                .widthIn(max = CarriedWidth)
                .fillMaxWidth()
                .shadow(10.dp, shape),
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                StepDisc(icon, accent)
                Spacer(Modifier.width(10.dp))
                Text(
                    when (carried) {
                        is Carried.One -> carried.source.title
                        is Carried.Basket -> stringResource(R.string.panel_picked, uiDigits(carried.size))
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val CarriedWidth = 260.dp

/** Centred on the finger, a little above it so it is seen. */
private fun Modifier.carriedWith(carry: CarryState<*>): Modifier = absoluteOffset {
    IntOffset((carry.at.x - CarriedWidth.toPx() / 2).toInt(), (carry.at.y - 56.dp.toPx()).toInt())
}

/** A dashed outline, as the program tab's «add a section» tile. */
internal fun Modifier.dashed(color: Color, radius: Dp = 12.dp): Modifier = drawBehind {
    val stroke = 1.5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))),
    )
}

/**
 * A section with no steps yet: a dashed area to drop the first one in ([dropping] while something is
 * held over it), with + to find one and, while the panel is closed, a button for each kind.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmptySection(dropping: Boolean, panelOpen: Boolean, onAdd: (StepFilter) -> Unit, onTyped: (ItemType) -> Unit) {
    val green = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (dropping) green.copy(alpha = 0.10f) else Color.Transparent)
            .then(if (panelOpen) Modifier else Modifier.clickable { onAdd(StepFilter.ALL) })
            .dashed(green.copy(alpha = if (dropping) 1f else 0.5f))
            .padding(horizontal = 14.dp, vertical = if (panelOpen) 22.dp else 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(green.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, tint = green, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (panelOpen) R.string.panel_drop_here else R.string.panel_empty_title),
            style = MaterialTheme.typography.titleSmall,
            color = green,
            textAlign = TextAlign.Center,
        )
        if (!panelOpen) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(StepFilter.QURAN, StepFilter.DUA, StepFilter.DHIKR).forEach { filter ->
                    val type = filter.type!!
                    SmallAdd(stringResource(type.label), type.icon, type.colors().accent) { onAdd(filter) }
                }
                TypedStepTypes.forEach { type -> SmallAdd(stringResource(type.label), type.icon, type.colors().accent) { onTyped(type) } }
            }
        }
    }
}

/** Under the last step: a slim dashed place to add another. */
@Composable
internal fun AddStepSlot(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val green = MaterialTheme.colorScheme.primary
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick)
            .dashed(green.copy(alpha = 0.5f))
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Add, null, tint = green, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.add_step), style = MaterialTheme.typography.labelLarge, color = green)
    }
}
