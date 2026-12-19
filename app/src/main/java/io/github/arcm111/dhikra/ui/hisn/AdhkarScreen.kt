package io.github.arcm111.dhikra.ui.hisn

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.HisnChapter
import io.github.arcm111.dhikra.data.HisnDatabase
import io.github.arcm111.dhikra.data.HisnText
import io.github.arcm111.dhikra.data.HisnTheme
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.BeadsIcon
import io.github.arcm111.dhikra.ui.components.BowlIcon
import io.github.arcm111.dhikra.ui.components.CareIcon
import io.github.arcm111.dhikra.ui.components.DropIcon
import io.github.arcm111.dhikra.ui.components.FamilyIcon
import io.github.arcm111.dhikra.ui.components.FavouriteFilledIcon
import io.github.arcm111.dhikra.ui.components.FavouriteIcon
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.HouseIcon
import io.github.arcm111.dhikra.ui.components.KaabaIcon
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.PeopleIcon
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.PrayingHandsIcon
import io.github.arcm111.dhikra.ui.components.RainIcon
import io.github.arcm111.dhikra.ui.components.RoadIcon
import io.github.arcm111.dhikra.ui.components.ShieldIcon
import io.github.arcm111.dhikra.ui.components.SunIcon
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «الأذكار والأدعية»: Hisn al-Muslim's occasions by purpose — themes as a grid of cards, a theme's
 * occasions as a list — or found by their words (an occasion's name, or any text's). An occasion
 * reads in the full-screen reader, its texts one after the other; a text can be kept as a favourite
 * or added to a section of the program (copied into the program's library then).
 */
@Composable
fun AdhkarScreen(state: UiState, actions: HomeActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { HisnDatabase.get(context) }
    val english = AppLanguage.current == AppLanguage.EN
    val data by produceState<Pair<List<HisnTheme>, List<HisnChapter>>?>(null, english) {
        value = withContext(Dispatchers.IO) { database.themes(english) to database.chapters() }
    }
    var themeId by rememberSaveable { mutableStateOf<Int?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    // Reading: the occasion, and the text to start at (a search result), else its first.
    var reading by remember { mutableStateOf<Pair<HisnChapter, Int?>?>(null) }

    val open = reading
    if (open != null) {
        ChapterReader(open.first, open.second, state, actions, onClose = { reading = null })
        return
    }
    val themes = data?.first.orEmpty()
    val chapters = data?.second.orEmpty()
    val theme = themes.firstOrNull { it.id == themeId }
    val key = ArabicText.searchKey(query)
    BackHandler(enabled = key.isNotEmpty() || theme != null) { if (key.isNotEmpty()) query = "" else themeId = null }

    Scaffold(
        topBar = {
            PageHeader(
                title = theme?.name ?: stringResource(R.string.adhkar_title),
                onBack = { if (theme != null) themeId = null else onBack() },
                below = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.adhkar_search)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.cancel)) }
                        },
                        colors = dhikraFieldColors(),
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    )
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp)
        when {
            data == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            key.isNotEmpty() -> SearchResults(key, chapters, database, contentPadding, onOpen = { chapter, text -> reading = chapter to text })
            theme != null -> ThemeChapters(chapters.filter { it.theme == theme.id }, contentPadding, onOpen = { reading = it to null })
            else -> ThemeGrid(themes, chapters, contentPadding, onTheme = { themeId = it.id })
        }
    }
}

/** A theme's icon, by its key. */
private fun themeIcon(key: String): ImageVector = when (key) {
    "day" -> SunIcon
    "prayer" -> PrayerIcon
    "home" -> HouseIcon
    "purity" -> DropIcon
    "food" -> BowlIcon
    "travel" -> RoadIcon
    "dhikr" -> BeadsIcon
    "distress" -> PrayingHandsIcon
    "protection" -> ShieldIcon
    "illness" -> CareIcon
    "nature" -> RainIcon
    "family" -> FamilyIcon
    "people" -> PeopleIcon
    "hajj" -> KaabaIcon
    else -> BeadsIcon
}

/** The themes, two to a row: each its icon, name and how many occasions; the book credited under them. */
@Composable
private fun ThemeGrid(themes: List<HisnTheme>, chapters: List<HisnChapter>, padding: PaddingValues, onTheme: (HisnTheme) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val counts = remember(chapters) { chapters.groupingBy { it.theme }.eachCount() }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = padding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(themes, key = { it.id }) { theme ->
            Surface(
                onClick = { onTheme(theme) },
                shape = MaterialTheme.shapes.large,
                color = scheme.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 1.dp,
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(scheme.primary.copy(alpha = 0.09f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(themeIcon(theme.key), null, tint = scheme.primary, modifier = Modifier.size(24.dp)) }
                    Text(
                        theme.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val n = counts[theme.id] ?: 0
                    Text(
                        pluralStringResource(R.plurals.adhkar_occasions, n, uiDigits(n)),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                stringResource(R.string.adhkar_credit),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
    }
}

/** A theme's occasions, each a card: its name and how many texts. */
@Composable
private fun ThemeChapters(chapters: List<HisnChapter>, padding: PaddingValues, onOpen: (HisnChapter) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(chapters, key = { it.id }) { chapter -> ChapterRow(chapter) { onOpen(chapter) } }
    }
}

@Composable
private fun ChapterRow(chapter: HisnChapter, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(chapter.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    pluralStringResource(R.plurals.adhkar_texts, chapter.textCount, uiDigits(chapter.textCount)),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            // (Auto-mirrored: pointing onward in either direction of reading.)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
        }
    }
}

/** What answers the search: occasions by name, then texts by their words (each under its occasion). */
@Composable
private fun SearchResults(
    key: String,
    chapters: List<HisnChapter>,
    database: HisnDatabase,
    padding: PaddingValues,
    onOpen: (HisnChapter, Int?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val byName = remember(key, chapters) { chapters.filter { it.search.contains(key) } }
    val texts by produceState(emptyList<HisnText>(), key) { value = withContext(Dispatchers.IO) { database.search(key) } }
    val chapterOf = remember(chapters) { chapters.associateBy { it.id } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (byName.isEmpty() && texts.isEmpty()) {
            item { Text(stringResource(R.string.adhkar_none), color = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        }
        if (byName.isNotEmpty()) {
            item { ResultHeading(stringResource(R.string.adhkar_results_occasions)) }
            items(byName, key = { "c${it.id}" }) { chapter -> ChapterRow(chapter) { onOpen(chapter, null) } }
        }
        if (texts.isNotEmpty()) {
            item { ResultHeading(stringResource(R.string.adhkar_results_texts)) }
            items(texts, key = { "t${it.id}" }) { text ->
                val chapter = chapterOf[text.chapter] ?: return@items
                Surface(
                    onClick = { onOpen(chapter, text.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = scheme.surfaceContainerLowest,
                    border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(chapter.name, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text.content,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp).semantics { heading() },
    )
}

/** The step id a text reads as. */
/**
 * A text of Hisn al-Muslim as the library entry it becomes in a program: titled by its occasion
 * ([chapter]) — numbered, the [index]th of the occasion's [size] texts, when it has more than one.
 */
internal fun hisnEntry(text: HisnText, chapter: String, index: Int, size: Int): LibraryEntry = LibraryEntry(
    id = HisnDatabase.entryId(text),
    type = text.type,
    title = if (size > 1) chapter + " (" + uiDigits(index + 1) + ")" else chapter,
    text = text.content,
    description = listOfNotNull(text.source, text.grade?.let { "($it)" }).joinToString(" "),
)

private fun stepId(text: HisnText) = "hisn:${text.id}"

/**
 * An occasion in the full-screen reader (read only), its texts one after the other: each with how
 * many times it is said, its virtue, source and grading. On the top bar: keep the text shown as a
 * favourite, or add it to a section of the program.
 */
@Composable
private fun ChapterReader(chapter: HisnChapter, startText: Int?, state: UiState, actions: HomeActions, onClose: () -> Unit) {
    val context = LocalContext.current
    val texts by produceState<List<HisnText>?>(null, chapter.id) {
        value = withContext(Dispatchers.IO) { HisnDatabase.get(context).texts(chapter.id) }
    }
    val list = texts
    if (list == null) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0E2A1F)), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MustardLight) }
        return
    }
    if (list.isEmpty()) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onClose() }
        return
    }
    val res = context.resources
    val section = remember(chapter.id, list) {
        ProgramSection(
            id = "hisn-${chapter.id}",
            title = chapter.name,
            items = list.map { t ->
                ProgramItem(
                    id = stepId(t),
                    type = t.type,
                    title = chapter.name,
                    text = t.content,
                    source = listOfNotNull(t.source, t.grade?.let { "($it)" }).joinToString(" "),
                    note = listOfNotNull(
                        t.count.takeIf { it > 1 }?.let { res.getString(R.string.adhkar_said, res.getQuantityString(R.plurals.adhkar_times, it, uiDigits(it))) },
                        t.fadl,
                    ).joinToString("\n"),
                )
            },
        )
    }
    var current by remember { mutableStateOf(list.firstOrNull { it.id == startText } ?: list.first()) }
    var picking by remember { mutableStateOf(false) }
    val entryId = HisnDatabase.entryId(current)
    val ref = Favourites.entry(entryId)
    val favourite = ref in state.favourites

    /** The text as a library entry of the program (copied there once). */
    fun keep(text: HisnText): String {
        val id = HisnDatabase.entryId(text)
        if (state.library.entry(id) == null) {
            actions.onSaveEntry(hisnEntry(text, chapter.name, list.indexOf(text), list.size))
        }
        return id
    }

    StepReader(
        section = section,
        startId = stepId(current),
        state = state,
        actions = actions,
        onClose = { onClose() },
        readOnly = true,
        onStepShown = { id -> list.firstOrNull { stepId(it) == id }?.let { current = it } },
        readOnlyActions = {
            IconButton(onClick = {
                if (!favourite) keep(current)
                actions.onToggleFavourite(ref)
            }) {
                Icon(
                    if (favourite) FavouriteFilledIcon else FavouriteIcon,
                    stringResource(if (favourite) R.string.adhkar_favourite_remove else R.string.adhkar_favourite_add),
                    tint = if (favourite) MustardLight else Color.White.copy(alpha = 0.9f),
                )
            }
            IconButton(onClick = { picking = true }) {
                Icon(Icons.Filled.Add, stringResource(R.string.adhkar_add_to_program), tint = Color.White.copy(alpha = 0.9f))
            }
        },
    )
    if (picking) {
        SectionPicker(
            sections = state.program.sections,
            onPick = { section ->
                val id = keep(current)
                val text = current
                actions.onEditProgram { program ->
                    program.upsertItem(section.id, ProgramItem(type = text.type, entryId = id, count = text.count))
                }
                picking = false
                Toast.makeText(context, res.getString(R.string.adhkar_added, section.title), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { picking = false },
        )
    }
}

/** The program's sections to add a text to. */
@Composable
private fun SectionPicker(sections: List<ProgramSection>, onPick: (ProgramSection) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalDhikraPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.adhkar_pick_section)) },
        text = {
            LazyColumn {
                items(sections, key = { it.id }) { section ->
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onPick(section) }.padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(palette.done))
                        Spacer(Modifier.width(12.dp))
                        Text(section.title, style = MaterialTheme.typography.bodyLarge)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
