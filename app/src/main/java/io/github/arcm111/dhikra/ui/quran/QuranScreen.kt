package io.github.arcm111.dhikra.ui.quran

import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.togetherWith
import androidx.compose.ui.layout.layout
import io.github.arcm111.dhikra.ui.home.ReaderFollow
import io.github.arcm111.dhikra.recitation.RecitationStatus
import io.github.arcm111.dhikra.recitation.RecitationState
import io.github.arcm111.dhikra.recitation.Recitation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.derivedStateOf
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
import io.github.arcm111.dhikra.data.QuranWird
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.BookmarkFilledIcon
import io.github.arcm111.dhikra.ui.components.BookmarkIcon
import io.github.arcm111.dhikra.ui.components.BookmarksIcon
import io.github.arcm111.dhikra.ui.components.PageHeader
import io.github.arcm111.dhikra.ui.components.QuranIcon
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * «القرآن الكريم»: the surahs listed by their letter (without «ال»), each read whole in the full
 * screen reader — as a Quran step, without its buttons, its name in the reader's top bar. It opens
 * on the surahs (where reading stopped offered first), and any page can be bookmarked, the
 * bookmarks listed (from the surahs' header) to go back to.
 */
@Composable
fun QuranScreen(
    state: UiState,
    actions: HomeActions,
    onBack: () -> Unit,
    openAt: QuranPlace? = null,
    /** In the main view's tab: its header (given the screen's own buttons, and what goes under them), in place of the page's own. */
    header: (@Composable (actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit, below: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) -> Unit)? = null,
    /** In the main view's tab: a surah opened full screen by it, rather than here. */
    onOpenSurah: ((QuranPlace) -> Unit)? = null,
) {
    val context = LocalContext.current
    val database = remember { QuranDatabase.get(context) }
    val surahs by produceState(emptyList<Surah>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { database.lookup.surahs() } }
    var bookmarks by remember { mutableStateOf(QuranReading.bookmarks(context)) }
    // The surah open; null: the surahs' list (where it always opens).
    var reading by remember { mutableStateOf(openAt) }
    var bookmarksOpen by remember { mutableStateOf(false) }

    fun open(place: QuranPlace) {
        Recitation.opened(null)
        // Chosen while a recitation is followed: away from it, until asked back to it.
        if (Recitation.state.value.status == RecitationStatus.FOLLOWING) Recitation.attach(false)
        QuranReading.setLast(context, place)
        bookmarksOpen = false
        if (onOpenSurah != null) onOpenSurah(place) else reading = place
    }

    fun toggle(place: QuranPlace) {
        bookmarks = QuranReading.toggled(bookmarks, place, System.currentTimeMillis())
        QuranReading.saveBookmarks(context, bookmarks)
    }

    // The recitation heard from another app, if any: its surah is opened here, and followed. It is
    // not reading: the place reading stopped at stays as it was.
    val recitation by Recitation.state.collectAsStateWithLifecycle()
    val following = recitation.on && recitation.attached
    val recited = recitation.place?.sura.takeIf { following && recitation.status == RecitationStatus.FOLLOWING }
    LaunchedEffect(recited) {
        if (recited == null || recited == reading?.sura) return@LaunchedEffect
        bookmarksOpen = false
        val start = QuranPlace(recited, 0)
        Recitation.opened(recited)
        if (onOpenSurah != null) onOpenSurah(start) else reading = start
    }
    if (following) KeepScreenOn()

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
                val led = recitation.on && (recitation.attached || recitation.opened == surah.number)
                if (!led) QuranReading.setLast(context, QuranPlace(surah.number, page))
            },
            onClose = {
                Recitation.attach(false)
                // Opened full screen from the tab (or another page): back there, to its green header,
                // rather than to this page's own list of the surahs.
                if (openAt != null) onBack() else reading = null
            },
            recitation = { recitation },
            surahOf = surahOf,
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
            header = header,
            recitation = recitation,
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
 * swiped sideways. On the top bar: its name, bookmarking this page, and back to the surahs.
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
    onClose: () -> Unit,
    recitation: () -> RecitationState,
    surahOf: (Int) -> Surah?,
) {
    val context = LocalContext.current
    val passage by produceState<QuranPassage?>(null, surah.number) {
        // (Off the main thread: a long surah read at once froze the screen opening it.)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            QuranDatabase.get(context).lookup.passage(QuranRef(surah.number, 1, surah.ayahCount))
        }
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
    val latestRecitation by rememberUpdatedState(recitation)
    val word = Recitation.atWord.collectAsStateWithLifecycle()
    val follow = remember(surah.number) {
        ReaderFollow(
            place = {
                val now = latestRecitation()
                (word.value ?: now.place)?.takeIf { it.sura == surah.number && now.status == RecitationStatus.FOLLOWING }
                    ?.let { ReaderFollow.Place(it.ayah, it.word, turning = now.attached) }
            },
            onLeft = { Recitation.attach(false) },
        )
    }
    val now = recitation()
    val scope = rememberCoroutineScope()
    // The ayah lit, told under the page (not each of its words: the screen is not drawn anew for them).
    val litAyah by remember { derivedStateOf { word.value?.copy(word = 1) } }
    key(surah.number) { StepReader(
        section = section,
        startId = id,
        state = state,
        actions = actions,
        onClose = { onClose() },
        readOnly = true,
        titleInTopBar = true,
        startPage = startPage,
        onPageShown = { shown, _ ->
            page = shown
            onPage(shown)
        },
        follow = follow.takeIf { now.on },
        // Counted in the day's reading; led by the recitation, what is recited is (see [RecitedAyat]).
        onAyatRead = if (now.on && now.attached) null else ({ read -> scope.launch(kotlinx.coroutines.Dispatchers.IO) { QuranWird.read(context, surah.number, read) } }),
        readOnlyFooter = {
            RecitationStrip(
                recitation = if (now.place == null) now else now.copy(place = litAyah ?: now.place),
                surahOf = surahOf,
                away = !now.attached,
                onReturn = { Recitation.attach(true) },
                container = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.padding(top = 6.dp),
            )
        },
        readOnlyActions = {
            ListenButton(on = now.on, tint = Color.White.copy(alpha = 0.9f))
            val marked = isBookmarked(page)
            IconButton(onClick = { onToggleBookmark(page) }) {
                Icon(
                    if (marked) BookmarkFilledIcon else BookmarkIcon,
                    stringResource(if (marked) R.string.quran_bookmark_remove else R.string.quran_bookmark_add),
                    tint = if (marked) MustardLight else Color.White.copy(alpha = 0.9f),
                )
            }
        },
    ) }
}

/** The screen stays on while a recitation is followed: its reader does not touch it, and once locked no app can be heard. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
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
    header: (@Composable (actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit, below: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) -> Unit)? = null,
    recitation: RecitationState = RecitationState(),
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
    // Where reading stopped: in the tab's green header (always there), or atop the list (while not searching).
    val inHeader = header != null
    val continueSurah = last?.let { surahOf(it.sura) }?.takeIf { inHeader || query.isBlank() }
    val continueInList = continueSurah != null && !inHeader
    val offset = if (continueInList) 1 else 0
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
            val searchField: @Composable () -> Unit = {
                io.github.arcm111.dhikra.ui.components.SearchBox(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.quran_search),
                )
            }
            // The order (by letter or by number): an icon beside the search, its two choices in a menu.
            val sortButton: @Composable (onHeader: Boolean) -> Unit = { onHeader ->
                var open by remember { mutableStateOf(false) }
                Box {
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = { open = true },
                        shape = io.github.arcm111.dhikra.ui.components.SearchBoxShape,
                        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (onHeader) Color.White.copy(alpha = 0.12f) else scheme.primary.copy(alpha = 0.08f),
                            contentColor = if (onHeader) Color.White else scheme.primary,
                        ),
                        modifier = Modifier.size(io.github.arcm111.dhikra.ui.components.SearchBoxHeight),
                    ) { Icon(io.github.arcm111.dhikra.ui.components.SortIcon, stringResource(R.string.quran_sort)) }
                    androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        listOf(false to R.string.quran_sort_letter, true to R.string.quran_sort_number).forEach { (value, label) ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(label), fontWeight = if (value == byNumber) FontWeight.SemiBold else null) },
                                trailingIcon = if (value == byNumber) ({ Icon(Icons.Filled.Check, null, tint = scheme.primary) }) else null,
                                onClick = {
                                    open = false
                                    if (value != byNumber) {
                                        byNumber = value
                                        QuranReading.setByNumber(context, value)
                                        scope.launch { grid.scrollToItem(0) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
            val belowContent: @Composable () -> Unit = {
                Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { searchField() }
                    sortButton(false)
                }
            }
            if (header != null) {
                Column(Modifier.fillMaxWidth().background(scheme.background)) {
                    header(
                        {
                            ListenButton(on = recitation.on, tint = Color.White.copy(alpha = 0.9f))
                            IconButton(onClick = onBookmarks, enabled = bookmarkCount > 0) {
                                Icon(BookmarksIcon, stringResource(R.string.quran_bookmarks), tint = Color.White.copy(alpha = if (bookmarkCount > 0) 0.9f else 0.4f))
                            }
                        },
                        {
                            // On the green: where reading stopped, then the search.
                            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (continueSurah != null && last != null) HeaderContinueCard(continueSurah, last.page) { onContinue(last) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    io.github.arcm111.dhikra.ui.components.HeaderSearchField(query, stringResource(R.string.quran_search), { query = it }, Modifier.weight(1f))
                                    sortButton(true)
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                }
            } else PageHeader(
                title = stringResource(R.string.quran_title),
                onBack = onBack,
                actions = {
                    ListenButton(on = recitation.on, tint = scheme.primary)
                    IconButton(onClick = onBookmarks, enabled = bookmarkCount > 0) {
                        Icon(BookmarksIcon, stringResource(R.string.quran_bookmarks), tint = if (bookmarkCount > 0) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                },
                below = belowContent,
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
                if (continueInList && continueSurah != null && last != null) {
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
            val moving = grid.isScrollInProgress || railHeld
            val railShown = !byNumber && query.isBlank() && letters.size > 1
            if (railShown) {
                // The letter the list is at: the last heading at or above its top row.
                val current by remember(letters) {
                    androidx.compose.runtime.derivedStateOf { letters.indexOfLast { it.second <= grid.firstVisibleItemIndex }.coerceAtLeast(0) }
                }
                LetterRail(
                    letters = letters.map { it.first },
                    current = current,
                    moving = moving,
                    onLetter = { i -> scope.launch { grid.scrollToItem(letters[i].second) } },
                    onHeld = { railHeld = it },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                )
            }
            // Where the list is, large, while it moves (by number; by letter, the side bar shows it).
            val mark = markAt(grid.firstVisibleItemIndex)
            androidx.compose.animation.AnimatedVisibility(
                visible = moving && mark != null && rows.isNotEmpty() && !railShown,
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
            RecitationStrip(
                recitation = recitation,
                surahOf = surahOf,
                away = true,
                onReturn = { Recitation.attach(true) },
                container = scheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp)
                    .padding(bottom = padding.calculateBottomPadding() + 10.dp),
            )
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

/** Where reading stopped, on the tab's green header: a lighter band, the gold Quran mark and a chevron to go on. */
@Composable
private fun HeaderContinueCard(surah: Surah, page: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = Color.White.copy(alpha = 0.12f),
        contentColor = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, MustardLight.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(QuranIcon, null, tint = MustardLight, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quran_continue), style = MaterialTheme.typography.labelMedium, color = MustardLight)
                Text(
                    surahTitle(surah) + "  ·  " + pageLabel(page),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.8f))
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
private fun LetterRail(
    letters: List<Char>,
    /** The letter the list is at: lit on the bar. */
    current: Int,
    /** While the list moves: that letter, large, beside the bar. */
    moving: Boolean,
    onLetter: (Int) -> Unit,
    onHeld: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    var height by remember { mutableIntStateOf(1) }
    Box(modifier) {
    LetterRailBar(letters, current, onLetter, onHeld, onHeight = { height = it })
    // The bubble beside the bar, at the letter's height, towards the list; no room taken.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pad = with(density) { RailPadding.toPx() }
    val letterY = pad + (height - 2 * pad) * (current + 0.5f) / letters.size
    androidx.compose.animation.AnimatedVisibility(
        visible = moving,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.6f),
        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(600)),
        modifier = Modifier.align(Alignment.TopCenter).layout { measurable, _ ->
            val bubble = measurable.measure(androidx.compose.ui.unit.Constraints())
            val gap = 10.dp.roundToPx()
            val rail = 16.dp.roundToPx()
            layout(0, 0) {
                // The bar is at the screen's end: the bubble goes the other way, into the list.
                val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) rail + gap else -(rail + gap + bubble.width)
                bubble.place(x, (letterY - bubble.height / 2f).toInt())
            }
        },
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(scheme.primary), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedContent(
                targetState = letters.getOrNull(current),
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
                },
                label = "railLetter",
            ) { letter ->
                Text(letter?.toString().orEmpty(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MustardLight)
            }
        }
    }
    }
}

/** The bar of letters itself: [current] lit; touched or dragged along, it jumps to a letter. */
@Composable
private fun LetterRailBar(letters: List<Char>, current: Int, onLetter: (Int) -> Unit, onHeld: (Boolean) -> Unit, onHeight: (Int) -> Unit) {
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
    // Each letter in a cell of its own, tall enough for the letters' tops and tails (smaller only
    // where the screen is too short for all of them).
    androidx.compose.foundation.layout.BoxWithConstraints {
    val cell = ((maxHeight - RailPadding * 2 - 16.dp) / letters.size.coerceAtLeast(1)).coerceIn(14.dp, 20.dp)
    Column(
        Modifier
            .width(32.dp)
            .clip(CircleShape)
            .background(scheme.primary.copy(alpha = 0.06f))
            .onSizeChanged { height = it.height.coerceAtLeast(1); onHeight(height) }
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
            .padding(vertical = RailPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEachIndexed { i, letter ->
            val on = i == current
            val back by androidx.compose.animation.animateColorAsState(if (on) scheme.primary else Color.Transparent, label = "railBack")
            val ink by androidx.compose.animation.animateColorAsState(if (on) MustardLight else scheme.primary, label = "railInk")
            Box(Modifier.size(width = 24.dp, height = cell).background(back, CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    letter.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 11.sp),
                    fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                    color = ink,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                )
            }
        }
    }
    }
}

/** The room above the side bar's first letter and below its last. */
private val RailPadding = 8.dp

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
