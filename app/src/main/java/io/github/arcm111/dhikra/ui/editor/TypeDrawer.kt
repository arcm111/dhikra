package io.github.arcm111.dhikra.ui.editor

import io.github.arcm111.dhikra.ui.components.SearchBoxHeight
import io.github.arcm111.dhikra.ui.components.SearchBox
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.ui.home.EditStepCard
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconButton
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.ui.components.SingleItemIcon
import io.github.arcm111.dhikra.ui.theme.MustardLight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import io.github.arcm111.dhikra.data.DrawerKind
import io.github.arcm111.dhikra.data.HisnDatabase
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.QuranLookup
import io.github.arcm111.dhikra.data.QuranRef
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
import io.github.arcm111.dhikra.ui.library.LocalQuranLookup
import io.github.arcm111.dhikra.ui.library.quranRangeDescription
import io.github.arcm111.dhikra.ui.library.quranTitle
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The buttons of the section editor's bar: what can be added to a section. The library's kinds open a
 * drawer of their cards ([drawer]); a task, a heading and a message are written straight away ([typed]).
 */
internal enum class BarKind(val typed: ItemType? = null) {
    /** A single text (of the Quran, a dhikr, a du'a) or a task. */
    SINGLE,
    /** A group of texts. */
    GROUP,
    HEADING(typed = ItemType.HEADING),
    NOTICE(typed = ItemType.NOTICE),
    /** A subsection. */
    BLOCK;

    /** Its kinds, chosen in the bar once its drawer is open. */
    val types: List<ItemType>
        get() = when (this) {
            SINGLE -> Kinds + ItemType.TASK
            GROUP -> Kinds
            else -> emptyList()
        }
}

private val Kinds = listOf(ItemType.QURAN, ItemType.DHIKR, ItemType.DUA)

@Composable
private fun BarKind.look(): Triple<ImageVector, Color, String> = when (this) {
    BarKind.SINGLE -> Triple(SingleItemIcon, MaterialTheme.colorScheme.primary, stringResource(R.string.bar_single))
    BarKind.GROUP -> Triple(GroupIcon, MaterialTheme.colorScheme.tertiary, stringResource(R.string.bar_multiple))
    BarKind.BLOCK -> Triple(SubsectionIcon, MaterialTheme.colorScheme.primary, stringResource(R.string.bar_section))
    else -> typed!!.let { Triple(it.icon, it.colors().accent, stringResource(it.label)) }
}

/** A drawer while it is open: the bar's kind, the kind of text chosen in the bar, its search. */
@Stable
internal class DrawerState(val bar: BarKind) {
    var query by mutableStateOf("")
    /** Of the single texts or the groups: the Quran, dhikr, du'a (or tasks). */
    var type by mutableStateOf(ItemType.DHIKR)

    /** What the drawer lists from the library; null for the tasks, which are the programs'. */
    val kind: DrawerKind?
        get() = when (bar) {
            BarKind.GROUP -> DrawerKind.GROUP
            BarKind.BLOCK -> DrawerKind.BLOCK
            else -> when (type) {
                ItemType.QURAN -> DrawerKind.QURAN
                ItemType.DUA -> DrawerKind.DUA
                ItemType.TASK -> null
                else -> DrawerKind.DHIKR
            }
        }
    /** Its search is being typed in. */
    var focused by mutableStateOf(false)
    /** A card just written here: first in the list, marked, one tap from the section. */
    var fresh by mutableStateOf<String?>(null)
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


// ----------------------------------------------------------------------------------------- The bar

/**
 * The section editor's bar, at its bottom, on the app's green: a tile for each kind of step — its
 * icon on a pale disc of its colour, its name under it. A single text or a group tapped ([choosing]):
 * its tile moves to the side, framed in gold, and the others give way to its kinds (the Quran, dhikr,
 * du'a, a task); a kind tapped opens its drawer in the bar's place. A tap on the tile again brings
 * them all back.
 */
@Composable
internal fun TypeBar(choosing: BarKind?, onPick: (BarKind) -> Unit, onType: (ItemType) -> Unit, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = choosing,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 }) togetherWith fadeOut(tween(120))
        },
        modifier = modifier.fillMaxWidth().height(BarHeight),
        label = "typeBar",
    ) { bar ->
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (bar == null) {
                BarKind.entries.forEach { kind ->
                    val (icon, accent, label) = kind.look()
                    BarTile(icon, accent, label, on = false, onClick = { onPick(kind) }, modifier = Modifier.weight(1f))
                }
            } else {
                val (icon, accent, label) = bar.look()
                BarTile(icon, accent, label, on = true, onClick = { onPick(bar) }, modifier = Modifier.width(76.dp))
                Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.25f)))
                bar.types.forEach { type ->
                    BarTile(
                        icon = type.icon,
                        accent = type.colors().accent,
                        label = stringResource(type.label),
                        on = false,
                        onClick = { onType(type) },
                        modifier = Modifier.weight(1f),
                    )
                }
                // Room kept at the end, as wide as the tile's, when there are only three kinds.
                if (bar.types.size < 4) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A tile of the bar, on its green: a pale disc of its colour with its icon, its name under it; [on] framed in gold. */
@Composable
private fun BarTile(icon: ImageVector, accent: Color, label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val gold = MustardLight
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 46.dp, height = 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = if (on) 0.20f else 0.08f))
                .then(if (on) Modifier.border(2.dp, gold, RoundedCornerShape(10.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(28.dp).background(accent.copy(alpha = 0.22f).compositeOver(Color.White), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (on) gold else Color.White.copy(alpha = 0.82f),
            fontWeight = if (on) FontWeight.SemiBold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp),
        )
    }
}

/**
 * In the bar's place while a step is held: let go over it, the step is taken out of the section (the
 * library keeps what it reads). Red while the step is over it.
 */
@Composable
internal fun RemoveBin(over: Boolean, modifier: Modifier = Modifier) {
    // On the bar's green: a light red.
    val red = Color(0xFFFFB4AB)
    Row(
        modifier
            .fillMaxWidth()
            .height(BarHeight)
            .clip(MaterialTheme.shapes.large)
            .background(if (over) red.copy(alpha = 0.18f) else Color.Transparent)
            .dashed(red.copy(alpha = if (over) 1f else 0.6f), radius = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Delete, null, tint = red, modifier = Modifier.size(if (over) 28.dp else 24.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.bin_remove), style = MaterialTheme.typography.labelLarge, color = red)
    }
}

private val BarHeight = 64.dp

// -------------------------------------------------------------------------------------- The drawer

/**
 * The drawer of one kind, risen from the bottom over the section's steps: its cards — the library's in
 * alphabetical order, then Hisn al-Muslim's and the surahs — with «+ جديد» first and the search at the
 * bottom, by the thumb. A tap on a card adds it ([onAdd]); held, it is carried up into the section
 * ([onPickUp], then [onDrop] where it is let go).
 */
@Composable
internal fun TypeDrawer(
    state: DrawerState,
    search: StepSearch?,
    carry: CarryState<StepSource>,
    /** The keys ([StepSource.key]) of what the section reads already. */
    inSection: Set<String>,
    /** The library as the section editor has it: a group's texts, a subsection's steps. */
    library: Library,
    onAdd: (StepSource) -> Unit,
    onPickUp: () -> Unit,
    onDrop: (StepSource, gap: Int) -> Unit,
    /** The tasks written in the programs, for the tasks' drawer. */
    tasks: List<StepSource.Task>,
    /** Writing a new card of this kind (of [DrawerState.type]); null when they are only picked here. */
    onNew: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val kind = state.kind
    val results = remember(search, state.query, kind, state.type, state.fresh, tasks) {
        val found = when {
            // The tasks: the programs', those holding what is typed, in alphabetical order.
            kind == null -> StepResults(
                tasks.filter { task -> state.query.isBlank() || state.query.trim() in task.title }
                    .sortedWith(compareBy(ArabicText.titleOrder) { it.title }),
            )
            else -> search?.drawer(state.query, kind, state.type) ?: StepResults()
        }
        // The card just written first.
        val fresh = state.fresh?.let { id -> found.library.firstOrNull { it.key.substringAfter(':') == id } }
        if (fresh == null) found else found.copy(library = listOf(fresh) + (found.library - fresh))
    }
    val byKey = remember(results) { (results.library + results.hisn + results.surahs).associateBy { it.key } }
    val listState = rememberLazyListState()
    LaunchedEffect(state.query, state.type) { listState.scrollToItem(0) }
    // The card unfolded (one at a time): a tap shows all it reads; one just written, unfolded.
    var expanded by remember(state) { mutableStateOf<String?>(null) }
    LaunchedEffect(state.fresh, results) {
        val id = state.fresh ?: return@LaunchedEffect
        val written = results.library.firstOrNull { it.key.substringAfter(':') == id } ?: return@LaunchedEffect
        if (expanded != written.key) {
            expanded = written.key
            // In sight: the list would otherwise keep the card it showed first, the new one above it.
            listState.scrollToItem(0)
        }
    }
    val toggle: (StepSource) -> Unit = { source -> expanded = if (expanded == source.key) null else source.key }
    val palette = LocalDhikraPalette.current
    val (barIcon, barAccent, barLabel) = state.bar.look()
    // A single text or a group: named by the kind chosen in the bar.
    val typed = state.bar.types.isNotEmpty()
    val icon = if (typed) state.type.icon else barIcon
    val accent = if (typed) state.type.colors().accent else barAccent
    val label = if (typed) barLabel + " · " + stringResource(state.type.label) else barLabel
    // On the app's dark green, as the bar it stands in for; the section's own cards on it.
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = palette.headerEnd,
        contentColor = Color.White,
        shadowElevation = 12.dp,
        modifier = modifier,
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                .onFocusChanged { state.focused = it.hasFocus },
        ) {
            // Its kind, and closing it.
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)))
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).background(accent.copy(alpha = 0.22f).compositeOver(Color.White), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.panel_close), tint = Color.White) }
            }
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
                            layout.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }?.let { byKey[it.key] }
                        },
                        onPickUp = onPickUp,
                        onDrop = onDrop,
                    )
                    .testTag(DrawerListTag),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val rows: LazyListScope.(List<StepSource>) -> Unit = { sources ->
                    items(sources, key = { it.key }) { source ->
                        DrawerCard(
                            source = source,
                            library = library,
                            inSection = source.key in inSection,
                            expanded = expanded == source.key,
                            onToggle = { toggle(source) },
                            onAdd = { onAdd(source) },
                        )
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
                if ((search != null || kind == null) && results.isEmpty && (kind != null || state.query.isNotBlank())) item(key = "none") {
                    Text(
                        stringResource(if (kind == DrawerKind.BLOCK && state.query.isBlank()) R.string.panel_no_subsections else R.string.no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                }
            }
            // The search, at the bottom: by the thumb, and over the keyboard; writing a new one beside it.
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            SearchBox(
                value = state.query,
                onValueChange = { state.query = it },
                placeholder = stringResource(R.string.drawer_search, if (typed) stringResource(state.type.label) else barLabel),
                modifier = Modifier.weight(1f).testTag(DrawerSearchTag),
            )
            if (onNew != null) Spacer(Modifier.width(8.dp))
            if (onNew != null) FilledIconButton(
                onClick = onNew,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MustardLight, contentColor = Color(0xFF2A2000)),
                // As tall as the search box, beside it.
                modifier = Modifier.size(SearchBoxHeight),
            ) { Icon(Icons.Filled.Add, newLabel(kind)) }
            }
        }
    }
}

internal const val DrawerSearchTag = "drawerSearch"
internal const val DrawerListTag = "drawerList"

@Composable
private fun newLabel(kind: DrawerKind?): String = stringResource(
    when (kind) {
        null -> R.string.new_task
        DrawerKind.QURAN -> R.string.panel_new_ayat
        DrawerKind.GROUP -> R.string.new_group
        else -> R.string.new_entry
    }
)

/** The icon and colour something is shown with, as the section's own step cards show it. */
@Composable
private fun StepSource.look(): Pair<ImageVector, Color> = when (this) {
    is StepSource.Text -> entry.type.icon to entry.type.colors().accent
    is StepSource.Group -> group.type.icon to group.type.colors().accent
    is StepSource.Block -> SubsectionIcon to MaterialTheme.colorScheme.primary
    is StepSource.Task -> ItemType.TASK.icon to ItemType.TASK.colors().accent
}

/** What something is in a line: a text's words, how many a group or a subsection has. */
@Composable
private fun StepSource.detail(): String = when (this) {
    // The words, unless they are the title again; a surah's are not read until it is added.
    is StepSource.Text -> entry.text.takeIf { it.isNotBlank() && it.trim() != entry.title.trim() } ?: entry.description
    is StepSource.Group -> stringResource(R.string.step_group) + " · " + stringResource(R.string.group_texts_count, uiDigits(group.items.size))
    is StepSource.Block -> stringResource(R.string.block_summary, uiDigits(block.items.size))
    is StepSource.Task -> item.text
}

/** A card's box: its kind's icon on a box of its colour, as on the steps' cards. */
@Composable
private fun KindBox(icon: ImageVector, accent: Color, size: Dp = 40.dp) {
    val card = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(
        Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.20f).compositeOver(card)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = accent, modifier = Modifier.size(size * 0.5f)) }
}

/**
 * A card of the drawer, as the section shows its steps: a tap unfolds it — all it reads, and adding
 * it to the section ([onAdd]); held, it is carried there.
 */
@Composable
private fun DrawerCard(source: StepSource, library: Library, inSection: Boolean, expanded: Boolean, onToggle: () -> Unit, onAdd: () -> Unit) {
    val item = remember(source, library) { source.asStep(library) }
    val lookup = LocalQuranLookup.current
    // A surah's words are read once it is unfolded.
    val shown by produceState(source, source, expanded) { if (expanded) value = source.withText(lookup) }
    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "drawerCardChevron")
    EditStepCard(
        item = item,
        missing = false,
        onClick = onToggle,
        modifier = Modifier.semantics { stateDescription = if (expanded) "expanded" else "collapsed" },
        icon = if (source is StepSource.Block) SubsectionIcon else null,
        label = if (source is StepSource.Block) stringResource(R.string.block_summary, uiDigits(source.block.items.size)) else null,
        marks = {
            if (inSection) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(2.dp))
                Text(stringResource(R.string.panel_in_section), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                Text(" · ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        below = if (!expanded) null else ({ DrawerCardBody(shown, library, onAdd) }),
    ) {
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp).size(22.dp).graphicsLayer { rotationZ = turn },
        )
    }
}

/** A drawer card unfolded: what it reads, in full, then adding it to the section. */
@Composable
private fun DrawerCardBody(source: StepSource, library: Library, onAdd: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val muted = scheme.onSurfaceVariant
    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (source) {
            is StepSource.Text -> {
                val entry = source.entry
                val style = when (entry.type) {
                    ItemType.QURAN -> ReadingStyles.quran(0.8f)
                    ItemType.DHIKR -> ReadingStyles.dhikr(0.85f)
                    else -> ReadingStyles.dua(0.85f)
                }
                when {
                    entry.text.isNotBlank() -> Text(entry.text, style = style, color = scheme.onSurface)
                    // A surah not read yet.
                    entry.quran != null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (entry.description.isNotBlank()) Text(entry.description, style = MaterialTheme.typography.labelMedium, color = muted)
            }
            is StepSource.Group -> {
                val group = source.group
                if (group.description.isNotBlank()) Text(group.description, style = MaterialTheme.typography.bodySmall, color = muted)
                group.items.forEachIndexed { index, member ->
                    val entry = library.entry(member.entryId)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(uiDigits(index + 1), style = MaterialTheme.typography.labelLarge, color = group.type.colors().accent, modifier = Modifier.width(24.dp))
                        Text(entry?.title ?: stringResource(R.string.untitled), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (member.count > 1) Text(stringResource(R.string.times_count, uiDigits(member.count)), style = MaterialTheme.typography.labelMedium, color = muted)
                    }
                }
            }
            is StepSource.Block -> source.block.items.forEachIndexed { index, step ->
                val shown = step.resolvedWith(library) ?: step
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(uiDigits(index + 1), style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.width(24.dp))
                    Icon(shown.type.icon, null, tint = shown.type.colors().accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(shown.title.ifBlank { shown.text }.ifBlank { stringResource(shown.type.label) }, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            is StepSource.Task -> {
                val task = source.item
                if (task.text.isNotBlank()) Text(task.text, style = ReadingStyles.task(0.9f), color = scheme.onSurface)
                task.instructions.forEachIndexed { index, line ->
                    Row {
                        Text(uiDigits(index + 1), style = MaterialTheme.typography.labelLarge, color = ItemType.TASK.colors().accent, modifier = Modifier.width(20.dp))
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (task.note.isNotBlank()) Text(task.note, style = MaterialTheme.typography.bodySmall, color = muted)
            }
        }
        Button(onClick = onAdd, modifier = Modifier.align(Alignment.End)) {
            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_to_section))
        }
    }
}

/** What the drawer shows a card as: the step it would make, its texts read from the library. */
private fun StepSource.asStep(library: Library): ProgramItem = when (this) {
    is StepSource.Text -> ProgramItem(id = key, type = entry.type, title = entry.title, text = entry.text, count = count, source = entry.description, entryId = entry.id)
    is StepSource.Group -> ProgramItem(id = key, type = group.type, groupId = group.id).resolvedWith(library)
        ?: ProgramItem(id = key, type = group.type, title = group.title, groupId = group.id)
    is StepSource.Block -> ProgramItem(id = key, type = ItemType.HEADING, title = block.title, blockId = block.id)
    is StepSource.Task -> item.copy(id = key)
}

@Composable
private fun ListTitle(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        // On the drawer's green.
        color = Color.White.copy(alpha = 0.8f),
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

// ------------------------------------------------------------------------------ The section's side

/** What is carried, under the finger: a small card like the one picked up. */
@Composable
internal fun CarriedCard(carry: CarryState<StepSource>) {
    val carried = carry.carried ?: return
    val scheme = MaterialTheme.colorScheme
    val (icon, accent) = carried.look()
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
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                KindBox(icon, accent, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Text(carried.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private val CarriedWidth = 260.dp

/** Centred on the finger, a little above it so it is seen. */
private fun Modifier.carriedWith(carry: CarryState<*>): Modifier = absoluteOffset {
    IntOffset((carry.at.x - CarriedWidth.toPx() / 2).toInt(), (carry.at.y - 56.dp.toPx()).toInt())
}

/**
 * A section with no steps yet: a dashed area to drop the first one in ([dropping] while something is
 * held over it), saying where the steps come from: the bar under it.
 */
@Composable
internal fun EmptySection(dropping: Boolean) {
    val green = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (dropping) green.copy(alpha = 0.10f) else Color.Transparent)
            .dashed(green.copy(alpha = if (dropping) 1f else 0.5f))
            .padding(horizontal = 14.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.panel_empty_title),
            style = MaterialTheme.typography.titleSmall,
            color = green,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.empty_section_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
