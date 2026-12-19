package io.github.arcm111.dhikra.ui.guide

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableIntStateOf
import io.github.arcm111.dhikra.ui.theme.MustardLight
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.guide.EvidenceRef
import io.github.arcm111.dhikra.data.guide.EvidenceText
import io.github.arcm111.dhikra.data.guide.Guide
import io.github.arcm111.dhikra.data.guide.GuideHit
import io.github.arcm111.dhikra.data.guide.GuideRepository
import io.github.arcm111.dhikra.data.guide.GuideSection
import io.github.arcm111.dhikra.data.guide.GuideStep
import io.github.arcm111.dhikra.data.guide.GuideTopic
import io.github.arcm111.dhikra.data.guide.HadeethEnc
import io.github.arcm111.dhikra.data.guide.HadeethEncEntry
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.data.guide.PrayerRow
import io.github.arcm111.dhikra.data.guide.Ruling
import io.github.arcm111.dhikra.data.guide.StepStatus
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.BeadsIcon
import io.github.arcm111.dhikra.ui.components.BookmarkFilledIcon
import io.github.arcm111.dhikra.ui.components.BookmarkIcon
import io.github.arcm111.dhikra.ui.components.BookmarksIcon
import io.github.arcm111.dhikra.ui.components.CrescentIcon
import io.github.arcm111.dhikra.ui.components.DropIcon
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.InfoIcon
import io.github.arcm111.dhikra.ui.components.MosqueIcon
import io.github.arcm111.dhikra.ui.components.NoteIcon
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.PrayingHandsIcon
import io.github.arcm111.dhikra.ui.components.ScrollIcon
import io.github.arcm111.dhikra.ui.components.SunIcon
import io.github.arcm111.dhikra.ui.components.TaskIcon
import io.github.arcm111.dhikra.ui.components.TodayIcon
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MushafFont
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * «دليل الطهارة والصلاة»: wudu, salah and the rest, step by step, each step with the hadith or
 * verse it rests on. Topics → their sections → the steps (or followed one per screen); a step's
 * evidence opens in a sheet. Search, bookmarks and the sources and licences are on the home page.
 */
@Composable
fun GuideScreen(state: UiState, actions: HomeActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val guide by produceState<Guide?>(null) { value = withContext(Dispatchers.IO) { GuideRepository.load(context) } }
    // The pages opened, the last one shown: "topic:<id>", "section:<id>[:<step>]", "walk:<id>", "bookmarks", "sources".
    var stack by rememberSaveable { mutableStateOf(listOf<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    var bookmarks by remember { mutableStateOf(GuideRepository.bookmarks(context)) }
    var sheet by remember { mutableStateOf<Pair<String, List<EvidenceRef>>?>(null) }
    val g = guide
    if (g == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    fun open(page: String) { stack = stack + page }
    fun back() { if (stack.isNotEmpty()) stack = stack.dropLast(1) else onBack() }
    BackHandler(enabled = stack.isNotEmpty() || query.isNotEmpty()) { if (stack.isEmpty()) query = "" else back() }
    val toggleBookmark: (GuideStep) -> Unit = { step ->
        val on = step.id !in bookmarks
        GuideRepository.setBookmarked(context, step.id, on)
        bookmarks = if (on) bookmarks + step.id else bookmarks - step.id
    }
    val cards = StepCallbacks(
        bookmarks = bookmarks,
        onBookmark = toggleBookmark,
        onEvidence = { title, refs -> sheet = title to refs },
        textScale = state.textScale,
        onLink = { link -> if (link == "qibla") actions.onOpenQibla() },
    )
    val page = stack.lastOrNull()
    when {
        page == null -> GuideHome(g, query, { query = it }, actions, cards, onBack = onBack, onOpen = ::open)
        page.startsWith("topic:") -> g.topics.firstOrNull { it.id == page.removePrefix("topic:") }
            ?.let { TopicPage(g, it, onBack = ::back, onOpen = ::open) } ?: back()
        page.startsWith("section:") -> {
            val parts = page.removePrefix("section:").split(':')
            g.sections[parts[0]]?.let {
                SectionPage(g, it, parts.getOrNull(1), actions, cards, onBack = ::back, onWalk = { open("walk:${it.id}") }, onCount = { open("count:${it.id}") })
            } ?: back()
        }
        page.startsWith("walk:") -> g.sections[page.removePrefix("walk:")]
            ?.let {
                if (io.github.arcm111.dhikra.FeatureFlags.GUIDE_ILLUSTRATIONS) Walkthrough(g, it, cards, onBack = ::back)
                else PlainWalkthrough(g, it, cards, onBack = ::back)
            } ?: back()
        page.startsWith("count:") -> g.sections[page.removePrefix("count:")]
            ?.let { CounterReader(g, it, state, actions, onClose = ::back) } ?: back()
        page == "bookmarks" -> HitsPage(
            title = stringResource(R.string.guide_bookmarks),
            empty = stringResource(R.string.guide_bookmarks_empty),
            hits = bookmarks.mapNotNull { g.find(it) }.sortedWith(compareBy({ g.topics.indexOfFirst { t -> it.section.id in t.sectionIds } }, { it.section.id }, { it.step.order })),
            onBack = ::back,
            onOpen = { open("section:${it.section.id}:${it.step.id}") },
        )
        page == "sources" -> SourcesPage(onBack = ::back)
        else -> back()
    }
    sheet?.let { (title, refs) -> EvidenceSheet(g, title, refs, state.textScale, onDismiss = { sheet = null }) }
}

/** What a step card does, and the text size it is read at. */
private class StepCallbacks(
    val bookmarks: Set<String>,
    val onBookmark: (GuideStep) -> Unit,
    val onEvidence: (title: String, refs: List<EvidenceRef>) -> Unit,
    val textScale: Float,
    /** A step's link followed, e.g. "qibla". */
    val onLink: (String) -> Unit = {},
)


/** The app's text size (saved, and used by every reader). */
@Composable
private fun TextSizeButton(actions: HomeActions) {
    val label = stringResource(R.string.action_text_size)
    IconButton(onClick = actions.onTextSize, modifier = Modifier.semantics { contentDescription = label }) {
        Text(stringResource(R.string.text_size_glyph), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** A topic's icon by its key in topics.json. */
private fun topicIcon(key: String): ImageVector = when (key) {
    "water_drop", "shower" -> DropIcon
    "hand" -> PrayingHandsIcon
    "list", "table" -> TaskIcon
    "prayer", "sujud" -> PrayerIcon
    "clock" -> TodayIcon
    "moon" -> CrescentIcon
    "mosque" -> MosqueIcon
    "beads" -> BeadsIcon
    else -> SunIcon
}

@Composable
private fun GuideHome(
    guide: Guide,
    query: String,
    onQuery: (String) -> Unit,
    actions: HomeActions,
    cards: StepCallbacks,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val key = ArabicText.searchKey(query)
    Scaffold(
        topBar = {
            PageHeader(
                title = stringResource(R.string.guide_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onOpen("bookmarks") }) { Icon(BookmarksIcon, stringResource(R.string.guide_bookmarks)) }
                    TextSizeButton(actions)
                },
                below = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.guide_search)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.cancel)) }
                        },
                        colors = dhikraFieldColors(),
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    )
                },
            )
        },
        containerColor = scheme.background,
    ) { padding ->
        val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp)
        if (key.isNotEmpty()) {
            val hits = remember(key, guide) { guide.search(query) }
            HitList(hits, stringResource(R.string.guide_no_results), contentPadding) { onOpen("section:${it.section.id}:${it.step.id}") }
            return@Scaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(guide.topics, key = { it.id }) { topic ->
                val ready = topic.sectionIds.isNotEmpty()
                Surface(
                    onClick = { onOpen("topic:${topic.id}") },
                    enabled = ready,
                    shape = MaterialTheme.shapes.large,
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
                    shadowElevation = if (ready) 1.dp else 0.dp,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp).then(if (ready) Modifier else Modifier.background(Color.Transparent)),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val tint = if (ready) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f)
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = 0.09f)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(topicIcon(topic.icon), null, tint = tint, modifier = Modifier.size(24.dp)) }
                        Text(
                            topic.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ready) scheme.onSurface else scheme.onSurfaceVariant,
                            minLines = 2,
                            maxLines = 2,
                        )
                        Text(
                            if (ready) pluralStringResource(R.plurals.guide_sections, topic.sectionIds.size, uiDigits(topic.sectionIds.size))
                            else stringResource(R.string.guide_coming),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // Where every text comes from: under the topics (the header keeps room for the title).
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { onOpen("sources") }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(InfoIcon, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.guide_sources))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicPage(guide: Guide, topic: GuideTopic, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Scaffold(topBar = { PageHeader(title = topic.title, onBack = onBack) }, containerColor = scheme.background) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(guide.sectionsOf(topic), key = { it.id }) { section ->
                Surface(
                    onClick = { onOpen("section:${section.id}") },
                    shape = MaterialTheme.shapes.medium,
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (section.intro.isNotBlank()) Text(section.intro, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            Text(
                                pluralStringResource(R.plurals.guide_steps, section.steps.size, uiDigits(section.steps.size)),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionPage(
    guide: Guide,
    section: GuideSection,
    focus: String?,
    actions: HomeActions,
    cards: StepCallbacks,
    onBack: () -> Unit,
    onWalk: (GuideSection) -> Unit,
    onCount: (GuideSection) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    LaunchedEffect(section.id, focus) {
        val i = section.steps.indexOfFirst { it.id == focus }
        if (i >= 0) list.scrollToItem(i + 1)
    }
    Scaffold(
        topBar = {
            PageHeader(
                title = section.title,
                onBack = onBack,
                actions = { TextSizeButton(actions) },
            )
        },
        containerColor = scheme.background,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (section.intro.isNotBlank()) Text(section.intro, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                    section.table?.let { PrayersTable(guide.prayers, rawatib = it == "rawatib") }
                    if (section.counter) {
                        Button(onClick = { onCount(section) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(io.github.arcm111.dhikra.ui.components.BeadsIcon, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.guide_counter_read))
                        }
                    }
                    if (section.walkthrough) {
                        Button(onClick = { onWalk(section) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.guide_walkthrough))
                        }
                    }
                }
            }
            items(section.steps, key = { it.id }) { step ->
                StepCard(guide, step, cards, highlighted = step.id == focus)
            }
        }
    }
}

/** The step's source, short: "البخاري ١٥٩ · المائدة ٦". */
private fun shortSources(guide: Guide, refs: List<EvidenceRef>): String = refs.mapNotNull { ref ->
    val e = guide.evidence[ref.key] ?: return@mapNotNull null
    if (e.collection == null) "${e.surah} ${uiDigits(e.verseKey?.substringAfter(':').orEmpty())}"
    else "${COLLECTION_AR[e.collection] ?: e.collection} ${uiDigits(e.number.takeWhile { it.isDigit() })}"
}.distinct().joinToString(" · ")

private val COLLECTION_AR = mapOf(
    "bukhari" to "البخاري", "muslim" to "مسلم", "abudawud" to "أبو داود",
    "tirmidhi" to "الترمذي", "nasai" to "النسائي", "ibnmajah" to "ابن ماجه",
)

@Composable
private fun StepCard(guide: Guide, step: GuideStep, cards: StepCallbacks, highlighted: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val bookmarked = step.id in cards.bookmarks
    var variantsOpen by rememberSaveable(step.id) { mutableStateOf(false) }
    Surface(
        onClick = { if (step.evidence.isNotEmpty()) cards.onEvidence(step.text, step.evidence) },
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, if (highlighted) scheme.primary else scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(scheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) { Text(uiDigits(step.order), style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.width(12.dp))
            // Its drawing, small, at the far side of the card.
            val drawing: @Composable () -> Unit = {
                step.figure?.takeIf { io.github.arcm111.dhikra.FeatureFlags.GUIDE_ILLUSTRATIONS }
                    ?.let { GuideFigure(it, Modifier.padding(start = 10.dp, end = 12.dp).size(64.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    step.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = (17 * cards.textScale).sp,
                    lineHeight = (27 * cards.textScale).sp,
                    fontWeight = FontWeight.Medium,
                )
                guide.words(step.shown)?.let { words ->
                    Text(
                        words,
                        fontFamily = MushafFont,
                        fontSize = (22 * cards.textScale).sp,
                        lineHeight = (40 * cards.textScale).sp,
                        color = scheme.primary,
                    )
                }
                Chips(step)
                if (step.notes.isNotBlank()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(NoteIcon, null, tint = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(step.notes, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                if (step.evidence.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ScrollIcon, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.guide_evidence_line, shortSources(guide, step.evidence)),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                }
                step.link?.let { link -> LinkButton(link, cards.onLink) }
                if (step.variants.isNotEmpty()) {
                    TextButton(onClick = { variantsOpen = !variantsOpen }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                        Text(stringResource(R.string.guide_variants, uiDigits(step.variants.size)))
                    }
                    if (variantsOpen) {
                        step.variants.forEach { v ->
                            Surface(
                                onClick = { cards.onEvidence(v.text, v.evidence) },
                                shape = MaterialTheme.shapes.medium,
                                color = scheme.primary.copy(alpha = 0.05f),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(v.text, style = MaterialTheme.typography.bodyLarge, fontSize = (16 * cards.textScale).sp)
                                    guide.words(v.shown)?.let { words ->
                                        Text(words, fontFamily = MushafFont, fontSize = (20 * cards.textScale).sp, lineHeight = (36 * cards.textScale).sp, color = scheme.primary)
                                    }
                                    Text(shortSources(guide, v.evidence), style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
            drawing()
            IconButton(onClick = { cards.onBookmark(step) }) {
                Icon(
                    if (bookmarked) BookmarkFilledIcon else BookmarkIcon,
                    stringResource(if (bookmarked) R.string.guide_unbookmark else R.string.guide_bookmark),
                    tint = if (bookmarked) LocalDhikraPalette.current.doneText else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A step's link to elsewhere in the app: the qibla compass. */
@Composable
private fun LinkButton(link: String, onLink: (String) -> Unit) {
    if (link != "qibla") return
    OutlinedButton(onClick = { onLink(link) }, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(io.github.arcm111.dhikra.ui.components.CompassIcon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.guide_open_qibla))
    }
}

/**
 * The five prayers as a table: their fard rak'ahs and how many are recited aloud ([rawatib] false),
 * or their regular sunnah before and after ([rawatib] true). The evidence is in the steps below it.
 */
@Composable
private fun PrayersTable(rows: List<PrayerRow>, rawatib: Boolean) {
    if (rows.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val headers = if (rawatib) listOf(R.string.guide_col_prayer, R.string.guide_col_before, R.string.guide_col_after)
    else listOf(R.string.guide_col_prayer, R.string.guide_col_fard, R.string.guide_col_recitation)
    fun count(n: Int) = if (n == 0) "—" else uiDigits(n)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().background(scheme.primary.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                headers.forEachIndexed { i, h ->
                    Text(
                        stringResource(h),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                        textAlign = if (i == 0) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier.weight(if (i == 0) 1.2f else 1f).semantics { heading() },
                    )
                }
            }
            rows.forEachIndexed { r, row ->
                if (r > 0) HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                val cells = if (rawatib) listOf(
                    if (row.beforeAlt > 0) stringResource(R.string.guide_or, count(row.before), count(row.beforeAlt)) else count(row.before),
                    count(row.after),
                ) else listOf(
                    count(row.fard),
                    when (row.jahr) {
                        0 -> stringResource(R.string.guide_silent)
                        row.fard -> stringResource(R.string.guide_aloud)
                        else -> stringResource(R.string.guide_aloud_first, uiDigits(row.jahr))
                    },
                )
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
                    cells.forEach { c ->
                        Text(c, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (rawatib) {
                Text(
                    stringResource(R.string.guide_rawatib_total, uiDigits(rows.sumOf { it.before + it.after })),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().background(scheme.primary.copy(alpha = 0.04f)).padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** The ruling (its colour and its name), how many times, and the review state of a step not yet reviewed. */
@Composable
private fun Chips(step: GuideStep) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        step.ruling?.let { r ->
            val (ink, container) = when (r) {
                Ruling.FARD -> palette.quran.ink to palette.quran.container
                Ruling.RUKN -> palette.quran.ink to palette.quran.container
                Ruling.WAJIB -> palette.dua.ink to palette.dua.container
                Ruling.SHART -> palette.slate.ink to palette.slate.container
                Ruling.SUNNAH -> palette.dhikr.ink to palette.dhikr.container
                Ruling.MUSTAHAB -> palette.task.ink to palette.task.container
                Ruling.MAKRUH -> scheme.onSurfaceVariant to scheme.surfaceVariant
                Ruling.MUBTIL -> scheme.error to scheme.errorContainer.copy(alpha = 0.5f)
            }
            Chip(stringResource(rulingName(r)), ink, container)
        }
        if (step.repeat > 1) Chip("×" + uiDigits(step.repeat), scheme.onSurfaceVariant, scheme.surfaceVariant.copy(alpha = 0.6f))
        if (step.status == StepStatus.NEEDS_EVIDENCE) Chip(stringResource(R.string.guide_needs_evidence), scheme.error, scheme.errorContainer.copy(alpha = 0.4f))
        else if (step.status != StepStatus.REVIEWED) Chip(stringResource(R.string.guide_draft), palette.doneText, palette.done.copy(alpha = 0.14f))
    }
}

private fun rulingName(r: Ruling) = when (r) {
    Ruling.FARD -> R.string.guide_ruling_fard
    Ruling.RUKN -> R.string.guide_ruling_rukn
    Ruling.WAJIB -> R.string.guide_ruling_wajib
    Ruling.SHART -> R.string.guide_ruling_shart
    Ruling.SUNNAH -> R.string.guide_ruling_sunnah
    Ruling.MUSTAHAB -> R.string.guide_ruling_mustahab
    Ruling.MAKRUH -> R.string.guide_ruling_makruh
    Ruling.MUBTIL -> R.string.guide_ruling_mubtil
}

@Composable
private fun Chip(text: String, ink: Color, container: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = ink,
        modifier = Modifier.clip(CircleShape).background(container).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** "رواه البخاري (١٥٩)" or "سورة المائدة، الآية ٦". */
@Composable
private fun sourceLine(e: EvidenceText): String =
    if (e.collection == null) stringResource(R.string.guide_source_quran, e.surah.orEmpty(), uiDigits(e.verseKey?.substringAfter(':').orEmpty()))
    else stringResource(R.string.guide_source_hadith, COLLECTION_AR[e.collection] ?: e.collection, uiDigits(e.number.takeWhile { it.isDigit() }))

/** A step's evidence: each hadith or verse in full, the phrase that is the evidence highlighted. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EvidenceSheet(guide: Guide, title: String, refs: List<EvidenceRef>, textScale: Float, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = scheme.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.guide_evidence), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            refs.forEachIndexed { i, ref ->
                val e = guide.evidence[ref.key] ?: return@forEachIndexed
                if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                val source = sourceLine(e)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(source, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.primary, modifier = Modifier.weight(1f))
                    e.grade?.let { g ->
                        Chip(if (e.grader != null) stringResource(R.string.guide_grade_by, g, e.grader) else g, palette.quran.ink, palette.quran.container)
                    }
                }
                val range = ref.excerpt.takeIf { it.isNotBlank() }?.let { ArabicText.locate(e.text, it) }
                val highlight = SpanStyle(background = palette.done.copy(alpha = 0.22f), fontWeight = FontWeight.Bold)
                val annotated: AnnotatedString = buildAnnotatedString {
                    if (range == null) append(e.text) else {
                        append(e.text.substring(0, range.first))
                        withStyle(highlight) { append(e.text.substring(range.first, range.last + 1)) }
                        append(e.text.substring(range.last + 1))
                    }
                }
                Text(
                    annotated,
                    fontFamily = MushafFont,
                    fontSize = (20 * textScale).sp,
                    lineHeight = (38 * textScale).sp,
                    textAlign = TextAlign.Start,
                )
                val words = range?.let { e.text.substring(it.first, it.last + 1) } ?: e.text
                val copyText = "$words\n— $source"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(copyText))
                        Toast.makeText(context, R.string.guide_copied, Toast.LENGTH_SHORT).show()
                    }) { Text(stringResource(R.string.guide_copy)) }
                    OutlinedButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, copyText)
                        context.startActivity(Intent.createChooser(send, null))
                    }) { Text(stringResource(R.string.guide_share)) }
                }
                e.hadeethencId?.let { HadeethEncBlock(it, textScale) }
            }
        }
    }
}

/** A section followed one step per screen, with back and next, its evidence a tap away. */
@Composable
private fun Walkthrough(guide: Guide, section: GuideSection, cards: StepCallbacks, onBack: () -> Unit) {
    val pager = rememberPagerState { section.steps.size }
    val scope = rememberCoroutineScope()
    // Full screen, on a deep blue: the app's own pieces (buttons, chips, the progress) in its blues.
    io.github.arcm111.dhikra.ui.components.LightStatusBarIcons()
    io.github.arcm111.dhikra.ui.components.LightNavigationBarIcons()
    MaterialTheme(colorScheme = walkthroughColors(MaterialTheme.colorScheme), typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(WalkthroughTop, FigureBlue, WalkthroughBottom)))) {
    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close), tint = Color.White) }
                Text(section.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                LinearProgressIndicator(
                    progress = { (pager.currentPage + 1f) / section.steps.size },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    trackColor = Color.White.copy(alpha = 0.15f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.guide_previous)) }
                    Text(
                        stringResource(R.string.guide_step_of, uiDigits(pager.currentPage + 1), uiDigits(section.steps.size)),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    val last = pager.currentPage == section.steps.lastIndex
                    Button(
                        onClick = { if (last) onBack() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(if (last) R.string.guide_done else R.string.guide_next)) }
                }
            }
        },
        containerColor = Color.Transparent,
        contentColor = Color.White,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().padding(padding)) { i ->
            val step = section.steps[i]
            // Shown: its drawing moves, and its words come one part at a time (staying until Next).
            val shown = pager.currentPage == i
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // What is done, large, on the screen's own blue; moving while shown.
                step.figure?.let { GuideFigure(it, Modifier.fillMaxWidth().widthIn(max = 340.dp).aspectRatio(1f), animate = shown, panel = false) }
                Text(
                    uiDigits(step.order),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                StepCaptions(step, shown, cards.textScale)
                guide.words(step.shown)?.let { words ->
                    Text(words, fontFamily = MushafFont, fontSize = (26 * cards.textScale).sp, lineHeight = (46 * cards.textScale).sp, color = scheme.primary, textAlign = TextAlign.Center)
                }
                Chips(step)
                if (step.notes.isNotBlank()) Text(step.notes, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                if (step.evidence.isNotEmpty()) {
                    OutlinedButton(onClick = { cards.onEvidence(step.text, step.evidence) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(ScrollIcon, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.guide_evidence_line, shortSources(guide, step.evidence)))
                    }
                }
                step.link?.let { link -> LinkButton(link, cards.onLink) }
                if (step.variants.isNotEmpty()) {
                    Text(stringResource(R.string.guide_variants, uiDigits(step.variants.size)), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    step.variants.forEach { v ->
                        Surface(
                            onClick = { cards.onEvidence(v.text, v.evidence) },
                            shape = MaterialTheme.shapes.medium,
                            color = scheme.primary.copy(alpha = 0.05f),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(v.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                                guide.words(v.shown)?.let { words ->
                                    Text(words, fontFamily = MushafFont, fontSize = (20 * cards.textScale).sp, lineHeight = (36 * cards.textScale).sp, color = scheme.primary, textAlign = TextAlign.Center)
                                }
                                Text(shortSources(guide, v.evidence), style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }
}

/** The step by step's blues, top to bottom (round [FigureBlue] in the middle). */
private val WalkthroughTop = Color(0xFF0A2140)
private val WalkthroughBottom = Color(0xFF16477A)

/** The app's colours for the step by step, on its deep blue: light blue for what is done, white words. */
private fun walkthroughColors(base: androidx.compose.material3.ColorScheme) = base.copy(
    primary = Color(0xFFA9D3FF),
    onPrimary = Color(0xFF0A2140),
    primaryContainer = Color(0xFF1E4F84),
    onPrimaryContainer = Color.White,
    background = FigureBlue,
    onBackground = Color.White,
    surface = Color(0xFF123A66),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB9CCE3),
    surfaceVariant = Color(0xFF1B456F),
    surfaceContainerLowest = Color(0xFF123A66),
    outline = Color.White.copy(alpha = 0.45f),
    outlineVariant = Color.White.copy(alpha = 0.2f),
)

/** How long each part of a step's words waits before the next shows (ms). */
private const val CAPTION_MS = 1600L

/**
 * The step's words one part at a time — cut where it pauses («،» «:» «؛») — each fading in after
 * the last while the step is [shown], all of them staying until the next step; for a step done
 * more than once (×٣), its count lit one by one as the drawing loops.
 */
@Composable
private fun StepCaptions(step: GuideStep, shown: Boolean, textScale: Float) {
    val parts = remember(step.id) { step.text.split(Regex("(?<=[،:؛])\\s+")).filter { it.isNotBlank() } }
    var revealed by rememberSaveable(step.id) { mutableIntStateOf(0) }
    var counted by rememberSaveable(step.id) { mutableIntStateOf(0) }
    LaunchedEffect(shown) {
        if (!shown) return@LaunchedEffect
        if (revealed == 0) revealed = 1
        while (revealed < parts.size) {
            kotlinx.coroutines.delay(CAPTION_MS)
            revealed++
        }
    }
    LaunchedEffect(shown) {
        if (!shown || step.repeat <= 1) return@LaunchedEffect
        while (counted < step.repeat) {
            counted++
            kotlinx.coroutines.delay(FIGURE_CYCLE_MS.toLong())
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEachIndexed { index, part ->
            androidx.compose.animation.AnimatedVisibility(
                visible = index < revealed,
                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(500)) +
                    androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(500)) { it / 3 },
            ) {
                Text(
                    part,
                    fontSize = ((if (index == 0) 24 else 20) * textScale).sp,
                    lineHeight = ((if (index == 0) 36 else 31) * textScale).sp,
                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (index == 0) Color.White else Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (step.repeat > 1) {
            // «١ • ٢ • ٣»: the times done so far lit.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                for (n in 1..step.repeat) {
                    val lit = n <= counted
                    Box(
                        Modifier.size(30.dp).clip(CircleShape)
                            .background(if (lit) MustardLight else Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            uiDigits(n),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (lit) FigureBlue else Color.White.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }
}

/** The step by step as it was before the drawings (while [FeatureFlags.GUIDE_ILLUSTRATIONS] is off). */
@Composable
private fun PlainWalkthrough(guide: Guide, section: GuideSection, cards: StepCallbacks, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val pager = rememberPagerState { section.steps.size }
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = { PageHeader(title = section.title, onBack = onBack) },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(scheme.background).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                LinearProgressIndicator(
                    progress = { (pager.currentPage + 1f) / section.steps.size },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.guide_previous)) }
                    Text(
                        stringResource(R.string.guide_step_of, uiDigits(pager.currentPage + 1), uiDigits(section.steps.size)),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    val last = pager.currentPage == section.steps.lastIndex
                    Button(
                        onClick = { if (last) onBack() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(if (last) R.string.guide_done else R.string.guide_next)) }
                }
            }
        },
        containerColor = scheme.background,
    ) { padding ->
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().padding(padding)) { i ->
            val step = section.steps[i]
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(scheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) { Text(uiDigits(step.order), style = MaterialTheme.typography.headlineSmall, color = scheme.primary, fontWeight = FontWeight.SemiBold) }
                Text(
                    step.text,
                    fontSize = (24 * cards.textScale).sp,
                    lineHeight = (36 * cards.textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                guide.words(step.shown)?.let { words ->
                    Text(words, fontFamily = MushafFont, fontSize = (26 * cards.textScale).sp, lineHeight = (46 * cards.textScale).sp, color = scheme.primary, textAlign = TextAlign.Center)
                }
                Chips(step)
                if (step.notes.isNotBlank()) Text(step.notes, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                if (step.evidence.isNotEmpty()) {
                    OutlinedButton(onClick = { cards.onEvidence(step.text, step.evidence) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(ScrollIcon, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.guide_evidence_line, shortSources(guide, step.evidence)))
                    }
                }
                step.link?.let { link -> LinkButton(link, cards.onLink) }
                if (step.variants.isNotEmpty()) {
                    Text(stringResource(R.string.guide_variants, uiDigits(step.variants.size)), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    step.variants.forEach { v ->
                        Surface(
                            onClick = { cards.onEvidence(v.text, v.evidence) },
                            shape = MaterialTheme.shapes.medium,
                            color = scheme.primary.copy(alpha = 0.05f),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(v.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                                guide.words(v.shown)?.let { words ->
                                    Text(words, fontFamily = MushafFont, fontSize = (20 * cards.textScale).sp, lineHeight = (36 * cards.textScale).sp, color = scheme.primary, textAlign = TextAlign.Center)
                                }
                                Text(shortSources(guide, v.evidence), style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HitsPage(title: String, empty: String, hits: List<GuideHit>, onBack: () -> Unit, onOpen: (GuideHit) -> Unit) {
    Scaffold(topBar = { PageHeader(title = title, onBack = onBack) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        HitList(hits, empty, PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp), onOpen)
    }
}

/** Steps found (or bookmarked), each under its section's name; opens the section at the step. */
@Composable
private fun HitList(hits: List<GuideHit>, empty: String, padding: PaddingValues, onOpen: (GuideHit) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hits.isEmpty()) item { Text(empty, color = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        itemsIndexed(hits, key = { _, h -> h.step.id }) { _, hit ->
            Surface(
                onClick = { onOpen(hit) },
                shape = MaterialTheme.shapes.medium,
                color = scheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(hit.section.title, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                    Spacer(Modifier.height(2.dp))
                    Text(hit.step.text, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/**
 * The adhkar after prayer in the full-screen reader with its bead counter, each to its count. The
 * counts are kept only while it is open: nothing is added to the day's progress.
 */
@Composable
private fun CounterReader(guide: Guide, section: GuideSection, state: UiState, actions: HomeActions, onClose: () -> Unit) {
    val counts = remember { mutableStateMapOf<String, Int>() }
    val program = remember(section) {
        ProgramSection(
            id = "guide-${section.id}",
            title = section.title,
            items = section.steps.mapNotNull { step ->
                // Only what has words to say (the surahs and Ayat al-Kursi are read from the mushaf).
                val words = guide.words(step.shown) ?: return@mapNotNull null
                ProgramItem(
                    id = "guide:${step.id}",
                    type = ItemType.DHIKR,
                    title = section.title,
                    text = words,
                    count = step.repeat.coerceAtLeast(1),
                    source = shortSources(guide, step.evidence),
                    note = step.notes,
                )
            },
        )
    }
    if (program.items.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val local = state.copy(progress = counts.toMap())
    val counting = remember(actions) {
        HomeActions(
            onSelectSection = {}, onSelectProgram = {}, onCreateProgram = {}, onEdit = {}, onOpenCollection = {},
            onOpenSettings = {}, onTextSize = actions.onTextSize, onResetToday = {},
            onIncrement = { item -> counts[item.id] = ((counts[item.id] ?: 0) + 1).coerceAtMost(item.target) },
            onDecrement = { item -> counts[item.id] = ((counts[item.id] ?: 0) - 1).coerceAtLeast(0) },
            onRepetitionRead = { _, _ -> },
            onSetComplete = { item, done -> counts[item.id] = if (done) item.target else 0 },
            onResetItem = { item -> counts.remove(item.id) },
        )
    }
    StepReader(section = program, startId = program.items.first().id, state = local, actions = counting, onClose = { onClose() })
}

/**
 * HadeethEnc.com's explanation of a hadith, fetched when asked (after the user agrees to go online
 * once), kept on the phone, and shown as they publish it, with their name.
 */
@Composable
private fun HadeethEncBlock(id: String, textScale: Float) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(HadeethEnc.enabled(context)) }
    var asking by remember { mutableStateOf(false) }
    var open by remember(id) { mutableStateOf(false) }
    var loading by remember(id) { mutableStateOf(false) }
    var failed by remember(id) { mutableStateOf(false) }
    var entry by remember(id) { mutableStateOf<HadeethEncEntry?>(null) }
    fun load() {
        open = true
        failed = false
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                HadeethEnc.cached(context, id) ?: runCatching { HadeethEnc.fetch(context, id) }.getOrNull()
            }
            entry = result
            failed = result == null
            loading = false
        }
    }
    if (!open) {
        OutlinedButton(onClick = { if (enabled) load() else asking = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(InfoIcon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.guide_explanation))
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.guide_explain_title)) },
            text = { Text(stringResource(R.string.guide_explain_ask)) },
            confirmButton = {
                TextButton(onClick = {
                    HadeethEnc.setEnabled(context, true)
                    enabled = true
                    asking = false
                    load()
                }) { Text(stringResource(R.string.guide_enable)) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (!open) return
    Surface(shape = MaterialTheme.shapes.large, color = scheme.primary.copy(alpha = 0.05f), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val e = entry
            when {
                loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.guide_explain_loading), style = MaterialTheme.typography.bodyMedium)
                }
                failed || e == null -> {
                    Text(stringResource(R.string.guide_explain_failed), style = MaterialTheme.typography.bodyMedium, color = scheme.error)
                    TextButton(onClick = { load() }) { Text(stringResource(R.string.guide_retry)) }
                }
                else -> {
                    Text(stringResource(R.string.guide_explain_source), style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(e.hadeeth, fontFamily = MushafFont, fontSize = (18 * textScale).sp, lineHeight = (32 * textScale).sp)
                    Text(listOf(e.attribution, e.grade).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    if (e.explanation.isNotBlank()) {
                        Text(stringResource(R.string.guide_explain_heading), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(e.explanation, style = MaterialTheme.typography.bodyMedium, fontSize = (15 * textScale).sp, lineHeight = (25 * textScale).sp)
                    }
                    if (e.hints.isNotEmpty()) {
                        Text(stringResource(R.string.guide_hints), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        e.hints.forEach { h -> Text("• $h", style = MaterialTheme.typography.bodyMedium, fontSize = (15 * textScale).sp, lineHeight = (24 * textScale).sp) }
                    }
                    if (e.wordsMeanings.isNotEmpty()) {
                        Text(stringResource(R.string.guide_words), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        e.wordsMeanings.forEach { (w, m) -> Text("$w: $m", style = MaterialTheme.typography.bodyMedium) }
                    }
                    if (e.reference.isNotBlank()) {
                        Text(stringResource(R.string.guide_references), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(e.reference, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { uri.openUri("${HadeethEnc.SITE}/ar/browse/hadith/${e.id}") }) {
                        Text("HadeethEnc.com")
                    }
                }
            }
        }
    }
}

/** HadeethEnc's terms, and the switch for fetching its explanations. */
@Composable
private fun HadeethEncSource() {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var on by remember { mutableStateOf(HadeethEnc.enabled(context)) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.guide_src_hadeethenc), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.guide_src_hadeethenc_details), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.guide_src_hadeethenc_switch), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = on, onCheckedChange = { on = it; HadeethEnc.setEnabled(context, it) })
            }
            TextButton(onClick = { uri.openUri(HadeethEnc.SITE) }, contentPadding = PaddingValues(0.dp)) {
                Text(HadeethEnc.SITE, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** «المصادر والتراخيص»: where every text comes from, under what licence. */
@Composable
private fun SourcesPage(onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    val rows = listOf(
        Triple(R.string.guide_src_hadith, R.string.guide_src_hadith_details, "https://github.com/fawazahmed0/hadith-api"),
        Triple(R.string.guide_src_grades, R.string.guide_src_grades_details, "https://github.com/fawazahmed0/hadith-api"),
        Triple(R.string.guide_src_quran, R.string.guide_src_quran_details, "https://tanzil.net"),
        Triple(R.string.guide_src_fonts, R.string.guide_src_fonts_details, "https://openfontlicense.org"),
    )
    Scaffold(topBar = { PageHeader(title = stringResource(R.string.guide_sources), onBack = onBack) }, containerColor = scheme.background) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Text(stringResource(R.string.guide_src_intro), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp)) }
            item(key = "hadeethenc") { HadeethEncSource() }
            items(rows) { (title, details, url) ->
                Surface(
                    onClick = { uri.openUri(url) },
                    shape = MaterialTheme.shapes.medium,
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(details), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Text(url, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                    }
                }
            }
        }
    }
}
