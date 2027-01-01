package io.github.arcm111.dhikra.ui.home

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import io.github.arcm111.dhikra.ui.components.AyatLayout
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import io.github.arcm111.dhikra.ui.theme.EmphasizedDecelerate
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.materialPath
import androidx.compose.material.icons.materialIcon
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.CounterDial
import io.github.arcm111.dhikra.ui.components.GoldInk
import io.github.arcm111.dhikra.ui.components.LightNavigationBarIcons
import io.github.arcm111.dhikra.ui.components.NightButton
import io.github.arcm111.dhikra.ui.components.NightInk
import io.github.arcm111.dhikra.ui.editor.GroupIcon
import io.github.arcm111.dhikra.ui.components.NightTextColors
import io.github.arcm111.dhikra.ui.components.NoteIcon
import io.github.arcm111.dhikra.ui.components.ReaderText
import io.github.arcm111.dhikra.ui.components.UndoIcon
import io.github.arcm111.dhikra.ui.components.starLattice
import io.github.arcm111.dhikra.ui.components.verticalScrollbar
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign
import kotlin.math.roundToInt
import io.github.arcm111.dhikra.ui.uiDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import io.github.arcm111.dhikra.data.ProgramItem
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.compositeOver
import io.github.arcm111.dhikra.ui.components.CounterBar
import io.github.arcm111.dhikra.ui.components.PlayToggle
import io.github.arcm111.dhikra.ui.components.PlayButtonSize
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.ceil

/** Test tag of the full-screen reader. */
const val StepReaderTag = "reader"

/** Texts up to this long are centred, longer ones are justified like a book. */
private const val RESET_CONFIRM_MILLIS = 3_000L
/** How far (of a page) a swipe over the counter must go to turn to the next text. */
private const val SWIPE_TURN = 0.15f

/** Below this height (a phone held sideways) the counter goes beside the text, not below it. */
private val CompactHeight = 480.dp
private val ReaderMaxWidth = 560.dp
private val SideDialMax = 260.dp
private val SideGap = 16.dp
/** From this width, when the screen is wider than tall, the text and the counter go side by side. */
private val WideWidth = 600.dp
private val WideMaxWidth = 1200.dp
private val WideGap = 40.dp
private val WideDialMax = 340.dp
/** What the buttons under the counter need of a side pane's height; the dial no smaller than this. */
private val SidePaneFooterRoom = 140.dp
private val MinSideDial = 180.dp
private val TopBarHeight = 48.dp
private val ActionSize = 48.dp
private val FooterButtonHeight = 52.dp
/** The bead dial gives up room, down to this, for a counted text to fit on one page. */
private val MinDial = 180.dp
/** A task step's night: deep blue, the tasks' colour darkened. */
private val TaskNightTop = Color(0xFF17253D)
private val TaskNightBottom = Color(0xFF0A1220)
/** What a page after the first hides of the top of its first line (spare leading). */
private val PageTopTrim = 5.dp

/**
 * The full-screen reader of a section: one screen per step, under the section's steps as check
 * boxes and the step's title, on the night background of the counter. Swiping up
 * goes to the next step, down to the previous one, so the section can be read through without
 * going back to the list. A group step reads its texts on its one screen, swiped sideways, and a
 * long text is cut into pages, also swiped sideways. [startId] is the step (or text of a group)
 * tapped in the list; closing reports the step being read through [onClose], so the list can
 * scroll to it.
 */
@Composable
fun StepReader(
    section: ProgramSection,
    startId: String,
    state: UiState,
    actions: HomeActions,
    onClose: (lastStepId: String) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Only to read (a favourite): no check boxes, no counter, nothing to mark done, and nothing
     * held back until done.
     */
    readOnly: Boolean = false,
    /** The page of the opening text to start on (a long text cut into pages), e.g. where reading stopped. */
    startPage: Int = 0,
    /** Told the page shown of the text read, and how many it has (once its starting page is reached). */
    onPageShown: (page: Int, count: Int) -> Unit = { _, _ -> },
    /** Read only: buttons of its own on the top bar (e.g. the Quran reader's bookmarks). */
    readOnlyActions: (@Composable RowScope.() -> Unit)? = null,
    /** Read only: the step's title in the top bar, between the way out and its buttons (no title under it). */
    titleInTopBar: Boolean = false,
    /** Read only: the place to go along with in the text, as it moves (a recitation heard). */
    follow: ReaderFollow? = null,
    onAyatRead: ((IntRange) -> Unit)? = null,
    /** Read only: what stands under the pages. */
    readOnlyFooter: (@Composable () -> Unit)? = null,
    /** Read only: how many times the text shown is said («×٣»), under it, when more than once. */
    showCounts: Boolean = false,
    /** Told the step shown (its id), as the reader moves from step to step. */
    onStepShown: (String) -> Unit = {},
) {
    val pages = remember(section) { readerPages(section) }
    if (pages.isEmpty()) {
        LaunchedEffect(Unit) { onClose(startId) }
        return
    }
    val initialPage = remember { pages.pageToOpen(startId) }
    // Moving on needs the step shown done: the pager ends at the first step not done yet from the
    // one settled on (going back is always possible), and grows as soon as it is done.
    val latestState by rememberUpdatedState(state)
    var settled by remember { mutableIntStateOf(initialPage) }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { if (readOnly) pages.size else pages.reachableCount(settled, latestState::isComplete) },
    )
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled = it }
    }
    val scope = rememberCoroutineScope()

    // Reading along only lasts as long as its text is shown.
    var playingId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { playingId = null }
    }
    // The text each screen shows (a group's, as swiped to): reading along stops when it changes.
    val shownText = remember { mutableStateMapOf<String, Int>() }

    val shown = pagerState.currentPage.coerceIn(pages.indices)
    val latestStepShown by rememberUpdatedState(onStepShown)
    LaunchedEffect(shown) { latestStepShown(pages[shown].step.id) }
    val close = { onClose(pages[shown].step.id) }
    // The step being edited in place (its page id): swiping between steps waits until it is saved or cancelled.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(onBack = { if (editingId != null) editingId = null else close() })
    LightNavigationBarIcons()
    io.github.arcm111.dhikra.ui.components.LightStatusBarIcons()

    // Moving on before the step is done: what completes it (the Done button, or the dial) shakes
    // "no" and the phone buzzes.
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val shake = remember { Animatable(0f) }
    val blocked = remember(pagerState) {
        BlockedSwipe(
            threshold = with(density) { 56.dp.toPx() },
            isBlocked = { pagerState.currentPage == pagerState.pageCount - 1 && pagerState.pageCount < pages.size },
            onBlocked = {
                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                scope.launch {
                    shake.snapTo(0f)
                    for (dp in listOf(-14f, 12f, -9f, 6f, -3f, 0f)) {
                        shake.animateTo(with(density) { dp.dp.toPx() }, tween(55))
                    }
                }
            },
        )
    }

    val palette = LocalDhikraPalette.current
    // The counter's night, a little deeper.
    val nightTop = lerp(palette.nightStart, Color.Black, 0.2f)
    val nightBottom = lerp(palette.nightEnd, Color.Black, 0.2f)
    var headerHeight by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(StepReaderTag)
            .nestedScroll(blocked)
            .background(Brush.verticalGradient(listOf(nightTop, nightBottom)))
            .starLattice(Color.White.copy(alpha = 0.035f), spacing = 58.dp, starRadius = 15.dp),
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { pages[it].id },
            // A page turns once dragged a little way, whether the finger flicks or lets go slowly.
            flingBehavior = deliberateFling(pagerState),
            userScrollEnabled = editingId == null,
        ) { index ->
            val page = pages[index]
            // Into edit mode and back: the screen gives way to its editor with a fade and a slight zoom.
            AnimatedContent(
                targetState = editingId == page.id,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(tween(280, easing = EmphasizedDecelerate), initialScale = 0.96f)) togetherWith
                        fadeOut(tween(140))
                },
                label = "readerEdit",
            ) { editing ->
            if (editing) {
                ReaderEditScreen(
                    section = section,
                    step = page.step,
                    text = page.texts.getOrNull(shownText[page.id] ?: 0) ?: page.step,
                    state = state,
                    actions = actions,
                    topInset = with(density) { headerHeight.toDp() },
                    onClose = { editingId = null },
                )
            } else key(page.texts.size) {
                ReaderStepScreen(
                    page = page,
                    startText = remember { page.textToOpen(if (index == initialPage) startId else "", latestState::isComplete) },
                    openedOnText = index == initialPage && page.step.isGroup && page.texts.any { it.id == startId },
                    state = state,
                    actions = actions,
                    topInset = with(density) { headerHeight.toDp() },
                    isLast = index == pages.lastIndex,
                    sectionComplete = state.completedIn(section) >= section.trackableItems.size,
                    playingId = playingId,
                    onTogglePlay = { id -> playingId = if (playingId == id) null else id },
                    onTextShown = { text ->
                        if (shownText[page.id] != text) playingId = null
                        shownText[page.id] = text
                    },
                    onNext = {
                        if (index < pages.lastIndex) scope.launch { pagerState.animateScrollToPage(index + 1) }
                        else close()
                    },
                    nudge = { if (index == pagerState.currentPage) shake.value else 0f },
                    readOnly = readOnly,
                    startPage = if (index == initialPage) startPage else 0,
                    onPageShown = onPageShown,
                    follow = follow,
                    onAyatRead = onAyatRead,
                    readOnlyFooter = readOnlyFooter,
                    showCounts = showCounts,
                    modifier = Modifier.graphicsLayer {
                        // The screens leaving or entering dim and shrink a little, like cards of a stack.
                        // A page past the pager's end — kept composed a moment after the step shown is
                        // reset (the pager then ends at it) — is simply out of view: asking its distance
                        // would throw.
                        val distance = if (index < pagerState.pageCount) {
                            pagerState.getOffsetDistanceInPages(index).absoluteValue.coerceIn(0f, 1f)
                        } else 1f
                        alpha = 1f - 0.5f * distance
                        scaleX = 1f - 0.06f * distance
                        scaleY = scaleX
                    },
                )
            }
            }
        }

        // Fixed above the screens: the section's steps, and the step's title.
        val page = pages[shown]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeight = it.height }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ReaderMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ReaderTopBar(
                    position = pagePosition(section, page),
                    marks = section.trackableItems.map { step ->
                        val current = step.id == page.step.id
                        StepMark(
                            done = state.isComplete(step),
                            current = current,
                            groupShare = if (current && step.isGroup && step.target > 0) {
                                state.doneCount(step).toFloat() / step.target
                            } else null,
                        )
                    },
                    groupComplete = page.step.isGroup && state.isComplete(page.step),
                    onSetGroupComplete = { actions.onSetComplete(page.step, it) },
                    onClose = { if (editingId != null) editingId = null else close() },
                    editing = editingId == page.id,
                    readOnly = readOnly,
                    readOnlyActions = readOnlyActions,
                    title = page.step.title.takeIf { titleInTopBar && readOnly },
                    menu = {
                        val text = page.texts.getOrNull(shownText[page.id] ?: 0) ?: page.step
                        // Something of its own to edit: a library text, or a task's words.
                        val editable = state.library.entry(text.entryId) != null || page.step.type == ItemType.TASK
                        ReaderStepActions(
                            section, page.step, text, state, actions,
                            onEditInPlace = if (editable) ({ editingId = page.id }) else null,
                        )
                    },
                )
                // The step's title; a group's with its mark and the text shown among its texts («٣/٥»).
                if (!(titleInTopBar && readOnly)) StepTitle(
                    step = page.step,
                    textPosition = page.step.takeIf { it.isGroup && page.texts.size > 1 }
                        ?.let { groupPosition((shownText[page.id] ?: 0) + 1, page.texts.size) },
                )
            }
        }
    }
}

/**
 * Where the reader is among the section's steps, as count/total: «٥/٩», read right to left in
 * Arabic (the count on the right). Two numbers about a slash are otherwise taken as one number and
 * laid out left to right: a right-to-left mark on each side of the slash keeps them apart.
 */
private fun pagePosition(section: ProgramSection, page: ReaderPage): String {
    val steps = section.trackableItems
    val slash = if (io.github.arcm111.dhikra.ui.AppLanguage.current.isRtl) "\u200F/\u200F" else "/"
    return uiDigits("${steps.indexOfFirst { it.id == page.step.id } + 1}") + slash + uiDigits("${steps.size}")
}


/**
 * What the footer offers for the text shown: counting it; turning to its next page (every page is
 * read before it can be done); marking it done — which finishes the step, every text of a group
 * included — or, in a group with texts still to read, marking it done and going on to the next
 * text; going on once it is done; and once the step is done, the next step.
 */
private enum class FooterMode { Choosing, Counting, NextPage, MarkDone, MarkAndNext, NextText, Finished }

/** How long a text of a choice group stays shown once done, before the options come back (ms). */
private const val CHOICE_RETURN_MILLIS = 700L

/**
 * One screen of the reader: a step, its texts side by side (one for a single step), each cut into
 * pages, with the dots of the group's texts under them. A counted text shows the bead dial and
 * counts a repetition on every tap anywhere on the screen; any other text is marked done with its
 * button, once all its pages are read.
 */
@Composable
private fun ReaderStepScreen(
    page: ReaderPage,
    startText: Int,
    /** Whether a text of the group was tapped (it opens on it, not on a choice group's options). */
    openedOnText: Boolean,
    state: UiState,
    actions: HomeActions,
    topInset: Dp,
    isLast: Boolean,
    sectionComplete: Boolean,
    playingId: String?,
    onTogglePlay: (String) -> Unit,
    onTextShown: (Int) -> Unit,
    onNext: () -> Unit,
    /** The sideways shake of what completes the step, when moving on is tried too early (px). */
    nudge: () -> Float,
    modifier: Modifier = Modifier,
    /** Only to read: no counter and no buttons to mark it done (see [StepReader]). */
    readOnly: Boolean = false,
    /** The page of the text opened on to start at (see [StepReader]). */
    startPage: Int = 0,
    onPageShown: (page: Int, count: Int) -> Unit = { _, _ -> },
    follow: ReaderFollow? = null,
    onAyatRead: ((IntRange) -> Unit)? = null,
    readOnlyFooter: (@Composable () -> Unit)? = null,
    showCounts: Boolean = false,
) {
    val step = page.step
    val texts = page.texts
    val group = step.isGroup
    // A group of which only some texts are needed (e.g. any 2 of 5): its texts as options to pick
    // from, each read on its own, then back to the options.
    val choice = step.isChoice
    var choosing by remember { mutableStateOf(choice && !openedOnText) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val textPager = rememberPagerState(initialPage = startText.coerceIn(texts.indices)) { texts.size }
    // Each text's pages: how many (once laid out), and the furthest one read.
    val pageCounts = remember { mutableStateListOf<Int>().apply { repeat(texts.size) { add(1) } } }
    val readTo = remember { mutableStateListOf<Int>().apply { repeat(texts.size) { add(-1) } } }
    val pageStates = texts.indices.map { i -> rememberPagerState { pageCounts.getOrElse(i) { 1 } } }
    LaunchedEffect(textPager) {
        snapshotFlow { textPager.settledPage.let { it to pageStates[it].settledPage } }
            .collect { (text, pageRead) -> if (pageRead > readTo[text]) readTo[text] = pageRead }
    }

    // The starting page, once the text opened on is cut into pages (or as near as it now has);
    // until then, no page is reported (it would be the first, not where reading stopped).
    val openedOn = startText.coerceIn(texts.indices)
    var startReached by remember { mutableStateOf(startPage <= 0) }
    LaunchedEffect(Unit) {
        if (startReached) return@LaunchedEffect
        // Its pages counted (or, not that many now — a larger text size — as near as there are).
        kotlinx.coroutines.withTimeoutOrNull(1_500) { snapshotFlow { pageCounts[openedOn] }.first { it > startPage } }
        pageStates[openedOn].scrollToPage(startPage.coerceAtMost(pageCounts[openedOn] - 1).coerceAtLeast(0))
        startReached = true
    }
    val latestPageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(textPager, startReached) {
        if (!startReached) return@LaunchedEffect
        snapshotFlow { textPager.currentPage.coerceIn(texts.indices).let { pageStates[it].settledPage to pageCounts[it] } }
            .collect { (shownPage, count) -> latestPageShown(shownPage, count) }
    }

    val current = textPager.currentPage.coerceIn(texts.indices)
    LaunchedEffect(current) { onTextShown(current) }
    val text = texts[current]
    val pages = pageStates[current]
    val pageCount = pageCounts[current]
    val counted = !readOnly && text.isRepeatable
    val target = text.target
    val done = state.doneCount(text)
    val textDone = state.isComplete(text)
    val stepDone = state.isComplete(step)
    val morePages = pages.currentPage < pageCount - 1

    // A text is read once done, or (a text not counted) once its last page has been shown.
    val isRead = { i: Int ->
        state.isComplete(texts[i]) || (!texts[i].isRepeatable && readTo[i] >= pageCounts[i] - 1)
    }
    val next = nextText(current, texts.size) { state.isComplete(texts[it]) }
    // «Done» on this text finishes the step: a single step; the last text a choice group needs; in a
    // group, the last text to read — every text of the group is then marked done.
    val finishes = when {
        !group -> true
        step.isChoice -> state.doneCount(step) + 1 >= step.target
        else -> (1 until texts.size).all { isRead((current + it) % texts.size) }
    }
    val mode = when {
        choosing -> FooterMode.Choosing
        counted && !textDone -> FooterMode.Counting
        // An option of a choice group not read yet can still be read and marked, the group done or not.
        stepDone && (!choice || textDone) -> FooterMode.Finished
        textDone -> FooterMode.NextText
        morePages -> FooterMode.NextPage
        finishes || choice -> FooterMode.MarkDone
        else -> FooterMode.MarkAndNext
    }
    // A text of a choice group just done (with its button or its count): back to the options.
    var wasDone by remember(text.id) { mutableStateOf(textDone) }
    LaunchedEffect(text.id, textDone) {
        if (choice && textDone && !wasDone && !choosing) {
            delay(CHOICE_RETURN_MILLIS)
            choosing = true
        }
        wasDone = textDone
    }

    var cycle by remember(text.id) { mutableIntStateOf(0) }
    var cycleStart by remember(text.id) { mutableLongStateOf(0L) }
    var awaitingTap by remember(text.id) { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var confirmReset by remember(text.id) { mutableStateOf(false) }
    // Reading along follows one page: a text of several pages is read without it.
    val playable = counted && pageCount == 1
    val playing = playable && playingId == text.id

    LaunchedEffect(textDone, playing) {
        if (textDone && playing) onTogglePlay(text.id)
    }
    LaunchedEffect(confirmReset) {
        if (confirmReset) {
            delay(RESET_CONFIRM_MILLIS)
            confirmReset = false
        }
    }

    // The dial's size for each counted text: smaller when the text would not fit on one page.
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val fullDial = minOf(330.dp, windowHeight * 0.44f)
    val dialSizes = remember { mutableStateMapOf<String, Dp>() }
    val dialSize = dialSizes[text.id] ?: fullDial
    val fit: (ProgramItem, Int, Int) -> Unit = { fitted, room, needed ->
        if (fitted.isRepeatable && needed > room) {
            val size = dialSizes[fitted.id] ?: fullDial
            dialSizes[fitted.id] = (size - with(density) { (needed - room).toDp() }).coerceAtLeast(MinDial)
        }
    }

    val goToText: (Int) -> Unit = { scope.launch { textPager.animateScrollToPage(it) } }
    val turnPage: () -> Unit = { scope.launch { pages.animateScrollToPage(pages.currentPage + 1) } }
    val count: () -> Unit = {
        if (!textDone) {
            haptic.performHapticFeedback(
                if (done + 1 >= target) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick
            )
            if (playing) {
                actions.onRepetitionRead(text, SystemClock.uptimeMillis() - cycleStart)
                cycle++
            } else {
                actions.onIncrement(text)
            }
            // A text of several pages starts over on its first page for the next repetition.
            if (pageCount > 1 && done + 1 < target) scope.launch { pages.animateScrollToPage(0) }
        }
    }
    // A tap on the screen reads a long counted text through its pages before counting it.
    val tap: () -> Unit = { if (morePages && !textDone) turnPage() else count() }
    val latestTap by rememberUpdatedState(tap)
    val undo: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        actions.onDecrement(text)
    }
    val reset: () -> Unit = {
        if (confirmReset) {
            confirmReset = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            actions.onResetItem(text)
        } else {
            confirmReset = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // A task — something to do rather than to read — on a night of the tasks' blue.
            .then(
                if (step.type == ItemType.TASK) {
                    Modifier
                        .background(Brush.verticalGradient(listOf(TaskNightTop, TaskNightBottom)))
                        .starLattice(Color.White.copy(alpha = 0.03f), spacing = 58.dp, starRadius = 15.dp)
                } else Modifier
            )
            .then(
                if (texts.size > 1 && !choice && !choosing) {
                    // A group's texts swipe from anywhere, the counter too, not only over the text: the
                    // drag moves the same pager (the text area's own pager takes its drags first), and
                    // a drag cancels the counter's tap, so a swipe never counts.
                    Modifier.pointerInput(texts.size) {
                        var from = 0
                        val settle: () -> Unit = {
                            val moved = textPager.currentPage + textPager.currentPageOffsetFraction - from
                            val to = when {
                                moved > SWIPE_TURN -> from + 1
                                moved < -SWIPE_TURN -> from - 1
                                else -> from
                            }.coerceIn(texts.indices)
                            scope.launch { textPager.animateScrollToPage(to) }
                        }
                        detectHorizontalDragGestures(
                            onDragStart = { from = textPager.currentPage },
                            onDragEnd = settle,
                            onDragCancel = settle,
                        ) { change, dx ->
                            change.consume()
                            // Forward is to the left in a left-to-right layout, to the right in Arabic.
                            textPager.dispatchRawDelta(if (rtl) dx else -dx)
                        }
                    }
                } else Modifier
            )
            .then(
                if (counted && !choosing) {
                    // Child buttons consume their own touches; a drag taken by a pager cancels the tap.
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressed = true
                                tryAwaitRelease()
                                pressed = false
                            },
                            onTap = { latestTap() },
                        )
                    }
                } else Modifier
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(top = topInset)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Wide (a phone held sideways, a tablet, an unfolded phone): two panes side by side — the
        // text, and beside it the counter with the buttons; otherwise one column.
        val compact = maxHeight < CompactHeight
        val wide = !compact && maxWidth >= WideWidth && maxWidth > maxHeight * 0.9f
        val showDial = counted && !choosing
        val paneHeight = maxHeight
        val textPane: @Composable (Modifier) -> Unit = { paneModifier ->
            if (choosing) ChoiceList(
                step = step,
                texts = texts,
                isDone = { state.isComplete(it) },
                done = state.doneCount(step),
                onPick = { picked ->
                    scope.launch { textPager.scrollToPage(picked) }
                    choosing = false
                },
                modifier = paneModifier,
            ) else Column(paneModifier, horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(
                    state = textPager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    key = { texts[it].id },
                    pageSpacing = 24.dp,
                    verticalAlignment = Alignment.Top,
                    // A choice group's text is picked from its options, not swiped to.
                    userScrollEnabled = !choice,
                ) { i ->
                    TextSheet(
                        text = texts[i],
                        step = step,
                        pagerState = pageStates[i],
                        current = i == current,
                        onPageCount = { pageCounts[i] = it },
                        onFit = { room, needed -> fit(texts[i], room, needed) },
                        textScale = state.textScale,
                        lettersPerSecond = state.speedFor(texts[i]),
                        playing = playing && i == current,
                        cycle = cycle,
                        onCycleStart = { cycleStart = it },
                        onReachedEnd = { awaitingTap = it },
                        follow = follow.takeIf { i == current },
                        onAyatRead = onAyatRead.takeIf { i == current },
                    )
                }
                if (showCounts && readOnly && text.count > 1) {
                    Text(
                        stringResource(R.string.times_count, uiDigits(text.count)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MustardLight,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                readOnlyFooter?.invoke()
                // A group's place among its texts is in the title on top (no dots here, saving room).
                if (choice) {
                    BackToOptions(onClick = { choosing = true })
                }
            }
        }
        val dial: @Composable (Modifier, Dp) -> Unit = { dialModifier, max ->
            CounterDial(
                done = done,
                target = target,
                complete = textDone,
                pressed = pressed,
                onCount = count,
                modifier = dialModifier.graphicsLayer { translationX = nudge() },
                maxDiameter = max,
            )
        }
        val footer: @Composable (Modifier, Boolean) -> Unit = { footerModifier, swipeHint ->
            if (!readOnly) ReaderFooter(
                mode = mode,
                counted = counted,
                done = done,
                isLast = isLast,
                stepDone = stepDone,
                sectionComplete = sectionComplete,
                awaitingTap = playing && awaitingTap,
                confirmReset = confirmReset,
                playable = playable,
                playing = playing,
                onTogglePlay = { onTogglePlay(text.id) },
                onUndo = undo,
                onReset = reset,
                onMarkDone = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    // The last text of a group to read finishes it: every one of its texts is done.
                    actions.onSetComplete(if (group && !step.isChoice) step else text, true)
                },
                onMarkAndNext = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    actions.onSetComplete(text, true)
                    next?.let(goToText)
                },
                onUnmarkDone = {
                    haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
                    // A text passed by in a finished choice group: undoing undoes the group.
                    actions.onSetComplete(if (textDone) text else step, false)
                },
                onNextPage = turnPage,
                onNextText = { if (choice) choosing = true else next?.let(goToText) ?: onNext() },
                choice = choice,
                task = step.type == ItemType.TASK,
                onNext = onNext,
                nudge = nudge,
                swipeHint = swipeHint,
                modifier = footerModifier,
            )
        }
        if (compact) {
            // Short (a phone held sideways): the text the full height on one side; the counter with
            // the buttons under it on the other, without the swipe hint, to leave the counter room.
            Row(
                modifier = Modifier.fillMaxSize().widthIn(max = WideMaxWidth),
                horizontalArrangement = Arrangement.spacedBy(SideGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                textPane(Modifier.weight(1f).fillMaxHeight())
                Column(
                    modifier = Modifier.weight(0.8f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // The counter takes what the buttons leave of the height.
                    if (showDial) {
                        dial(Modifier.weight(1f).fillMaxWidth(), SideDialMax)
                        Spacer(Modifier.height(6.dp))
                    }
                    footer(Modifier.widthIn(max = ReaderMaxWidth).fillMaxWidth(), false)
                }
            }
        } else if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().widthIn(max = WideMaxWidth),
                horizontalArrangement = Arrangement.spacedBy(WideGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                textPane(Modifier.weight(1f).fillMaxHeight())
                Column(
                    modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (showDial) {
                        val room = (paneHeight - SidePaneFooterRoom).coerceAtLeast(MinSideDial)
                        dial(Modifier.fillMaxWidth(), minOf(WideDialMax, room))
                        Spacer(Modifier.height(16.dp))
                    }
                    footer(Modifier.widthIn(max = ReaderMaxWidth).fillMaxWidth(), true)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxHeight().widthIn(max = ReaderMaxWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                textPane(Modifier.weight(1f).fillMaxWidth())
                if (showDial) {
                    Spacer(Modifier.height(8.dp))
                    dial(Modifier.fillMaxWidth(), dialSize)
                    Spacer(Modifier.height(24.dp))
                } else {
                    Spacer(Modifier.height(12.dp))
                }
                footer(Modifier.widthIn(max = ReaderMaxWidth), true)
            }
        }
    }
}

/**
 * A recitation the reader goes along with: [place] is its ayah and word (both lit on the page), read as
 * it moves; while it is [Place.turning], the pages turn with it. [onLeft]: its reader turned one by hand.
 */
class ReaderFollow(val place: () -> Place?, val onLeft: () -> Unit) {
    data class Place(val ayah: Int, val word: Int, val turning: Boolean)
}

/** The light behind the ayah recited. */
private val FollowedAyah = MustardLight.copy(alpha = 0.17f)

/** The one behind its word. */
private val FollowedWord = MustardLight.copy(alpha = 0.42f)

/** A page left sooner than read this fast (its marks counted) was only turned past, not read. */
private const val QUICKEST_LETTERS_PER_SECOND = 45f
private const val MIN_READ_MILLIS = 2_000L
private const val MAX_READ_MILLIS = 20_000L

/** The words the pages turn ahead of the one recited, for the eye to go on. */
private const val FOLLOW_WORDS_AHEAD = 1

/** The room above and below the Quran's text on its pages. */
private val QuranTextMargin = 20.dp

/**
 * Turns to [page]. A text just opened may have its pages counted before they are laid out: it is
 * turned again, then, the frames after. A touch meanwhile stops it, not what comes after.
 */
private suspend fun PagerState.turnTo(page: Int) {
    try {
        for (attempt in 1..30) {
            if (currentPage == page) return
            if (kotlin.math.abs(page - currentPage) > 2) scrollToPage(page) else animateScrollToPage(page)
            if (currentPage != page) withFrameNanos { }
        }
    } catch (_: kotlinx.coroutines.CancellationException) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
    }
}

/** Lights the lines' parts [shape], [down] from where they lie, with some [room] at their sides. */
private fun DrawScope.light(shape: List<Rect>, color: Color, down: Int, room: Dp) = translate(top = down.toFloat()) {
    val side = room.toPx()
    val edge = 2.5.dp.toPx()
    shape.forEach { on ->
        drawRoundRect(
            color,
            topLeft = Offset(on.left - side, on.top + edge),
            size = Size(on.width + 2 * side, on.height - 2 * edge),
            cornerRadius = CornerRadius(10.dp.toPx()),
        )
    }
}

/**
 * A text of the step (its own, or one of its group's), cut into pages that fit the screen, turned
 * sideways, with «١ / ٣» under them: its opening stays above the pages, its source and notes come
 * after its last line.
 */
@Composable
private fun TextSheet(
    text: ProgramItem,
    step: ProgramItem,
    pagerState: PagerState,
    /** Whether this is the text shown: only it reports how much room it needs. */
    current: Boolean,
    onPageCount: (Int) -> Unit,
    /** The room the text has and the room it needs (px), so a counted text can be given more. */
    onFit: (room: Int, needed: Int) -> Unit,
    textScale: Float,
    lettersPerSecond: Float,
    playing: Boolean,
    cycle: Int,
    onCycleStart: (Long) -> Unit,
    onReachedEnd: (Boolean) -> Unit,
    follow: ReaderFollow? = null,
    onAyatRead: ((IntRange) -> Unit)? = null,
) {
    // Where the ayat lie, and the height of the opening over them; only for a recitation followed, or to tell those read.
    var ayat by remember(text.id, textScale) { mutableStateOf<Pair<AyatLayout, Int>?>(null) }
    // Where the text's lines (and the source and notes under it) lie, once laid out.
    var spans by remember(text.id, textScale) { mutableStateOf<List<Span>?>(null) }
    val latestPageCount by rememberUpdatedState(onPageCount)
    val latestFit by rememberUpdatedState(onFit)
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The opening (أعوذ بالله…, بسم الله…) heads the text, so it shows on its first page only.
        // (The Quran's with more room above and below it, easier to read.)
        val margin = if (text.type == ItemType.QURAN) QuranTextMargin else 8.dp
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(top = margin, bottom = margin)
        ) {
            val height = constraints.maxHeight
            val cuts = remember(spans, height) { spans?.let { cutIntoPages(it, height) } }
            // The long sources and notes under the text: folded, opened by a tap where they show.
            var notesOpen by remember(text.id) { mutableStateOf(false) }
            var notesFold by remember(text.id) { mutableStateOf(false) }
            var notesSpan by remember(text.id) { mutableStateOf<Span?>(null) }
            LaunchedEffect(cuts?.size) { cuts?.let { latestPageCount(it.size) } }
            LaunchedEffect(spans, height, current) {
                val needed = spans?.maxOfOrNull { it.bottom } ?: return@LaunchedEffect
                if (current) latestFit(height, needed)
            }
            val single = (cuts?.size ?: 1) <= 1
            // The ayah recited and its word, lit behind the text (which is not drawn again for them).
            val lit by remember(follow) {
                derivedStateOf {
                    val ayah = follow?.place()?.ayah ?: return@derivedStateOf null
                    ayat?.let { (layout, opening) -> layout.shape(ayah)?.let { it to opening } }
                }
            }
            val litWord by remember(follow) {
                derivedStateOf {
                    val place = follow?.place() ?: return@derivedStateOf null
                    ayat?.let { (layout, opening) -> layout.wordShape(place.ayah, place.word)?.let { it to opening } }
                }
            }
            if (follow != null) {
                // The pages turn with the recitation…
                LaunchedEffect(follow, cuts) {
                    val pages = cuts ?: return@LaunchedEffect
                    snapshotFlow {
                        val place = follow.place()?.takeIf { it.turning }
                        val (layout, opening) = ayat ?: return@snapshotFlow null
                        // (Their number is told a moment after they are cut.)
                        if (place == null || pagerState.pageCount != pages.size) return@snapshotFlow null
                        if (place.ayah == 0) return@snapshotFlow 0
                        layout.lineTop(place.ayah, place.word, FOLLOW_WORDS_AHEAD)
                            ?.let { top -> pages.indexOfLast { it.top <= top + opening + 1 }.coerceAtLeast(0) }
                    }.distinctUntilChanged().collect { page ->
                        if (page != null) pagerState.turnTo(page)
                    }
                }
                // …until one is turned by hand.
                val dragged by pagerState.interactionSource.collectIsDraggedAsState()
                LaunchedEffect(follow, dragged) { if (dragged) follow.onLeft() }
            }
            if (onAyatRead != null) {
                // The ayat of a page stayed on as long as reading it takes, at its quickest.
                val latestRead by rememberUpdatedState(onAyatRead)
                val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
                val shown = pagerState.settledPage
                LaunchedEffect(shown, cuts, ayat, lifecycle) {
                    val (layout, opening) = ayat ?: return@LaunchedEffect
                    val pages = cuts ?: return@LaunchedEffect
                    val cut = pages.getOrNull(shown) ?: return@LaunchedEffect
                    val read = layout.endingBetween(cut.top - opening, cut.bottom - opening) ?: return@LaunchedEffect
                    val letters = text.text.length.toFloat() * (cut.bottom - cut.top) / pages.last().bottom.coerceAtLeast(1)
                    // (Not while the app is left open behind another, or the screen off.)
                    lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                        delay((letters / QUICKEST_LETTERS_PER_SECOND * 1000).toLong().coerceIn(MIN_READ_MILLIS, MAX_READ_MILLIS))
                        latestRead(read)
                    }
                }
            }
            // The text is laid out once, out of sight: it records its drawing, and each page draws
            // its slice of that drawing. Laying the whole text out on every page (a long surah, its
            // justification measured again each time) made turning the pages lag.
            val drawing = rememberGraphicsLayer()
            // Recorded again only when what it draws has changed (the text, its size, the text's
            // scale, its notes opened or folded, the reading highlight playing): the screen around it
            // recomposing as the pages turn invalidates its drawing, and recording a long surah anew
            // each time (~70 ms) made the pages lag as they settled. While reading aloud it is
            // recorded every time (the highlight moves).
            val recordedFor = remember(drawing) { arrayOfNulls<Any>(1) }
            val drawn = listOf(text, textScale, notesOpen, playing, cycle)
            val record = Modifier.drawWithContent {
                val now = drawn + size
                if (playing || recordedFor[0] != now) {
                    drawing.record { this@drawWithContent.drawContent() }
                    recordedFor[0] = now
                }
            }
            Box(Modifier.layout { measurable, constraints ->
                val laidOut = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                layout(0, 0) { laidOut.place(0, 0) }
            }) {
                PageTexts(
                    item = text,
                    step = step,
                    textScale = textScale,
                    lettersPerSecond = lettersPerSecond,
                    playing = playing,
                    cycle = cycle,
                    onCycleStart = onCycleStart,
                    onReachedEnd = onReachedEnd,
                    onSpans = { spans = it },
                    notesOpen = notesOpen,
                    onNotesFold = { notesFold = true },
                    onNotesSpan = { notesSpan = it },
                    onAyat = if (follow == null && onAyatRead == null) null else ({ layout, opening -> ayat = layout to opening }),
                    modifier = Modifier
                        .width(this@BoxWithConstraints.maxWidth)
                        .then(record),
                )
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 24.dp,
                verticalAlignment = Alignment.Top,
            ) { index ->
                val cut = cuts?.getOrNull(index)
                // A page after the first hides the top of its first line's leading, where the marks
                // under the line before it (on the page before) reach.
                val trim = if (index > 0) with(density) { PageTopTrim.roundToPx() } else 0
                val top = (cut?.top ?: 0) + trim
                val window = (cut?.let { it.bottom - top } ?: height).coerceIn(0, height)
                // A text that fits is centred; the pages of a long one start at the top.
                Box(Modifier.fillMaxSize(), contentAlignment = if (single) Alignment.Center else Alignment.TopCenter) {
                    Box(
                        Modifier
                            .padding(top = with(density) { trim.toDp() })
                            .fillMaxWidth()
                            .height(with(density) { window.toDp() })
                            .clipToBounds()
                            // A tap on the folded sources and notes opens them (or folds them again);
                            // anywhere else it goes on to the screen (counting).
                            .then(
                                if (notesFold) Modifier.pointerInput(top) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val y = top + down.position.y.toInt()
                                        val span = notesSpan
                                        if (span != null && y in span.top..span.bottom) {
                                            down.consume()
                                            val up = waitForUpOrCancellation()
                                            if (up != null) { up.consume(); notesOpen = !notesOpen }
                                        }
                                    }
                                } else Modifier
                            )
                            // Nothing until laid out, so it does not flash unpaged.
                            .drawBehind {
                                if (cuts == null) return@drawBehind
                                lit?.let { (shape, opening) -> light(shape, FollowedAyah, opening - top, 5.dp) }
                                litWord?.let { (shape, opening) -> light(shape, FollowedWord, opening - top, 3.dp) }
                                translate(top = -top.toFloat()) { drawLayer(drawing) }
                            },
                    )
                }
            }
        }
        if (pagerState.pageCount > 1) PageNumberOf(pagerState)
    }
}

/**
 * A choice group's options: «اختر ٢ من ٥», how many are done, and its texts — the done ones ticked
 * gold — each opening its text.
 */
@Composable
private fun ChoiceList(
    step: ProgramItem,
    texts: List<ProgramItem>,
    isDone: (ProgramItem) -> Boolean,
    done: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.reader_choice_title, uiDigits(step.choose), uiDigits(texts.size)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NightInk,
        )
        Text(
            stringResource(R.string.reader_choice_progress, uiDigits(minOf(done, step.target)), uiDigits(step.target)),
            style = MaterialTheme.typography.labelLarge,
            color = MustardLight,
            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
        )
        texts.forEachIndexed { index, text ->
            val finished = isDone(text)
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(shape)
                    .background(if (finished) MustardLight.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.07f))
                    .border(1.dp, if (finished) MustardLight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f), shape)
                    .clickable { onPick(index) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (finished) MustardLight else Color.Transparent)
                        .border(1.5.dp, if (finished) MustardLight else Color.White.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (finished) Icon(Icons.Filled.Check, stringResource(R.string.step_state_done), tint = GoldInk, modifier = Modifier.size(18.dp))
                    else Text(uiDigits(index + 1), style = MaterialTheme.typography.labelMedium, color = NightInk)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text.title.ifBlank { text.text },
                        style = MaterialTheme.typography.titleSmall,
                        color = NightInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (text.title.isNotBlank() && text.text.trim() != text.title.trim()) {
                        Text(
                            text.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (text.target > 1) {
                    Text(
                        stringResource(R.string.times_count, uiDigits(text.target)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MustardLight,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Under a choice group's text: back to its options. */
@Composable
private fun BackToOptions(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(top = 2.dp)) {
        Icon(ChoiceIcon, null, tint = MustardLight, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.reader_back_to_options), style = MaterialTheme.typography.labelLarge, color = MustardLight)
    }
}

/** A list with ticks: a group's options. */
private val ChoiceIcon: ImageVector = materialIcon("DhikraChoice") {
    materialPath {
        moveTo(3f, 5f); lineTo(5f, 5f); lineTo(5f, 7f); lineTo(3f, 7f); close()
        moveTo(3f, 11f); lineTo(5f, 11f); lineTo(5f, 13f); lineTo(3f, 13f); close()
        moveTo(3f, 17f); lineTo(5f, 17f); lineTo(5f, 19f); lineTo(3f, 19f); close()
        moveTo(8f, 5f); lineTo(21f, 5f); lineTo(21f, 7f); lineTo(8f, 7f); close()
        moveTo(8f, 11f); lineTo(21f, 11f); lineTo(21f, 13f); lineTo(8f, 13f); close()
        moveTo(8f, 17f); lineTo(21f, 17f); lineTo(21f, 19f); lineTo(8f, 19f); close()
    }
}

/** «٢ / ٣»: the page shown of a text's pages. */
@Composable
private fun PageNumberOf(pagerState: PagerState) = PageNumber(pagerState.currentPage, pagerState.pageCount)

@Composable
private fun PageNumber(page: Int, count: Int) {
    val spoken = stringResource(R.string.reader_page_position, uiDigits(page + 1), uiDigits(count))
    Text(
        text = uiDigits("${page + 1} / $count"),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = Color.White.copy(alpha = 0.75f),
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = spoken }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 3.dp),
    )
}


/** How far a page must be dragged (a share of the screen) to turn when let go. */
private const val MinDragToTurn = 0.12f

/**
 * The pager's fling: a page dragged at least [MinDragToTurn] of the screen turns when let go, even
 * slowly (it is given a turning speed in the drag's direction) — the pager alone would need half
 * the screen or a fast flick, and a drag handed over from a long text at its end rarely has that
 * speed, so it fell back. A shorter drag springs back; a flick the other way still wins.
 */
@Composable
private fun deliberateFling(state: PagerState): TargetedFlingBehavior {
    val base = PagerDefaults.flingBehavior(state)
    val turnSpeed = with(LocalDensity.current) { 700.dp.toPx() }
    return remember(base, state, turnSpeed) { DeliberateFling(base, state, turnSpeed) }
}

private class DeliberateFling(
    private val base: TargetedFlingBehavior,
    private val state: PagerState,
    private val turnSpeed: Float,
) : TargetedFlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float, onRemainingDistanceUpdated: (Float) -> Unit): Float {
        // Forward (towards the next page) is positive, for the offset as for the velocity.
        val offset = state.currentPageOffsetFraction
        val passedHalf = state.currentPage != state.settledPage
        val velocity = when {
            passedHalf -> initialVelocity
            offset.absoluteValue < MinDragToTurn -> 0f
            // A real flick decides, either way; let go slowly, the page turns the way it was dragged.
            initialVelocity.absoluteValue >= turnSpeed -> initialVelocity
            else -> offset.sign * turnSpeed
        }
        return with(base) { performFling(velocity, onRemainingDistanceUpdated) }
    }
}

/**
 * Notices a swipe to the next screen while the one shown is not done yet (the pager ends there):
 * what of the swipe is left past the pager's end, once more than [threshold] or a quick fling, calls
 * [onBlocked] — once per swipe.
 */
private class BlockedSwipe(
    private val threshold: Float,
    private val isBlocked: () -> Boolean,
    private val onBlocked: () -> Unit,
) : NestedScrollConnection {
    private var pulled = 0f
    private var fired = false

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y < 0f && isBlocked()) {
            pulled -= available.y
            if (!fired && pulled > threshold) {
                fired = true
                onBlocked()
            }
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!fired && available.y < -1_500f && isBlocked()) onBlocked()
        pulled = 0f
        fired = false
        return Velocity.Zero
    }
}

/**
 * Scrolls the text so the highlighted word stays in view while reading along. The highlight
 * [fraction] of the way through the text is shown at the same fraction of the scroll; the user's
 * own scrolling takes over until they let go.
 */
internal fun followHighlight(scroll: ScrollState, fraction: Float) {
    val range = scroll.maxValue
    if (scroll.isScrollInProgress || range <= 0 || range == Int.MAX_VALUE) return
    scroll.dispatchRawDelta((fraction * range).roundToInt() - scroll.value.toFloat())
}

/**
 * «٣/٥»: the text shown among a group's texts, read right to left in Arabic (the shown one on the
 * right) — digits around a slash would otherwise run left to right.
 */
@Composable
private fun groupPosition(shown: Int, total: Int): String {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Right-to-left marks round the slash split the run, so it follows the paragraph's direction.
    val slash = if (rtl) "\u200F/\u200F" else "/"
    return uiDigits(shown) + slash + uiDigits(total)
}

/**
 * The step's title under the check boxes, on a darker, translucent pill; a group's with the app's
 * stacked-texts mark and the text shown among its texts ([textPosition], «٣/٥») on the same line.
 */
@Composable
private fun StepTitle(step: ProgramItem, textPosition: String? = null, modifier: Modifier = Modifier) {
    if (step.title.isBlank() && textPosition == null) return
    Row(
        modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 13.2.dp, vertical = 3.3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step.isGroup) {
            Icon(GroupIcon, stringResource(R.string.step_group), tint = MustardLight, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = step.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (textPosition != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = textPosition,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MustardLight,
                maxLines = 1,
            )
        }
    }
}

/**
 * One step of the section on the reader's top bar: [done] or not, the [current] one, and for a
 * current group the share of its texts done ([groupShare]).
 */
internal data class StepMark(val done: Boolean, val current: Boolean, val groupShare: Float? = null)

/**
 * The reader's top bar: the close button, and the section's steps as a row of check boxes — done
 * ones gold with a tick, the current one outlined brighter; a current group is a ring filling
 * with its texts, a tick once complete, and a long press on it finishes (or undoes) the whole
 * group. Too many steps to fit make small dots, then just «٥/٩».
 */
@Composable
private fun ReaderTopBar(
    position: String,
    marks: List<StepMark>,
    groupComplete: Boolean,
    onSetGroupComplete: (Boolean) -> Unit,
    onClose: () -> Unit,
    /** Edit mode: the gold «تعديل» mark in place of the check boxes, and no menu. */
    editing: Boolean = false,
    /** Only to read: no check boxes and no menu, only the way out. */
    readOnly: Boolean = false,
    /** Read only: buttons of its own, at the far end. */
    readOnlyActions: (@Composable RowScope.() -> Unit)? = null,
    /** Read only: the title between the way out and its buttons; null: none there. */
    title: String? = null,
    /** The step's menu, at the far end (top left in Arabic). */
    menu: @Composable () -> Unit = {},
) {
    // Read only, its title is centred on the whole bar (not between the way out and its buttons,
    // which differ in width): kept clear of the wider of the two sides.
    var actionsWidth by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val side = with(androidx.compose.ui.platform.LocalDensity.current) { maxOf(ActionSize, actionsWidth.toDp()) }
    Box(Modifier.fillMaxWidth().height(TopBarHeight), contentAlignment = Alignment.Center) {
    if (readOnly && title != null && !editing) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NightInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = side + 4.dp),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(TopBarHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ActionSize), contentAlignment = Alignment.CenterStart) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.close), tint = NightInk)
            }
        }
        if (editing) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { EditingBadge() }
        } else if (readOnly) {
            Spacer(Modifier.weight(1f))
        } else {
            StepMarks(
                marks = marks,
                position = position,
                groupComplete = groupComplete,
                onSetGroupComplete = onSetGroupComplete,
                modifier = Modifier.weight(1f),
            )
        }
        if (readOnly && readOnlyActions != null) {
            // Its own buttons, at the far end (flush left in Arabic), as the close button is at the start.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.onSizeChanged { actionsWidth = it.width },
                content = readOnlyActions,
            )
        } else {
            Box(Modifier.width(ActionSize), contentAlignment = Alignment.CenterEnd) { if (!editing && !readOnly) menu() }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StepMarks(
    marks: List<StepMark>,
    position: String,
    groupComplete: Boolean,
    onSetGroupComplete: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val index = marks.indexOfFirst { it.current }
    val currentMark = marks.getOrNull(index)
    // The current step is a group: its ring (or its tick once complete) finishes or undoes it all.
    val isGroup = currentMark?.groupShare != null || (currentMark?.done == true && groupComplete)
    val spoken = stringResource(R.string.reader_position, uiDigits(index + 1), uiDigits(marks.size))
    val groupAction = stringResource(if (groupComplete) R.string.undo_done else R.string.group_complete_all)
    val toggleGroup = {
        haptic.performHapticFeedback(if (groupComplete) HapticFeedbackType.ToggleOff else HapticFeedbackType.Confirm)
        onSetGroupComplete(!groupComplete)
    }
    BoxWithConstraints(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spoken
            if (isGroup) customActions = listOf(CustomAccessibilityAction(groupAction) { toggleGroup(); true })
        },
        contentAlignment = Alignment.Center,
    ) {
        val box = 18.dp
        val gap = 6.dp
        when {
            (box + gap) * marks.size <= maxWidth -> Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                marks.forEach { mark ->
                    val longPress = if (mark.current && isGroup) {
                        Modifier.combinedClickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {},
                            onLongClick = toggleGroup,
                        )
                    } else Modifier
                    StepCheck(mark, box, longPress)
                }
            }
            (10.dp + 4.dp) * marks.size <= maxWidth -> Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                marks.forEach { mark ->
                    Box(
                        Modifier
                            .size(if (mark.current) 10.dp else 8.dp)
                            .background(
                                when {
                                    mark.done -> MustardLight
                                    mark.current -> NightInk
                                    else -> Color.White.copy(alpha = 0.25f)
                                },
                                CircleShape,
                            )
                    )
                }
            }
            else -> Text(
                text = position,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = NightInk,
                maxLines = 1,
            )
        }
    }
}

/** One step's box: a gold tick when done, an outline while to do (brighter for the current one); a ring for a current group. */
@Composable
private fun StepCheck(mark: StepMark, size: Dp, modifier: Modifier = Modifier) {
    val share = mark.groupShare
    val shape = RoundedCornerShape(5.dp)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        when {
            mark.done -> Box(
                Modifier
                    .fillMaxSize()
                    .background(MustardLight, shape)
                    .then(if (mark.current) Modifier.border(1.5.dp, Color.White, shape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, null, tint = GoldInk, modifier = Modifier.size(size * 0.75f))
            }
            share != null -> {
                // A group under way: its texts done, round a ring.
                val progress by animateFloatAsState(share.coerceIn(0f, 1f), label = "groupMark")
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = MustardLight,
                    // As bright as the current step's outline: this is where the reader is.
                    trackColor = Color.White.copy(alpha = 0.75f),
                    strokeWidth = 2.5.dp,
                    gapSize = 0.dp,
                )
            }
            else -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = if (mark.current) 0.14f else 0f), shape)
                    .border(
                        if (mark.current) 2.dp else 1.5.dp,
                        Color.White.copy(alpha = if (mark.current) 0.9f else 0.35f),
                        shape,
                    )
            )
        }
    }
}

/**
 * A source or a note under the text: whole while short; past [FOLDED_LINES] lines, folded to them
 * with a chevron, opened (or folded again) by a tap on them — the page handles it, as what a page
 * shows is a drawing of the text laid out out of sight.
 */
@Composable
private fun FoldingText(
    text: String,
    style: TextStyle,
    color: Color,
    /** Opened (by a tap on the page, see [PageTexts]). */
    open: Boolean,
    /** Says it is long enough to fold. */
    onFolds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var folds by remember(text) { mutableStateOf(false) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = if (open) Int.MAX_VALUE else FOLDED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!open && it.hasVisualOverflow && !folds) { folds = true; onFolds() } },
        )
        if (folds) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MustardLight.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = if (open) 180f else 0f },
            )
        }
    }
}

/** Lines a long source or note shows folded. */
private const val FOLDED_LINES = 2

/** The step's opening line (أعوذ بالله…, بسم الله…), in gold over its text; nothing when it has none. */
@Composable
private fun PageOpening(item: ProgramItem, textScale: Float, modifier: Modifier = Modifier) {
    if (item.opening.isBlank()) return
    val quran = item.type == ItemType.QURAN
    val style = if (quran) ReadingStyles.quranOpening(textScale)
    else ReadingStyles.dua(textScale).copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
    // A line of its own, without the reading line height's room above and below it.
    Text(
        text = item.opening,
        style = style.copy(
            lineHeight = style.fontSize * 1.4f,
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
            ),
        ),
        color = MustardLight,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * The text's opening line, its words, then its source and notes. Reports where the opening, the
 * lines and the block under them lie ([onSpans]), so it can be cut into pages (the opening on the
 * first one only).
 */
@Composable
private fun PageTexts(
    item: ProgramItem,
    step: ProgramItem,
    textScale: Float,
    lettersPerSecond: Float,
    playing: Boolean,
    cycle: Int,
    onCycleStart: (Long) -> Unit,
    onReachedEnd: (Boolean) -> Unit,
    onSpans: (List<Span>) -> Unit,
    modifier: Modifier = Modifier,
    /** The long sources and notes opened, and saying some fold (with where they lie, [onNotesSpan]). */
    notesOpen: Boolean = false,
    onNotesFold: () -> Unit = {},
    onNotesSpan: (Span?) -> Unit = {},
    /** Told where the ayat lie, and the height of the opening over them. */
    onAyat: ((AyatLayout, Int) -> Unit)? = null,
) {
    val inGroup = step.isGroup
    val quran = item.type == ItemType.QURAN
    val text = remember(item.text, quran) { if (quran) ArabicText.withAyahMarkers(item.text) else item.text }
    // A text of a group also shows what its group says.
    val sources = listOf(item.source, if (inGroup) step.source else "").filter { it.isNotBlank() }
    val notes = listOf(item.note, if (inGroup) step.note else "").filter { it.isNotBlank() }

    // The block under the text (source, notes) starts where the text ends: sizes only, no
    // coordinates, which a page the pager has just recycled no longer has.
    var lines by remember { mutableStateOf<List<Span>>(emptyList()) }
    var openingHeight by remember { mutableIntStateOf(0) }
    var textHeight by remember { mutableIntStateOf(0) }
    var afterHeight by remember { mutableIntStateOf(0) }
    val latestSpans by rememberUpdatedState(onSpans)
    val latestNotesSpan by rememberUpdatedState(onNotesSpan)
    LaunchedEffect(lines, openingHeight, textHeight, afterHeight) {
        // The opening first (a block of its own), then the lines and what is under them, below it.
        val opening = if (openingHeight > 0) Span(0, openingHeight) else null
        val shifted = lines.map { Span(it.top + openingHeight, it.bottom + openingHeight) }
        val after = if (afterHeight > 0) Span(openingHeight + textHeight, openingHeight + textHeight + afterHeight) else null
        if (shifted.isNotEmpty() || after != null) latestSpans(listOfNotNull(opening) + shifted + listOfNotNull(after))
        latestNotesSpan(after)
    }
    var ayat by remember { mutableStateOf<AyatLayout?>(null) }
    val latestAyat by rememberUpdatedState(onAyat)
    LaunchedEffect(ayat, openingHeight, onAyat != null) { ayat?.let { latestAyat?.invoke(it, openingHeight) } }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (item.opening.isNotBlank()) {
            PageOpening(item, textScale, Modifier.onSizeChanged { openingHeight = it.height })
        }
        if (text.isNotBlank()) {
            // Centred; a du'a and a dhikr in bold.
            val style = when (item.type) {
                ItemType.QURAN -> ReadingStyles.quran(textScale).copy(textAlign = TextAlign.Center)
                ItemType.DUA -> ReadingStyles.dua(textScale).copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                ItemType.DHIKR -> ReadingStyles.dhikr(textScale).copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                ItemType.TASK, ItemType.HEADING, ItemType.NOTICE -> ReadingStyles.dhikr(textScale).copy(textAlign = TextAlign.Center)
            }
            ReaderText(
                text = text,
                // Under an opening line, no room above the first line: the two read together.
                style = if (item.opening.isNotBlank()) style.copy(
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.FirstLineTop,
                    ),
                ) else style,
                colors = NightTextColors,
                playing = playing,
                cycle = cycle,
                lettersPerSecond = lettersPerSecond,
                ornamentalAyahMarkers = quran,
                onCycleStart = onCycleStart,
                onReachedEnd = onReachedEnd,
                onTextLayout = { layout ->
                    lines = (0 until layout.lineCount).map {
                        Span(layout.getLineTop(it).toInt(), ceil(layout.getLineBottom(it)).toInt())
                    }
                },
                onAyatLayout = if (quran) ({ ayat = it }) else null,
                modifier = Modifier.fillMaxWidth().onSizeChanged { textHeight = it.height },
            )
        }
        if (sources.isNotEmpty() || notes.isNotEmpty() || item.instructions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { afterHeight = it.height },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // A task's instructions, numbered, under what it says to do.
                if (item.instructions.isNotEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item.instructions.forEachIndexed { index, line ->
                            Row {
                                Text(
                                    uiDigits(index + 1),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MustardLight,
                                    modifier = Modifier.width(26.dp),
                                )
                                Text(
                                    line,
                                    style = ReadingStyles.task(textScale).copy(textAlign = TextAlign.Start),
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                }
                // Long ones fold to two lines, a tap opening them: the text keeps the room.
                sources.forEach { source ->
                    FoldingText(
                        text = source,
                        style = ReadingStyles.hadithMeta(textScale).copy(textAlign = TextAlign.Center),
                        color = Color.White.copy(alpha = 0.75f),
                        open = notesOpen,
                        onFolds = onNotesFold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                notes.forEach { note ->
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = NoteIcon,
                            contentDescription = stringResource(R.string.note_label),
                            tint = MustardLight.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 2.dp).size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        FoldingText(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                            open = notesOpen,
                            onFolds = onNotesFold,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
    }
}

/**
 * A hint line and a row of buttons. Every mode takes the same height, so the screen does not jump
 * when a step is finished.
 */
@Composable
private fun ReaderFooter(
    mode: FooterMode,
    counted: Boolean,
    done: Int,
    isLast: Boolean,
    stepDone: Boolean,
    sectionComplete: Boolean,
    awaitingTap: Boolean,
    confirmReset: Boolean,
    playable: Boolean,
    playing: Boolean,
    onTogglePlay: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onMarkDone: () -> Unit,
    onMarkAndNext: () -> Unit,
    onUnmarkDone: () -> Unit,
    onNextPage: () -> Unit,
    onNextText: () -> Unit,
    onNext: () -> Unit,
    nudge: () -> Float,
    /** For a choice group: going on is back to its options. */
    choice: Boolean = false,
    /** For a task: done with its check box, the box unlocking the next step. */
    task: Boolean = false,
    /** «اسحب للأعلى للخطوة التالية» over the buttons (left out where height is short). */
    swipeHint: Boolean = true,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = mode,
        modifier = modifier,
        transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) { _, _ -> snap() }
        },
        label = "readerFooter",
    ) { current ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.heightIn(min = 22.dp), contentAlignment = Alignment.Center) {
                when (current) {
                    FooterMode.Choosing -> when {
                        stepDone && !isLast -> if (swipeHint) SwipeHint(stringResource(R.string.reader_swipe_hint))
                        stepDone -> Hint(stringResource(R.string.reader_choice_more_hint))
                        else -> Hint(stringResource(R.string.reader_choice_hint))
                    }
                    FooterMode.Counting -> when {
                        stepDone && !isLast -> if (swipeHint) SwipeHint(stringResource(R.string.reader_swipe_hint))
                        else -> Hint(stringResource(if (awaitingTap) R.string.reader_waiting else R.string.counter_screen_hint))
                    }
                    FooterMode.NextPage -> Hint(stringResource(R.string.reader_pages_hint))
                    FooterMode.MarkDone -> Hint(stringResource(if (task) R.string.task_check_hint else R.string.reader_done_hint))
                    FooterMode.MarkAndNext, FooterMode.NextText ->
                        Hint(stringResource(if (choice) R.string.reader_choice_more_hint else R.string.reader_group_hint))
                    FooterMode.Finished -> when {
                        !isLast -> if (swipeHint) SwipeHint(stringResource(R.string.reader_swipe_hint))
                        sectionComplete -> Hint(stringResource(R.string.section_complete), MustardLight)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(FooterButtonHeight),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val side = Modifier.weight(1f).fillMaxHeight()
                // What completes the text shakes "no" when the next step is swiped to too early.
                val shaken = side.graphicsLayer { translationX = nudge() }
                when (current) {
                    // The options are picked from the list; once the group is done, on to the next step.
                    FooterMode.Choosing -> if (stepDone) GoldButton(
                        icon = if (isLast) Icons.Filled.Close else Icons.Filled.KeyboardArrowUp,
                        label = stringResource(if (isLast) R.string.reader_back_to_list else R.string.reader_next_step),
                        onClick = onNext,
                        modifier = side,
                    )
                    FooterMode.Counting -> CountingBar(
                        done = done,
                        confirmReset = confirmReset,
                        playable = playable,
                        playing = playing,
                        onUndo = onUndo,
                        onReset = onReset,
                        onTogglePlay = onTogglePlay,
                    )
                    FooterMode.NextPage -> GoldButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        label = stringResource(R.string.reader_next_page),
                        onClick = onNextPage,
                        modifier = shaken,
                    )
                    // A task is ticked off once done: its box unlocks the next step.
                    FooterMode.MarkDone -> if (task) {
                        TaskCheckButton(checked = false, onToggle = onMarkDone, modifier = shaken)
                    } else GoldButton(
                        icon = Icons.Filled.Check,
                        label = stringResource(R.string.mark_done),
                        onClick = onMarkDone,
                        modifier = shaken,
                    )
                    FooterMode.MarkAndNext -> GoldButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        label = stringResource(R.string.reader_next_text),
                        onClick = onMarkAndNext,
                        modifier = shaken,
                    )
                    FooterMode.NextText, FooterMode.Finished -> {
                        when {
                            counted -> ResetButton(confirmReset, onReset, side, enabled = true)
                            // A task's box, ticked: unticked, the task is to do again.
                            task -> TaskCheckButton(checked = true, onToggle = onUnmarkDone, modifier = side)
                            else -> NightButton(UndoIcon, stringResource(R.string.undo_done), onUnmarkDone, side)
                        }
                        if (current == FooterMode.NextText) {
                            GoldButton(
                                icon = if (choice) ChoiceIcon else Icons.AutoMirrored.Filled.ArrowForward,
                                label = stringResource(if (choice) R.string.reader_back_to_options else R.string.reader_next_text),
                                onClick = onNextText,
                                modifier = shaken,
                            )
                        } else {
                            GoldButton(
                                icon = if (isLast) Icons.Filled.Close else Icons.Filled.KeyboardArrowUp,
                                label = stringResource(if (isLast) R.string.reader_back_to_list else R.string.reader_next_step),
                                onClick = onNext,
                                modifier = side,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A counted text's controls: the counters' bar, undo on one side and reset on the other, with
 * reading along — play, or pause while playing — as a quiet gold button in its middle when the
 * text is [playable] (it fits on one page).
 */
@Composable
private fun RowScope.CountingBar(
    done: Int,
    confirmReset: Boolean,
    playable: Boolean,
    playing: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onTogglePlay: () -> Unit,
) {
    CounterBar(
        undoEnabled = done > 0,
        resetEnabled = done > 0,
        confirmReset = confirmReset,
        onUndo = onUndo,
        onReset = onReset,
        centerSize = PlayButtonSize,
        modifier = Modifier.weight(1f).fillMaxHeight(),
        center = if (playable) {
            { PlayToggle(playing = playing, onToggle = onTogglePlay, size = PlayButtonSize) }
        } else null,
    )
}

/**
 * A task's check box, as wide as a button: «أتممت هذه المهمة» by a square box — gold with a tick
 * once checked. Checking it does the task (and unlocks the next step); unchecking undoes it.
 */
@Composable
private fun TaskCheckButton(checked: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (checked) MustardLight.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f))
            .border(1.5.dp, if (checked) MustardLight.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.45f), shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) MustardLight else Color.Transparent)
                .border(2.dp, if (checked) MustardLight else Color.White.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Filled.Check, null, tint = GoldInk, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(if (checked) R.string.task_checked else R.string.task_check_label),
            style = MaterialTheme.typography.labelLarge,
            color = if (checked) MustardLight else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ResetButton(confirm: Boolean, onClick: () -> Unit, modifier: Modifier, enabled: Boolean) {
    NightButton(
        icon = Icons.Filled.Refresh,
        label = stringResource(if (confirm) R.string.counter_reset_confirm else R.string.counter_reset),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
private fun GoldButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = MustardLight, contentColor = GoldInk),
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Hint(text: String, color: Color = Color.White.copy(alpha = 0.6f)) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = color, textAlign = TextAlign.Center)
}

/** Gold hint with a chevron that keeps lifting, showing the way the next step comes from. */
@Composable
internal fun SwipeHint(text: String) {
    val lift by rememberInfiniteTransition(label = "swipeHint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "swipeHintLift",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = null,
            tint = MustardLight,
            modifier = Modifier.size(20.dp).graphicsLayer {
                translationY = -4.dp.toPx() * lift
                alpha = 0.55f + 0.45f * lift
            },
        )
        Spacer(Modifier.width(4.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = MustardLight)
    }
}
