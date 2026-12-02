package io.github.arcm111.dhikra.ui.quran

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.Quran
import io.github.arcm111.dhikra.data.QuranBookmark
import io.github.arcm111.dhikra.data.QuranDatabase
import io.github.arcm111.dhikra.data.QuranPassage
import io.github.arcm111.dhikra.data.QuranPlace
import io.github.arcm111.dhikra.data.QuranReading
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.BookmarkFilledIcon
import io.github.arcm111.dhikra.ui.components.BookmarkIcon
import io.github.arcm111.dhikra.ui.components.BookmarksIcon
import io.github.arcm111.dhikra.ui.components.IndexIcon
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.QuranIcon
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * «القرآن الكريم»: the surahs listed by their letter (without «ال»), each read whole in the full
 * screen reader — as a Quran step, without its buttons. It opens where reading stopped (until
 * another surah is chosen), and any page can be bookmarked, the bookmarks listed to go back to.
 */
@Composable
fun QuranScreen(state: UiState, actions: HomeActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { QuranDatabase.get(context) }
    val surahs by produceState(emptyList<Surah>()) { value = database.lookup.surahs() }
    var bookmarks by remember { mutableStateOf(QuranReading.bookmarks(context)) }
    // Open where reading stopped; null: the surahs' list.
    var reading by remember { mutableStateOf(QuranReading.last(context)) }
    var bookmarksOpen by remember { mutableStateOf(false) }

    fun open(place: QuranPlace) {
        QuranReading.setLast(context, place)
        reading = place
        bookmarksOpen = false
    }

    fun toggle(place: QuranPlace) {
        bookmarks = QuranReading.toggled(bookmarks, place, System.currentTimeMillis())
        QuranReading.saveBookmarks(context, bookmarks)
    }

    val surahOf = { n: Int -> surahs.firstOrNull { it.number == n } }
    val place = reading
    val surah = place?.let { surahOf(it.sura) }
    if (place != null && surah != null) {
        SurahReader(
            surah = surah,
            startPage = place.page,
            state = state,
            actions = actions,
            isBookmarked = { page -> bookmarks.any { it.place == QuranPlace(surah.number, page) } },
            onToggleBookmark = { page -> toggle(QuranPlace(surah.number, page)) },
            onPage = { page ->
                // Kept as reading goes on: opened here again next time.
                val now = QuranPlace(surah.number, page)
                QuranReading.setLast(context, now)
            },
            onBookmarks = { bookmarksOpen = true },
            onClose = { reading = null },
        )
    } else if (place != null && surahs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        SurahIndex(
            surahs = surahs,
            last = QuranReading.last(context),
            surahOf = surahOf,
            bookmarkCount = bookmarks.size,
            onOpen = { n -> open(QuranPlace(n, 0)) },
            onContinue = { open(it) },
            onBookmarks = { bookmarksOpen = true },
            onBack = onBack,
        )
    }
    if (bookmarksOpen) {
        BookmarksDialog(
            bookmarks = bookmarks,
            surahOf = surahOf,
            onOpen = { open(it) },
            onDelete = { b -> bookmarks = bookmarks - b; QuranReading.saveBookmarks(context, bookmarks) },
            onDismiss = { bookmarksOpen = false },
        )
    }
}

/** «سورة البقرة». */
@Composable
private fun surahTitle(surah: Surah) = stringResource(R.string.quran_reader_surah, surah.name)

/** «الصفحة ١٢». */
@Composable
private fun pageLabel(page: Int) = stringResource(R.string.quran_page, uiDigits(page + 1))

/**
 * A surah read whole, on the reader's night: its opening (the basmala, but for al-Fatiha, where it
 * is the first ayah, and at-Tawbah, which has none), its ayat with their markers, cut into pages
 * swiped sideways. On the top bar: bookmark this page, the bookmarks, and back to the surahs.
 */
@Composable
private fun SurahReader(
    surah: Surah,
    startPage: Int,
    state: UiState,
    actions: HomeActions,
    isBookmarked: (Int) -> Boolean,
    onToggleBookmark: (Int) -> Unit,
    onPage: (Int) -> Unit,
    onBookmarks: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val passage by produceState<QuranPassage?>(null, surah.number) {
        value = QuranDatabase.get(context).lookup.passage(QuranRef(surah.number, 1, surah.ayahCount))
    }
    val title = surahTitle(surah)
    val ayat = stringResource(R.string.quran_reader_ayat, uiDigits(surah.ayahCount))
    val text = passage?.text
    if (text == null) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0E2A1F)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MustardLight)
        }
        return
    }
    val id = "quran-${surah.number}"
    val section = remember(surah.number, text) {
        ProgramSection(
            id = id,
            title = title,
            items = listOf(
                ProgramItem(
                    id = id,
                    type = ItemType.QURAN,
                    title = title,
                    text = text,
                    opening = if (surah.number != 1 && surah.number != 9) Quran.BASMALA else "",
                    source = ayat,
                ),
            ),
        )
    }
    var page by remember(surah.number) { mutableStateOf(startPage) }
    StepReader(
        section = section,
        startId = id,
        state = state,
        actions = actions,
        onClose = { onClose() },
        readOnly = true,
        startPage = startPage,
        onPageShown = { shown, _ ->
            page = shown
            onPage(shown)
        },
        readOnlyActions = {
            val marked = isBookmarked(page)
            IconButton(onClick = { onToggleBookmark(page) }) {
                Icon(
                    if (marked) BookmarkFilledIcon else BookmarkIcon,
                    stringResource(if (marked) R.string.quran_bookmark_remove else R.string.quran_bookmark_add),
                    tint = if (marked) MustardLight else Color.White.copy(alpha = 0.9f),
                )
            }
            IconButton(onClick = onBookmarks) {
                Icon(BookmarksIcon, stringResource(R.string.quran_bookmarks), tint = Color.White.copy(alpha = 0.9f))
            }
            IconButton(onClick = onClose) {
                Icon(IndexIcon, stringResource(R.string.quran_surahs), tint = Color.White.copy(alpha = 0.9f))
            }
        },
    )
}

/**
 * The surahs, two to a row: found by typing (a name or a number), in the letters' order (under
 * each letter, without «ال») or the Quran's. A rail of the letters at the side jumps to one, tapped
 * or slid along; while the list moves, a large mark beside it says where it is (the letter, or the
 * surah's number). Above them, where reading stopped, to go on; the bookmarks from the header.
 */
@Composable
private fun SurahIndex(
    surahs: List<Surah>,
    last: QuranPlace?,
    surahOf: (Int) -> Surah?,
    bookmarkCount: Int,
    onOpen: (Int) -> Unit,
    onContinue: (QuranPlace) -> Unit,
    onBookmarks: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var byNumber by remember { mutableStateOf(QuranReading.byNumber(context)) }
    val found = remember(surahs, query) { surahs.filter { QuranReading.matches(it, query) } }
    // The rows: by letter (each under its heading), or by number; and each row's letter or number.
    val rows = remember(found, byNumber) {
        if (byNumber) found.sortedBy { it.number }.map { IndexRow.Item(it) }
        else QuranReading.byLetter(found).flatMap { (letter, list) -> listOf(IndexRow.Letter(letter)) + list.map { IndexRow.Item(it) } }
    }
    val continueSurah = last?.let { surahOf(it.sura) }?.takeIf { query.isBlank() }
    val offset = if (continueSurah != null) 1 else 0
    val grid = rememberLazyGridState()
    // Where the list is: the row at its top's letter (or number).
    val markAt: (Int) -> String? = { index ->
        val i = (index - offset).coerceAtLeast(0)
        when (val row = rows.getOrNull(i) ?: rows.lastOrNull()) {
            is IndexRow.Letter -> row.letter.toString()
            is IndexRow.Item -> if (byNumber) uiDigits(row.surah.number) else QuranReading.indexLetter(row.surah.name).toString()
            null -> null
        }
    }
    val letters = remember(rows) { rows.mapIndexedNotNull { i, r -> (r as? IndexRow.Letter)?.let { it.letter to i + offset } } }
    var railHeld by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PageHeader(
                title = stringResource(R.string.quran_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onBookmarks, enabled = bookmarkCount > 0) {
                        Icon(BookmarksIcon, stringResource(R.string.quran_bookmarks), tint = if (bookmarkCount > 0) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                },
                below = {
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.quran_search)) },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.cancel)) }
                            },
                            colors = io.github.arcm111.dhikra.ui.components.dhikraFieldColors(),
                            shape = io.github.arcm111.dhikra.ui.components.FieldShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // By letter or by number: two halves of one bar.
                        Row(Modifier.fillMaxWidth().clip(CircleShape).background(scheme.primary.copy(alpha = 0.07f)).padding(3.dp)) {
                            listOf(false to R.string.quran_sort_letter, true to R.string.quran_sort_number).forEach { (value, label) ->
                                val on = value == byNumber
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (on) scheme.primary else Color.Transparent)
                                        .clickable {
                                            byNumber = value
                                            QuranReading.setByNumber(context, value)
                                            scope.launch { grid.scrollToItem(0) }
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = if (on) scheme.onPrimary else scheme.primary)
                                }
                            }
                        }
                    }
                },
            )
        },
        containerColor = scheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = grid,
                contentPadding = PaddingValues(start = 12.dp, end = 40.dp, top = 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (continueSurah != null && last != null) {
                    item(key = "continue", span = { GridItemSpan(maxLineSpan) }) {
                        ContinueCard(continueSurah, last.page) { onContinue(last) }
                    }
                }
                if (rows.isEmpty()) {
                    item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.quran_not_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
                rows.forEach { row ->
                    when (row) {
                        is IndexRow.Letter -> item(key = "letter-${row.letter}", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                row.letter.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary,
                                modifier = Modifier.padding(start = 8.dp, top = 10.dp).semantics { heading() },
                            )
                        }
                        is IndexRow.Item -> item(key = "surah-${row.surah.number}") { SurahCell(row.surah) { onOpen(row.surah.number) } }
                    }
                }
            }
            // The side: the letters to jump to (by letter only, and while not searching).
            if (!byNumber && query.isBlank() && letters.size > 1) {
                LetterRail(
                    letters = letters.map { it.first },
                    onLetter = { i -> scope.launch { grid.scrollToItem(letters[i].second) } },
                    onHeld = { railHeld = it },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                )
            }
            // Where the list is, large, while it moves.
            val moving = grid.isScrollInProgress || railHeld
            val mark = markAt(grid.firstVisibleItemIndex)
            androidx.compose.animation.AnimatedVisibility(
                visible = moving && mark != null && rows.isNotEmpty(),
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(600)),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 48.dp),
            ) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(mark.orEmpty(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MustardLight)
                }
            }
        }
    }
}

/** A row of the index: a letter's heading, or a surah. */
private sealed interface IndexRow {
    data class Letter(val letter: Char) : IndexRow
    data class Item(val surah: Surah) : IndexRow
}

/** Where reading stopped, to go on: the surah and its page. */
@Composable
private fun ContinueCard(surah: Surah, page: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(QuranIcon, null, tint = MustardLight, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quran_continue), style = MaterialTheme.typography.labelLarge, color = MustardLight)
                Text(
                    surahTitle(surah) + "  ·  " + pageLabel(page),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** A surah in the index: its number in a circle, its name and ayat. */
@Composable
private fun SurahCell(surah: Surah, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(scheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(uiDigits(surah.number), style = MaterialTheme.typography.labelMedium, color = scheme.primary)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    surah.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.quran_reader_ayat, uiDigits(surah.ayahCount)),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The letters down the side, small: tapped, or slid along with a finger, the list jumps to that
 * letter ([onLetter] with its place among [letters]); [onHeld] while a finger is on it.
 */
@Composable
private fun LetterRail(letters: List<Char>, onLetter: (Int) -> Unit, onHeld: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    var height by remember { mutableIntStateOf(1) }
    var last by remember { mutableIntStateOf(-1) }
    fun pick(y: Float) {
        val i = (y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        if (i != last) {
            last = i
            onLetter(i)
        }
    }
    Column(
        modifier
            .width(28.dp)
            .clip(CircleShape)
            .background(scheme.primary.copy(alpha = 0.06f))
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    onHeld(true)
                    last = -1
                    pick(down.position.y)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            pick(change.position.y)
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                    onHeld(false)
                }
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            Text(
                letter.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary,
            )
        }
    }
}

/** The bookmarks, newest first: each to open, or take away. */
@Composable
private fun BookmarksDialog(
    bookmarks: List<QuranBookmark>,
    surahOf: (Int) -> Surah?,
    onOpen: (QuranPlace) -> Unit,
    onDelete: (QuranBookmark) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(BookmarksIcon, null) },
        title = { Text(stringResource(R.string.quran_bookmarks)) },
        text = {
            if (bookmarks.isEmpty()) {
                Text(stringResource(R.string.quran_no_bookmarks))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(bookmarks, key = { "${it.place.sura}-${it.place.page}" }) { b ->
                        val surah = surahOf(b.place.sura)
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onOpen(b.place) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(BookmarkFilledIcon, null, tint = MustardLight, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                (surah?.let { surahTitle(it) } ?: uiDigits(b.place.sura)) + "  ·  " + pageLabel(b.place.page),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDelete(b) }) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.quran_bookmark_remove), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
