package io.github.arcm111.dhikra.ui.today

import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.RowScope
import io.github.arcm111.dhikra.ui.components.TaskIcon
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import io.github.arcm111.dhikra.data.PeriodProgress
import io.github.arcm111.dhikra.data.ProgressPeriod
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.produceState
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.ui.components.WarningIcon
import io.github.arcm111.dhikra.ui.library.collectionName
import io.github.arcm111.dhikra.ui.library.CollectionBar
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.animation.core.animateFloatAsState
import io.github.arcm111.dhikra.ui.components.GoldInk
import io.github.arcm111.dhikra.ui.components.Slice
import io.github.arcm111.dhikra.ui.components.slice
import io.github.arcm111.dhikra.ui.components.panelSlice
import io.github.arcm111.dhikra.ui.editor.tintedHeader
import io.github.arcm111.dhikra.ui.editor.sectionHeaderColor
import io.github.arcm111.dhikra.ui.editor.sectionTone
import io.github.arcm111.dhikra.ui.prayer.rememberSecondOfDay
import io.github.arcm111.dhikra.ui.library.LibraryTab
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.mutableIntStateOf
import io.github.arcm111.dhikra.ui.prayer.anchorShortLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalResources
import io.github.arcm111.dhikra.data.Program
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.components.DhikraHeader
import io.github.arcm111.dhikra.ui.components.DhikraLogo
import io.github.arcm111.dhikra.ui.components.headerAppBarColors
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.OverflowMenu
import io.github.arcm111.dhikra.ui.prayer.icon
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.prayer.rememberMinuteOfDay
import io.github.arcm111.dhikra.ui.prayer.untilText
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits
import io.github.arcm111.dhikra.ui.prayer.shownName
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.library.libraryCollections
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.arcm111.dhikra.ui.components.LibraryIcon
import io.github.arcm111.dhikra.ui.components.TodayIcon
import io.github.arcm111.dhikra.ui.components.ProgramIcon
import io.github.arcm111.dhikra.ui.home.ProgramSwitcher
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import io.github.arcm111.dhikra.data.DailyCounter
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.ui.components.FavouriteIcon
import io.github.arcm111.dhikra.ui.library.EntryCard
import io.github.arcm111.dhikra.ui.library.GroupEntryCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.ExtendedFloatingActionButton
import io.github.arcm111.dhikra.ui.components.SectionIcon
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.ExperimentalFoundationApi
import io.github.arcm111.dhikra.ui.components.HomeIcon
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import io.github.arcm111.dhikra.data.SectionClock
import java.util.TimeZone
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.ui.components.starLattice
import io.github.arcm111.dhikra.ui.components.NightInk
import io.github.arcm111.dhikra.ui.theme.ForestLight
import io.github.arcm111.dhikra.ui.components.StepNode
import io.github.arcm111.dhikra.ui.components.TimelineRow
import io.github.arcm111.dhikra.ui.components.TimelineSegments
import io.github.arcm111.dhikra.ui.components.StepState
import io.github.arcm111.dhikra.ui.components.StepNodeSize
import io.github.arcm111.dhikra.ui.components.LocalSectionComplete
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.ui.theme.OrangeLight
import io.github.arcm111.dhikra.ui.theme.Orange
import io.github.arcm111.dhikra.ui.home.ProgramItemView
import io.github.arcm111.dhikra.ui.home.nodeCenter
import io.github.arcm111.dhikra.ui.components.HeadingNode
import io.github.arcm111.dhikra.ui.components.HeadingNodeSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.OutlinedButton

/** Test tag of the day view's list. */
const val DayTimelineTag = "day"

/**
 * The start screen: the day at a glance. The header carries the program switcher, the menu and
 * the coming prayer; below it the day reads like a calendar's daily schedule: a time column on
 * the start side with each prayer's time and a rail running through its period (الفجر until
 * الشروق, …, العشاء until the next الفجر), each prayer a slim band — the period going on in green,
 * the others in blue — the program's sections as compact event blocks in the period their time
 * falls in, and the current time as a line across. The sections with no time of day follow at
 * the bottom, under a divider. Tapping a section opens it in the section view ([onOpenSection]).
 */
@Composable
fun TodayScreen(
    state: UiState,
    actions: HomeActions,
    onOpenSection: (String) -> Unit,
    /** Changes the program: adds or duplicates a section. */
    onEditProgram: ((Program) -> Program) -> Unit = {},
    nowMinutes: Int = rememberMinuteOfDay(state.prayerTimes?.city?.timeZone),
) {
    // Following yesterday's program, the whole of that day is over: every section is behind.
    val minutes = if (state.followingPast) 24 * 60 - 1 else nowMinutes
    // Another program (or another day) is another day view: its scroll position starts afresh.
    key(state.program.id, state.day) { DayView(state, actions, onOpenSection, onEditProgram, minutes, clockMinutes = nowMinutes) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun DayView(
    state: UiState,
    actions: HomeActions,
    onOpenSection: (String) -> Unit,
    onEditProgram: ((Program) -> Program) -> Unit,
    nowMinutes: Int,
    /** The real time of day, for the prayer time going on (the same as [nowMinutes] unless yesterday is followed). */
    clockMinutes: Int = nowMinutes,
) {
    val sections = state.schedule.sections
    var pickingCounter by rememberSaveable { mutableStateOf(false) }
    if (pickingCounter) {
        CounterPickerDialog(
            library = state.library,
            added = state.counters,
            onPick = { entryId ->
                actions.onAddCounter(entryId)
                pickingCounter = false
            },
            onDismiss = { pickingCounter = false },
        )
    }
    val resources = LocalResources.current
    val timeline = remember(sections, state.prayerTimes, nowMinutes) {
        buildDayTimeline(sections, state.prayerTimes, nowMinutes)
    }
    // Today's date, in the prayer city's time zone, under the program's name.
    val zone = state.prayerTimes?.city?.timeZone
    // The program's day: before الفجر still the day before (see ProgramDay), or yesterday's followed.
    val daysBack = remember(zone, state.day, clockMinutes) { daysSince(state.day, zone) }
    val hijriOffset = io.github.arcm111.dhikra.data.HijriDate.offsetDays(androidx.compose.ui.platform.LocalContext.current)
    val dates = remember(zone, state.day, daysBack, hijriOffset) { todayDates(zone, daysBack, hijriOffset) }
    val dateLine = listOf(dates.first, dates.second).filter { it.isNotEmpty() }.joinToString("  ·  ")
    // The progress in detail, over the main view (opened from the progress card).
    var progressOpen by rememberSaveable { mutableStateOf(false) }
    // The main view's tabs, chosen in the bar at the bottom; the counters' panel unfolding from its middle.
    var tab by rememberSaveable { mutableStateOf(MainTab.Program) }
    var countersOpen by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = countersOpen || tab != MainTab.Program) {
        if (countersOpen) countersOpen = false else tab = MainTab.Program
    }
    // The program's tab: the program (to see, or to edit).
    var planEditing by rememberSaveable { mutableStateOf(false) }
    // The program and its library as they were when editing began: put back if it is cancelled.
    var beforeEditing by remember { mutableStateOf<io.github.arcm111.dhikra.data.ProgramBundle?>(null) }
    val startEditing = {
        beforeEditing = state.store.bundle
        planEditing = true
    }
    val programList = rememberLazyListState()
    // Every tab's header the main view's green, a shade darker than the other screens'; the menu in each.
    val headerPalette = LocalDhikraPalette.current
    val headerColors = lerp(headerPalette.headerStart, Color.Black, 0.2f) to lerp(headerPalette.headerEnd, Color.Black, 0.2f)
    // The program followed: changed from the menu, seen on a screen of its own (opened from its card).
    var choosingProgram by rememberSaveable { mutableStateOf(false) }
    var programOpen by rememberSaveable { mutableStateOf(false) }
    val minutesOf: (Program) -> Int = { io.github.arcm111.dhikra.data.ProgramDuration.aboutMinutes(it, state.store.libraryOf(it.id)) }
    if (choosingProgram) {
        io.github.arcm111.dhikra.ui.home.ProgramPickerDialog(
            programs = state.programs,
            active = state.program,
            onSelect = actions.onSelectProgram,
            onCreate = actions.onCreateProgram,
            minutesOf = minutesOf,
            onDismiss = { choosingProgram = false },
        )
    }
    val menu: @Composable () -> Unit = {
        OverflowMenu(actions, editProgram = { tab = MainTab.Program; startEditing() }, changeProgram = { choosingProgram = true })
    }
    // The prayer tab's calendar: its month in the header, its days on the page. Left, it goes back to today.
    val calendar = io.github.arcm111.dhikra.ui.calendar.rememberPrayerCalendar(zone)
    androidx.compose.runtime.LaunchedEffect(tab, calendar) { if (tab != MainTab.Prayer) calendar.reset() }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            when (tab) {
                // The program followed (tap to switch or start another), today's date; the progress.
                MainTab.Program -> DhikraHeader(bottomPadding = 12.dp, colors = headerColors) {
                    TopAppBar(
                        title = {
                            Text(stringResource(R.string.tab_my_program), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                        },
                        actions = { menu() },
                        expandedHeight = 64.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = headerAppBarColors(),
                    )
                    // The day: its date, and today's occasions or the next one (opens the calendar).
                    DateEventsCard(
                        dates = rememberDayDates(zone, daysBack, hijriOffset),
                        events = rememberDayEvents(zone, daysBack),
                        onClick = { tab = MainTab.Prayer },
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    )
                    ProgressCard(
                        timeline = timeline,
                        ordered = timeline.sectionsInOrder(sections),
                        state = state,
                        message = progressMessage(timeline, sections, state),
                        onClick = { progressOpen = true },
                        light = false,
                        onLoadPeriod = actions.onLoadPeriodProgress,
                        withTabs = false,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                // Today's date; the prayer time going on (its countdown); the calendar's month, with the city and the qibla.
                MainTab.Prayer -> DhikraHeader(bottomPadding = 8.dp, colors = headerColors) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(stringResource(R.string.prayer_times), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                                if (dateLine.isNotEmpty()) {
                                    Text(dateLine, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        },
                        actions = { menu() },
                        expandedHeight = 64.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = headerAppBarColors(),
                    )
                    val timetable = state.prayerTimes
                    val headerCard = Modifier.padding(horizontal = 12.dp)
                    if (timetable != null) {
                        val prayerTimeline = remember(timeline, timetable, clockMinutes) {
                            if (clockMinutes == nowMinutes) timeline else buildDayTimeline(emptyList(), timetable, clockMinutes)
                        }
                        PrayerTimeCard(
                            timeline = prayerTimeline,
                            timetable = timetable,
                            city = timetable.city.shownName,
                            nowMinutes = clockMinutes,
                            onClick = actions.onOpenPrayerTimes,
                            inHeader = true,
                            timeZone = timetable.city.timeZone,
                            modifier = headerCard,
                        )
                    } else {
                        ChooseCityCard(onClick = actions.onOpenPrayerTimes, inHeader = true, modifier = headerCard)
                    }
                    io.github.arcm111.dhikra.ui.calendar.MonthHeaderCard(
                        calendar = calendar,
                        color = HeaderGlass,
                        city = timetable?.city?.shownName,
                        onCity = actions.onOpenPrayerTimes,
                        onQibla = actions.onOpenQibla,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
                    )
                }
                // The Quran's and the collections' screens draw the same header themselves.
                MainTab.Quran, MainTab.Collections -> Unit
            }
        },
        bottomBar = {
            MainNavBar(
                selected = tab,
                onSelect = { tab = it; countersOpen = false },
                countersOpen = countersOpen,
                onCounters = { countersOpen = !countersOpen },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
        val side = ((windowWidth - MaxContentWidth) / 2).coerceAtLeast(0.dp)
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection) + side + 8.dp,
            end = padding.calculateEndPadding(layoutDirection) + side + 16.dp,
            top = padding.calculateTopPadding() + 12.dp,
            // Room under the last row for the floating action button.
            bottom = padding.calculateBottomPadding() + 88.dp,
        )
        // Under the bar only (the screens with their own header take the top).
        val underBar = Modifier
            .fillMaxSize()
            .padding(bottom = padding.calculateBottomPadding())
            .consumeWindowInsets(PaddingValues(bottom = padding.calculateBottomPadding()))
        when (tab) {
            // The day at a glance: the prayer going on, the program followed (opens it), and what is due now.
            MainTab.Program -> LazyColumn(
                Modifier.fillMaxSize().consumeWindowInsets(padding),
                state = programList,
                contentPadding = contentPadding.let {
                    PaddingValues(
                        start = it.calculateStartPadding(layoutDirection) + 8.dp,
                        end = it.calculateEndPadding(layoutDirection),
                        top = it.calculateTopPadding(),
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    )
                },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.prayerTimes?.let { timetable ->
                    item(key = "prayer") {
                        val prayerTimeline = remember(timeline, timetable, clockMinutes) {
                            if (clockMinutes == nowMinutes) timeline else buildDayTimeline(emptyList(), timetable, clockMinutes)
                        }
                        PrayerNowCard(
                            timeline = prayerTimeline,
                            timetable = timetable,
                            log = state.prayerLog,
                            today = state.today,
                            nowMinutes = clockMinutes,
                            timeZone = timetable.city.timeZone,
                            onClick = { tab = MainTab.Prayer },
                        )
                    }
                }
                item(key = "program") {
                    ProgramEntryCard(
                        program = state.program,
                        minutes = remember(state.program) { minutesOf(state.program) },
                        onClick = { programOpen = true },
                    )
                }
                // «الآن»: the sections whose time it is, when there are any.
                val period = timeline.periods.getOrNull(timeline.currentIndex)
                val due = period?.let { nowAndNext(sections, it.start, it.end, nowMinutes).now }.orEmpty()
                if (due.isNotEmpty()) {
                    item(key = "now") {
                        NowCard(sections = due, state = state, empty = "", onOpenSection = onOpenSection)
                    }
                }
            }
            MainTab.Prayer -> PrayerTabBody(state, actions, calendar, contentPadding, clockMinutes, Modifier.fillMaxSize().consumeWindowInsets(padding))
            MainTab.Quran -> Box(underBar) {
                io.github.arcm111.dhikra.ui.quran.QuranScreen(
                    state = state,
                    actions = actions,
                    onBack = { tab = MainTab.Program },
                    header = { tabActions, below -> MainTabHeader(stringResource(R.string.quran_title), headerColors, below) { tabActions(); menu() } },
                    onOpenSurah = actions.onOpenQuranAt,
                )
            }
            MainTab.Collections -> Box(underBar) {
                io.github.arcm111.dhikra.ui.hub.HubScreen(
                    state = state,
                    actions = actions,
                    onBack = { tab = MainTab.Program },
                    onOpenHisn = actions.onOpenAdhkar,
                    onOpenGuide = actions.onOpenGuide,
                    onOpenItem = actions.onOpenHubItem,
                    header = { below -> MainTabHeader(stringResource(R.string.tab_collections), headerColors, below) { menu() } },
                )
            }
        }
    }
    // The counters: unfolding from the bar's middle, over a dimmed screen (a tap outside folds them).
    if (countersOpen) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { countersOpen = false },
        )
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = countersOpen,
        enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Bottom) + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Bottom) + androidx.compose.animation.fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, bottom = NAV_BAR_HEIGHT + 12.dp),
    ) {
        Box(Modifier.widthIn(max = 560.dp).heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
            CounterCard(
                entries = state.counters.mapNotNull(state.library::entry),
                state = state,
                onAdd = { pickingCounter = true },
                onOpen = { countersOpen = false; actions.onOpenCounter(it) },
                onRemove = actions.onRemoveCounter,
            )
        }
    }
    // The program followed, on a screen of its own: its sections by prayer time, to open or to edit.
    if (programOpen) {
        ProgramViewScreen(
            state = state,
            actions = actions,
            timeline = timeline,
            onEditProgram = onEditProgram,
            onOpenSection = onOpenSection,
            onEdit = startEditing,
            onBack = { programOpen = false },
        )
    }
    if (progressOpen) {
        ProgressDetailsScreen(
            state = state,
            timeline = timeline,
            ordered = timeline.sectionsInOrder(sections),
            message = progressMessage(timeline, sections, state),
            onLoadPeriod = actions.onLoadPeriodProgress,
            onOpenSection = onOpenSection,
            onBack = { progressOpen = false },
        )
    }
    // The program being edited: over everything, the bar at the bottom too.
    if (planEditing) {
        ProgramEditScreen(
            state = state,
            actions = actions,
            timeline = timeline,
            onEditProgram = onEditProgram,
            onCancel = {
                beforeEditing?.takeIf { it != state.store.bundle }?.let(actions.onRestoreBundle)
                beforeEditing = null
                planEditing = false
            },
            onSave = {
                beforeEditing = null
                planEditing = false
            },
        )
    }
    }
}

/** The main view's tabs, in the bar's order (the counters, a button of their own, in the middle). */
private enum class MainTab(val icon: ImageVector, val label: Int) {
    Program(ProgramIcon, R.string.tab_my_program),
    Prayer(io.github.arcm111.dhikra.ui.components.PrayerIcon, R.string.tab_prayer),
    Quran(io.github.arcm111.dhikra.ui.components.QuranIcon, R.string.tab_quran),
    Collections(LibraryIcon, R.string.tab_collections),
}

/** The bar's own height (over the system's navigation bar), the counters' button rising above it. */
private val NAV_BAR_HEIGHT = 64.dp

/**
 * The main view's bar at the bottom, light (the page's surface): the program and the prayer times,
 * the counters' round button in the middle — as the floating counter, green and gold ringed — then
 * the Quran and the collections; the tab shown lit (green, on a soft green pill).
 */
@Composable
private fun MainNavBar(selected: MainTab, onSelect: (MainTab) -> Unit, countersOpen: Boolean, onCounters: () -> Unit) {
    val palette = LocalDhikraPalette.current
    // The system's navigation bar under it: dark icons on the light bar (light ones on the dark theme's).
    io.github.arcm111.dhikra.ui.components.BarIcons.Ask(
        io.github.arcm111.dhikra.ui.components.BarIcons.navigation,
        dark = MaterialTheme.colorScheme.surface.luminance() > 0.5f,
    )
    Box(Modifier.fillMaxWidth()) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(NAV_BAR_HEIGHT).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavItem(MainTab.Program, selected, onSelect)
                NavItem(MainTab.Prayer, selected, onSelect)
                Spacer(Modifier.width(76.dp))
                NavItem(MainTab.Quran, selected, onSelect)
                NavItem(MainTab.Collections, selected, onSelect)
            }
        }
        // The counters: a round, gold-ringed button standing out of the bar.
        val label = stringResource(R.string.tab_counters)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(62.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                .border(3.dp, MustardLight, CircleShape)
                .clickable(onClickLabel = label, onClick = onCounters),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (countersOpen) Icons.Filled.Close else io.github.arcm111.dhikra.ui.components.BeadsIcon,
                label,
                tint = MustardLight,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun RowScope.NavItem(tab: MainTab, selected: MainTab, onSelect: (MainTab) -> Unit) {
    val on = tab == selected
    Column(
        Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = stringResource(tab.label)) { onSelect(tab) }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val scheme = MaterialTheme.colorScheme
        val tint = if (on) scheme.primary else scheme.onSurfaceVariant
        Box(
            Modifier
                .clip(CircleShape)
                .background(if (on) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 3.dp),
        ) { Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        Text(
            stringResource(tab.label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            maxLines = 1,
        )
    }
}

/** A tab's header: its title on the main view's green, its own buttons and the menu; under them, what the tab puts there. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTabHeader(
    title: String,
    colors: Pair<Color, Color>,
    below: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    DhikraHeader(bottomPadding = if (below != null) 14.dp else 10.dp, colors = colors) {
        TopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Color.White) },
            actions = actions,
            expandedHeight = 64.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = headerAppBarColors(),
        )
        below?.invoke(this)
    }
}

/**
 * The prayer tab's page: the calendar's days (one picked, today at first; its month in the header),
 * that day's prayer times in one row (the next one lit, today), its missed prayers to make up, and
 * what the day holds (its occasions and fasts); the whole calendar a tap away.
 */
@Composable
private fun PrayerTabBody(state: UiState, actions: HomeActions, calendar: io.github.arcm111.dhikra.ui.calendar.PrayerCalendarState, contentPadding: PaddingValues, nowMinutes: Int, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val timetable = state.prayerTimes
    val picked = remember(calendar) { androidx.compose.runtime.derivedStateOf { calendar.selected } }.value
    val prayers = io.github.arcm111.dhikra.ui.calendar.rememberCalendarPrayers(state, actions.onPrayerMadeUp)
    val missed = picked?.let { prayers.missedOn(it.date) }.orEmpty()
    val away = picked?.daysAway ?: 0
    val zone = timetable?.city?.timeZone
    val shownTimes by produceState(timetable, away, timetable, state.prayerSettings) {
        value = when {
            timetable == null -> null
            away == 0 -> timetable
            else -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { io.github.arcm111.dhikra.data.appPrayerTimes(context).timetable(timetable.city.id, dateFrom(zone, away)) }.getOrNull()
            }
        }
    }
    // Not a lazy list: the days stay in place out of sight, for the header's card to turn their month.
    Column(modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        io.github.arcm111.dhikra.ui.calendar.CalendarDays(calendar, prayers)
        shownTimes?.let { times ->
            io.github.arcm111.dhikra.ui.calendar.DayTimesRow(
                timetable = times,
                nextOf = if (away == 0) times.next(nowMinutes).prayer else null,
                missed = missed,
            )
        }
        picked?.let { day ->
            if (missed.isNotEmpty()) {
                // A red day tapped: its prayers to make up come into view, above the bar at the bottom.
                val view = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
                val bar = with(LocalDensity.current) { (contentPadding.calculateBottomPadding() - 76.dp).toPx() }
                androidx.compose.runtime.LaunchedEffect(day.date) {
                    if (!calendar.picked) return@LaunchedEffect
                    androidx.compose.runtime.withFrameNanos { }
                    view.bringIntoView(androidx.compose.ui.geometry.Rect(0f, 0f, size.width.toFloat(), size.height + bar))
                }
                io.github.arcm111.dhikra.ui.calendar.MissedPrayers(
                    missed = missed,
                    onMadeUp = { prayer, made -> actions.onPrayerMadeUp(day.date, prayer, made) },
                    date = day.hijriText,
                    modifier = Modifier.bringIntoViewRequester(view).onSizeChanged { size = it },
                )
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(day.hijriText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    io.github.arcm111.dhikra.ui.calendar.DayDetails(day, dates = false)
                }
            }
        }
        TextButton(onClick = actions.onOpenCalendar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.calendar_title)) }
    }
}

/** [daysAway] days from today where [zone] is ("yyyy-MM-dd"). */
private fun dateFrom(zone: String?, daysAway: Int): String {
    val tz = java.util.TimeZone.getTimeZone(zone ?: java.util.TimeZone.getDefault().id)
    val day = java.util.Calendar.getInstance(tz).apply { add(java.util.Calendar.DAY_OF_YEAR, daysAway) }
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = tz }.format(day.time)
}

/**
 * The favourites, a screen of their own (from the menu): one collection at a time, switched in a
 * bar at the bottom; each opened in the reader; all shared as a Dhikra file.
 */
@Composable
internal fun FavouritesScreen(state: UiState, actions: HomeActions, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()
    Scaffold(
        topBar = { io.github.arcm111.dhikra.ui.components.PageHeader(title = stringResource(R.string.favourites_title), onBack = onBack) },
        containerColor = scheme.background,
    ) { padding ->
        val contentPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection) + 8.dp,
            end = padding.calculateEndPadding(layoutDirection) + 16.dp,
            top = padding.calculateTopPadding() + 12.dp,
            bottom = padding.calculateBottomPadding() + 96.dp,
        )
        Box(Modifier.fillMaxSize()) {
                val library = state.library
                // The favourites of one collection at a time, switched in a bar at the bottom (as the library's).
                fun typeOf(ref: String): ItemType? {
                    val id = ref.substringAfter(':')
                    return if (ref.startsWith("group:")) library.group(id)?.type else library.entry(id)?.type
                }
                val withType = state.favourites.mapNotNull { ref -> typeOf(ref)?.let { ref to it } }
                var favouriteTypeKey by rememberSaveable { mutableStateOf<String?>(null) }
                val favouriteType = favouriteTypeKey?.let(ItemType::fromKey)
                    ?: ItemType.CONTENT.firstOrNull { type -> withType.any { it.second == type } } ?: ItemType.QURAN
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
                    item(key = "favouritesTitle") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TabHeading(
                                title = stringResource(R.string.favourites_title),
                                description = stringResource(R.string.favourites_subtitle),
                                modifier = Modifier.weight(1f).padding(start = 8.dp, top = 4.dp),
                            )
                            // The favourites as a Dhikra file, for another phone to import.
                            if (state.favourites.isNotEmpty()) {
                                IconButton(onClick = actions.onShareFavourites) {
                                    Icon(Icons.Outlined.Share, stringResource(R.string.share_favourites), tint = scheme.primary)
                                }
                            }
                        }
                    }
                    val shown = withType.filter { it.second == favouriteType }.map { it.first }
                    if (shown.isEmpty()) {
                        item(key = "favouritesEmpty") {
                            EmptyNote(
                                if (withType.isEmpty()) stringResource(R.string.favourites_empty)
                                else stringResource(R.string.favourites_empty_in, stringResource(favouriteType.collectionName)),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    items(shown, key = { "favourite/$it" }) { ref ->
                        val id = ref.substringAfter(':')
                        val cardModifier = Modifier.padding(start = 8.dp, bottom = 10.dp).animateItem()
                        val group = if (ref.startsWith("group:")) library.group(id) else null
                        if (group != null) {
                            GroupEntryCard(
                                group = group,
                                library = library,
                                onClick = { actions.onOpenFavourite(ref) },
                                favourite = true,
                                onToggleFavourite = { actions.onToggleFavourite(ref) },
                                modifier = cardModifier,
                            )
                        } else {
                            library.entry(id)?.let { entry ->
                                EntryCard(
                                    entry = entry,
                                    onClick = { actions.onOpenFavourite(ref) },
                                    favourite = true,
                                    onToggleFavourite = { actions.onToggleFavourite(ref) },
                                    modifier = cardModifier,
                                )
                            }
                        }
                    }
                }
                CollectionBar(
                    selected = favouriteType,
                    onSelect = { chosen -> chosen?.let { favouriteTypeKey = it.key } },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = contentPadding.calculateStartPadding(layoutDirection) + 8.dp,
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = padding.calculateBottomPadding() + 12.dp,
                        ),
                )
        }
    }
}


/** The day view's tabs, in order: their icon, and their name for accessibility. */
private enum class DayTab(val icon: ImageVector, val label: Int) {
    Home(HomeIcon, R.string.tab_home),
    /** The program: seen, edited, or as the day's timeline. */
    Calendar(ProgramIcon, R.string.tab_program),
    Favourites(FavouriteIcon, R.string.tab_favourites),
    Library(LibraryIcon, R.string.library),
}

private val MaxContentWidth = 720.dp

/**
 * The sections in the calendar's order — through the day's periods by time, from midnight to
 * midnight, then the ones with no time — so the program's list reads like its schedule.
 */
private fun DayTimeline.sectionsInOrder(all: List<ProgramSection>): List<ProgramSection> {
    val ordered = periods.flatMap { period -> period.entries.filterIsInstance<PeriodEntry.Section>().map { it.section } } + untimed
    val ids = ordered.mapTo(mutableSetOf()) { it.id }
    return ordered.distinctBy { it.id } + all.filterNot { it.id in ids }
}

// ------------------------------------------------------------------------------ Counter and favourites

/** A short explanation where a list is still empty. */
@Composable
private fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp, end = 8.dp),
    )
}

/**
 * The ground of the home tab's dark cards (the progress and the daily counter): the counter
 * screen's night green, its two shades met in one flat colour.
 */
@Composable
private fun homeCardColor(): Color =
    LocalDhikraPalette.current.let { lerp(it.nightStart, it.nightEnd, 0.5f) }

/**
 * The time of the prayer going on: in a pane of glass along the card's start edge, a ring filling
 * with a timer's dial draining as it passes and the time left in its middle — «حتى المغرب» above
 * it and that prayer's hour below, in light orange — then its name and the city, and the day's
 * prayers on a 24-hour line. Opens the prayer times.
 */
@Composable
private fun PrayerTimeCard(
    timeline: DayTimeline,
    /** The day's prayer times (the line shows the next day's once العشاء has come). */
    timetable: PrayerTimetable,
    city: String,
    nowMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** On the header's glass (its pattern already behind it), rather than its own dark green. */
    inHeader: Boolean = false,
    /** The prayer times' city's time zone, for the countdown's seconds. */
    timeZone: String? = null,
) {
    // The prayer times as such (العشاء until the next الفجر), not the day's midnight-to-midnight periods.
    val periods = timeline.prayers
    val index = timeline.prayerIndex
    val period = periods.getOrNull(index) ?: return
    val prayer = period.prayer ?: return
    val next = periods[(index + 1) % periods.size]
    val nextPrayer = next.prayer ?: return
    // The countdown: in minutes (h:mm) while an hour or more is left, then in seconds (m:ss).
    val lastHour = minutesLeft(period.end, nowMinutes) <= 60
    val second = rememberSecondOfDay(timeZone, everySecond = lastHour)
    val secondsLeft = Math.floorMod(period.end * 60 - second, SECONDS_PER_DAY)
    val length = Math.floorMod(period.end - period.start, 24 * 60).let { if (it == 0) 24 * 60 else it } * 60
    val share = (Math.floorMod(second - period.start * 60, SECONDS_PER_DAY).toFloat() / length).coerceIn(0f, 1f)
    val underHour = secondsLeft < 3600
    // The dial: the light gold of the day's line while time is ample, its orange in the last hour.
    val accent = if (underHour) OrangeLight else MustardLight
    // The times on the line: today's, then once العشاء has come, the next day's.
    val fajr = timetable.at(Prayer.FAJR)
    val isha = timetable.at(Prayer.ISHA)
    val night = when {
        isha <= fajr -> NightPhase.None
        nowMinutes >= isha -> NightPhase.Evening
        nowMinutes < fajr -> NightPhase.Dawn
        else -> NightPhase.Day
    }
    val context = LocalContext.current
    val shown by produceState(timetable, timetable, night == NightPhase.Evening) {
        if (night == NightPhase.Evening) {
            value = withContext(Dispatchers.IO) {
                appPrayerTimes(context).timetable(timetable.city.id, nextDate(timetable.city.timeZone))
            } ?: timetable
        } else {
            value = timetable
        }
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (inHeader) HeaderGlass else homeCardColor(),
        contentColor = NightInk,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .height(IntrinsicSize.Min)
                .then(if (inHeader) Modifier else Modifier.starLattice(Color.White.copy(alpha = 0.035f), spacing = 58.dp, starRadius = 15.dp))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(80.dp)
                    .background(HeaderGlass),
                contentAlignment = Alignment.Center,
            ) {
              // The countdown to the next prayer: its name above the ring, its time below.
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    text = stringResource(R.string.prayer_next_after, stringResource(nextPrayer.label)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    TimerRing(elapsed = share, color = accent, modifier = Modifier.fillMaxSize())
                    // The time left: «٧:٣٤» (h:mm), and in the last hour «٤٥:٠٩» (m:ss).
                    val clock = if (underHour) {
                        "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
                    } else {
                        "%d:%02d".format(secondsLeft / 3600, secondsLeft % 3600 / 60)
                    }
                    val spoken = untilDescription(secondsLeft)
                    Text(
                        text = uiDigits(clock),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.semantics { contentDescription = spoken },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatClock(next.start),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                )
              }
            }
            Column(Modifier.weight(1f).padding(start = 22.dp, end = 14.dp, top = 14.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(prayer.label),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    // The city the times are for.
                    Icon(Icons.Outlined.LocationOn, null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = city,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 110.dp),
                    )
                }
                DayStrip(shown, prayer, nextPrayer, nowMinutes, night, accent, Modifier.padding(top = 10.dp))
            }
        }
    }
}

/**
 * A timer's dial, unlike the progress rings that fill: a ring of [TIMER_TICKS] ticks, those of the
 * time still left lit in [color] and going out one by one from the top as [elapsed] (0 to 1) grows,
 * turning the other way round from the progress rings.
 */
@Composable
private fun TimerRing(elapsed: Float, color: Color, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        // The other way round from the progress rings: the time left runs back from the top.
        val direction = if (rtl) 1f else -1f
        val outer = size.minDimension / 2f
        val tick = 3.5.dp.toPx()
        val radius = outer - 2.dp.toPx()
        fun at(share: Float, r: Float): Offset {
            val angle = -PI / 2 + direction * 2 * PI * share
            return Offset(center.x + r * cos(angle).toFloat(), center.y + r * sin(angle).toFloat())
        }
        for (i in 0 until TIMER_TICKS) {
            val share = i / TIMER_TICKS.toFloat()
            drawLine(
                color = if (share >= elapsed) color else Color.White.copy(alpha = 0.14f),
                start = at(share, radius - tick),
                end = at(share, radius),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

private const val SECONDS_PER_DAY = 24 * 3600

/** The time left, read aloud: «٧ س ٣٤ د». */
@Composable
private fun untilDescription(secondsLeft: Int): String {
    val hours = secondsLeft / 3600
    val minutes = secondsLeft % 3600 / 60
    return if (hours > 0) {
        stringResource(R.string.prayer_hours_short, uiDigits(hours)) + " " + stringResource(R.string.prayer_minutes_short, uiDigits(minutes))
    } else {
        stringResource(R.string.prayer_minutes_short, uiDigits(minutes))
    }
}

/** The ticks round [TimerRing]'s dial. */
private const val TIMER_TICKS = 48

/** No city chosen yet: the place of the prayer-time card asks for it (opens the prayer times). */
@Composable
private fun ChooseCityCard(onClick: () -> Unit, modifier: Modifier = Modifier, inHeader: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (inHeader) HeaderGlass else homeCardColor(),
        contentColor = NightInk,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .then(if (inHeader) Modifier else Modifier.starLattice(Color.White.copy(alpha = 0.035f), spacing = 58.dp, starRadius = 15.dp))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.LocationOn, null, tint = MustardLight, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.day_pick_city), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.6f))
        }
    }
}


/** Where the time of day is against the prayer line's night (see [DayStrip]). */
internal enum class NightPhase {
    /** Between الفجر and العشاء: today's times, the night after them squeezed in at the end. */
    Day,
    /** After العشاء, before midnight: the next day's times, now in the squeezed night at the end. */
    Evening,
    /** After midnight, before الفجر: now at the start, the night left before الفجر shrinking to it. */
    Dawn,
    /** العشاء after midnight (far north in summer): the plain 24-hour line. */
    None,
}

/** The share of the prayer line the whole night (العشاء to the next الفجر) takes. */
private const val NIGHT_SHARE = 0.14f

/**
 * Where minute [minutes] of [timetable]'s day, or now ([nowMinutes], at [night]), falls on the
 * prayer line, 0 at its start and 1 at its end: الفجر to العشاء take most of it, the night after
 * them [NIGHT_SHARE] at the end; after midnight, the night still left before الفجر is put before it
 * at the same scale, shrinking to nothing at الفجر (the line zooming in). The plain 24 hours when
 * العشاء comes after midnight.
 */
internal fun prayerLineShare(timetable: PrayerTimetable, minutes: Int, nowMinutes: Int, night: NightPhase, isNow: Boolean = false): Float {
    val fajr = timetable.at(Prayer.FAJR)
    val isha = timetable.at(Prayer.ISHA)
    if (night == NightPhase.None || isha <= fajr) return Math.floorMod(minutes, 24 * 60) / (24f * 60f)
    val day = (isha - fajr).toFloat()
    val nightLength = 24 * 60 - day
    val before = if (night == NightPhase.Dawn) NIGHT_SHARE * (fajr - nowMinutes).coerceAtLeast(0) / nightLength else 0f
    val total = 1f + before
    if (isNow) {
        return when (night) {
            NightPhase.Dawn -> 0f
            NightPhase.Evening -> (1f - NIGHT_SHARE + NIGHT_SHARE * (nowMinutes - isha).coerceAtLeast(0) / nightLength) / total
            else -> (before + (nowMinutes - fajr).coerceIn(0, isha - fajr) / day * (1f - NIGHT_SHARE)) / total
        }
    }
    return (before + (minutes - fajr).coerceIn(0, isha - fajr) / day * (1f - NIGHT_SHARE)) / total
}

/**
 * The day's prayers on a line ([prayerLineShare]: الفجر to العشاء across most of it, the night
 * squeezed in), right to left in Arabic: a mark at each prayer, its letter above and its time below
 * — the one going on ([current]) in gold — the time left until the next prayer lit in [accent], the night
 * fainter, and a gold tick at now. Labels too close to fit side by side take a second row.
 */
@Composable
private fun DayStrip(
    timetable: PrayerTimetable,
    current: Prayer,
    /** The prayer counted down to: the line is lit from now to it, the time left, as the dial. */
    next: Prayer,
    nowMinutes: Int,
    night: NightPhase,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val prayers = Prayer.entries
    val letters = prayers.map { prayerInitial(it) }
    val times = prayers.map { formatClock(timetable.at(it)) }
    // Its width, once laid out (a card sized to its content cannot ask it beforehand).
    var width by remember { mutableFloatStateOf(0f) }
    Box(modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat() }) {
        fun x(share: Float): Float = if (rtl) width * (1 - share) else width * share
        val positions = prayers.map { x(prayerLineShare(timetable, timetable.at(it), nowMinutes, night)) }
        val nowX = x(prayerLineShare(timetable, nowMinutes, nowMinutes, night, isNow = true))
        val letterRows = labelRows(positions, with(density) { 12.dp.toPx() })
        val timeRows = labelRows(positions, with(density) { 40.dp.toPx() })
        val labelStyle = MaterialTheme.typography.labelMedium
        val currentIndex = prayers.indexOf(current)
        Column {
            for (row in 0..(letterRows.maxOrNull() ?: 0)) {
                Box(Modifier.fillMaxWidth().height(18.dp)) {
                    prayers.indices.filter { letterRows[it] == row }.forEach { i ->
                        Text(
                            text = letters[i],
                            style = labelStyle,
                            fontWeight = if (i == currentIndex) FontWeight.Bold else FontWeight.Medium,
                            color = if (i == currentIndex) MustardLight else Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
                            modifier = Modifier.centredAt(positions[i]),
                        )
                    }
                }
            }
            Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                val y = size.height / 2f
                val line = 3.dp.toPx()
                // The day bright, the squeezed night (before الفجر and after العشاء) fainter.
                val fajrX = positions[prayers.indexOf(Prayer.FAJR)]
                val ishaX = positions[prayers.indexOf(Prayer.ISHA)]
                val startX = x(0f)
                val endX = x(1f)
                drawLine(Color.White.copy(alpha = 0.22f), Offset(fajrX, y), Offset(ishaX, y), line, StrokeCap.Round)
                if (night != NightPhase.None) {
                    drawLine(Color.White.copy(alpha = 0.10f), Offset(ishaX, y), Offset(endX, y), line, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.10f), Offset(startX, y), Offset(fajrX, y), line, StrokeCap.Round)
                }
                // The prayer time going on, from its start to now, in a shade of white.
                when (night) {
                    NightPhase.Day, NightPhase.None -> if (positions[currentIndex] != nowX) {
                        drawLine(Color.White.copy(alpha = 0.6f), Offset(positions[currentIndex], y), Offset(nowX, y), line, StrokeCap.Round)
                    }
                    NightPhase.Evening -> drawLine(Color.White.copy(alpha = 0.6f), Offset(ishaX, y), Offset(nowX, y), line, StrokeCap.Round)
                    // After midnight: still Isha's time — from its start round to now, at the line's start.
                    NightPhase.Dawn -> drawLine(Color.White.copy(alpha = 0.6f), Offset(ishaX, y), Offset(endX, y), line, StrokeCap.Round)
                }
                // The time left until the next prayer, from now: what the dial counts down.
                val nextIndex = prayers.indexOf(next)
                val toX = when (night) {
                    // After العشاء the next is the coming الفجر: to the line's end.
                    NightPhase.Evening -> endX
                    NightPhase.None -> if (timetable.at(next) <= nowMinutes) endX else positions[nextIndex]
                    else -> positions[nextIndex]
                }
                drawLine(accent, Offset(nowX, y), Offset(toX, y), line, StrokeCap.Round)
                positions.forEachIndexed { i, px ->
                    drawLine(
                        if (i == currentIndex) MustardLight else Color.White.copy(alpha = 0.65f),
                        Offset(px, y - 4.dp.toPx()),
                        Offset(px, y + 4.dp.toPx()),
                        1.5.dp.toPx(),
                        StrokeCap.Round,
                    )
                }
                drawLine(MustardLight, Offset(nowX, 0f), Offset(nowX, size.height), 2.5.dp.toPx(), StrokeCap.Round)
            }
            for (row in 0..(timeRows.maxOrNull() ?: 0)) {
                Box(Modifier.fillMaxWidth().height(16.dp)) {
                    prayers.indices.filter { timeRows[it] == row }.forEach { i ->
                        Text(
                            text = times[i],
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (i == currentIndex) Color.White else Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            modifier = Modifier.centredAt(positions[i]),
                        )
                    }
                }
            }
        }
    }
}

/** The date after today's (`yyyy-MM-dd`) in [timeZone] (the phone's when null). */
private fun nextDate(timeZone: String?): String {
    val zone = timeZone?.let(java.util.TimeZone::getTimeZone) ?: java.util.TimeZone.getDefault()
    val calendar = java.util.Calendar.getInstance(zone).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { this.timeZone = zone }.format(calendar.time)
}

/** A label centred on [x] (px from the left of its row), kept inside the row. */
private fun Modifier.centredAt(x: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val rowWidth = constraints.maxWidth
    layout(rowWidth, placeable.height) {
        placeable.place((x - placeable.width / 2f).roundToInt().coerceIn(0, (rowWidth - placeable.width).coerceAtLeast(0)), 0)
    }
}

/** A prayer's initial: the first letter of its name after the article («ف» الفجر, «ع» العصر and العشاء). */
@Composable
internal fun prayerInitial(prayer: Prayer): String {
    val name = stringResource(prayer.label)
    return name.removePrefix("ال").ifEmpty { name }.take(1)
}

/**
 * «الآن»: the section(s) of the prayer time going on whose time came last, put forward the same
 * way whatever their kind — on the app's green tint, the ring of their steps round the icon, the
 * title, a word that spurs on («٩ خطوات بانتظارك», «أنجزت ٣ من ٩ · بقي ٦», or «✓ مكتمل») and a
 * clear button into the section. [empty] when there is none.
 */
@Composable
private fun NowCard(
    sections: List<ProgramSection>,
    state: UiState,
    empty: String,
    onOpenSection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val green = scheme.primary
    Surface(
        shape = MaterialTheme.shapes.large,
        color = green.copy(alpha = 0.08f).compositeOver(scheme.surfaceContainerLowest),
        border = BorderStroke(1.5.dp, green.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            if (sections.isEmpty()) {
                Text(
                    text = empty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            sections.forEachIndexed { index, section ->
                if (index > 0) HorizontalDivider(color = green.copy(alpha = 0.25f))
                Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)) {
                    NowSection(section, state, onOpen = { onOpenSection(section.id) })
                }
            }
        }
    }
}

/** A card of the home tab's focus: its [title] with an [icon] in [tone], then its rows. */
@Composable
private fun FocusListCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: Color = MaterialTheme.colorScheme.primary,
    /** Folded to its title at first, opened (and folded again) with a tap on it. */
    collapsible: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable(title.isNotEmpty()) { mutableStateOf(!collapsible) }
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, tone.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(bottom = if (open) 4.dp else 0.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (collapsible) Modifier.clickable { open = !open } else Modifier)
                    // A folding card a little roomier: easier to see, and to tap open.
                    .padding(
                        start = if (collapsible) 18.dp else 16.dp,
                        end = 12.dp,
                        top = if (collapsible) 12.dp else 10.dp,
                        bottom = if (open) 2.dp else if (collapsible) 12.dp else 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = tone, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tone, modifier = Modifier.weight(1f))
                if (collapsible) {
                    Icon(
                        if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        stringResource(if (open) R.string.fold_less else R.string.fold_more),
                        tint = tone,
                    )
                }
            }
            AnimatedVisibility(visible = open) { Column { content() } }
        }
    }
}

/** A section whose time has passed, unfinished: its icon, title, time and steps left, the way in. */
@Composable
private fun UnfinishedRow(section: ProgramSection, state: UiState, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val total = section.trackableItems.size
    val done = state.completedIn(section).coerceAtMost(total)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tone = sectionTone(section)
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { if (total == 0) 0f else done.toFloat() / total },
                modifier = Modifier.fillMaxSize(),
                color = LocalDhikraPalette.current.done,
                trackColor = scheme.onSurface.copy(alpha = 0.08f),
                strokeWidth = 3.dp,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
            Icon(sectionIcon(section.icon), null, tint = tone, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(section.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    section.reminderMinutes?.let(::formatClock),
                    stringResource(R.string.focus_progress, uiDigits(done), uiDigits(total), uiDigits(total - done)),
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
}

/** A section of «الآن», put forward: its steps round its icon, its title and progress, and the way in. */
@Composable
private fun NowSection(section: ProgramSection, state: UiState, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val total = section.trackableItems.size
    val done = state.completedIn(section).coerceAtMost(total)
    val finished = total > 0 && done >= total
    // One look for every section put forward, whatever its kind: the app's green; gold once done.
    val tone = if (finished) palette.done else scheme.primary
    val ink = if (finished) palette.doneText else scheme.primary
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (total == 0) 0f else done.toFloat() / total },
                    modifier = Modifier.fillMaxSize(),
                    // Progress in gold, as everything done.
                    color = palette.done,
                    trackColor = scheme.primary.copy(alpha = 0.14f),
                    strokeWidth = 3.5.dp,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
                // As on the section's tile: its own icon on a pale disc, in the colour of how its time is set.
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(scheme.surfaceContainerLowest.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(sectionIcon(section.icon), null, tint = ink, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(stringResource(R.string.home_now), section.reminderMinutes?.let(::formatClock)).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                )
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (finished) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, null, tint = palette.doneText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.section_finished), style = MaterialTheme.typography.bodySmall, color = palette.doneText)
                    }
                } else if (total > 0) {
                    Text(
                        text = if (done == 0) pluralStringResource(R.plurals.focus_steps_waiting, total, uiDigits(total))
                        else stringResource(R.string.focus_progress, uiDigits(done), uiDigits(total), uiDigits(total - done)),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            // Into the section, to be started there when the user wants; quieter once it is done.
            Spacer(Modifier.width(8.dp))
            val open = stringResource(R.string.focus_open)
            if (finished) {
                androidx.compose.material3.OutlinedIconButton(onClick = onOpen, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, open, Modifier.size(20.dp))
                }
            } else {
                androidx.compose.material3.FilledIconButton(onClick = onOpen, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, open, Modifier.size(20.dp))
                }
            }
        }
    }
}

/** The next section to do: its icon and title as on its tile, its time in its colour, and how long until it. */
@Composable
private fun UpcomingRow(section: ProgramSection, nowMinutes: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val until = section.reminderMinutes?.let { minutesLeft(it, nowMinutes) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tone = sectionTone(section)
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(sectionHeaderColor(section)),
            contentAlignment = Alignment.Center,
        ) { Icon(sectionIcon(section.icon), null, tint = tone, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                section.reminderMinutes?.let {
                    Text(formatClock(it), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tone, maxLines = 1)
                }
                until?.let {
                    Text("  ·  " + untilText(it), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
}

/**
 * The daily counter on the home tab, after the counter screen: on the home cards' flat green with the
 * faint lattice of stars, each dhikr with a small dial — the mint ring filling towards the next
 * target round the green pearl with today's count. A row opens the dhikr's counter.
 */
@Composable
private fun CounterCard(
    entries: List<LibraryEntry>,
    state: UiState,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikraPalette.current
    Surface(shape = MaterialTheme.shapes.large, color = homeCardColor(), modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier
                .starLattice(Color.White.copy(alpha = 0.035f), spacing = 58.dp, starRadius = 15.dp)
        ) {
            // A slim header on a faint glass.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(start = 16.dp, end = 4.dp, top = 6.5.dp, bottom = 6.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.counter_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = NightInk,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 40.dp) {
                    TextButton(
                        onClick = onAdd,
                        colors = ButtonDefaults.textButtonColors(contentColor = MustardLight),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.counter_add))
                    }
                }
            }
            // What the counter is, said while it is empty: its rows show it once in use.
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.counter_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            entries.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 14.dp))
                }
                CounterDialRow(
                    entry = entry,
                    count = state.counterCount(entry.id),
                    onOpen = { onOpen(entry.id) },
                    onRemove = { onRemove(entry.id) },
                )
            }
        }
    }
}

/** One dhikr of the daily counter card: its small dial, its title and today's count. Its menu takes it off. */
@Composable
private fun CounterDialRow(entry: LibraryEntry, count: Int, onOpen: () -> Unit, onRemove: () -> Unit) {
    val target = DailyCounter.target(count)
    var menu by remember { mutableStateOf(false) }
    val description = stringResource(R.string.counter_count_description, entry.title, uiDigits(count), uiDigits(target))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniDial(
            count = count,
            modifier = Modifier.size(56.dp).semantics(mergeDescendants = true) { contentDescription = description },
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = NightInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                // Not counted yet today: how to start; else how far, «٥٠٤ من ١٠٠٠».
                text = if (count == 0) stringResource(R.string.counter_tap_hint)
                else uiDigits(count) + " " + stringResource(R.string.counter_of, uiDigits(target)),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f),
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more), tint = Color.White.copy(alpha = 0.7f))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.counter_remove)) },
                    leadingIcon = { Icon(Icons.Filled.Close, null) },
                    onClick = { menu = false; onRemove() },
                )
            }
        }
    }
}

/**
 * The counter screen's dial in small: the string with its head bead and 33 beads, the round lit in
 * mint (mirrored right to left, see [io.github.arcm111.dhikra.data.Beads]), round the green pearl
 * lit from the upper left, with today's count.
 */
@Composable
private fun MiniDial(count: Int, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val beads = io.github.arcm111.dhikra.data.Beads.MAX
    val litBeads = io.github.arcm111.dhikra.data.Beads.lit(count, beads)
    val round = io.github.arcm111.dhikra.data.Beads.progress(count, beads)
    val digits = uiDigits(count)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val outer = size.minDimension / 2f
            val ring = outer - 3.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.10f), radius = ring, style = Stroke(1.dp.toPx()))
            // The head bead and the round's beads, as on the counter screen.
            run {
                // The head bead is the round's last place: the circle closes on it.
                val positions = beads
                val spacing = (2 * PI * ring / positions).toFloat()
                val bead = (spacing * 0.3f).coerceIn(0.6.dp.toPx(), 1.6.dp.toPx())
                for (i in 0 until positions) {
                    val angle = -PI / 2 + (if (rtl) -1 else 1) * 2 * PI * i / positions
                    if (i == 0) {
                        drawCircle(MustardLight, radius = bead * 1.4f, center = Offset(center.x + ring * cos(angle).toFloat(), center.y + ring * sin(angle).toFloat()))
                        continue
                    }
                    val lit = i <= litBeads
                    drawCircle(
                        color = if (lit) ForestLight else Color.White.copy(alpha = 0.18f),
                        radius = if (lit) bead else bead * 0.78f,
                        center = Offset(center.x + ring * cos(angle).toFloat(), center.y + ring * sin(angle).toFloat()),
                    )
                }
            }
            drawArc(
                color = ForestLight.copy(alpha = 0.9f),
                startAngle = -90f,
                sweepAngle = 360f * round * if (rtl) -1f else 1f,
                useCenter = false,
                topLeft = Offset(center.x - ring, center.y - ring),
                size = Size(ring * 2, ring * 2),
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            val pearl = outer * 0.66f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2F7A57), Color(0xFF0F3524)),
                    center = Offset(center.x - pearl * 0.28f, center.y - pearl * 0.44f),
                    radius = pearl * 1.8f,
                ),
                radius = pearl,
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.04f)),
                    startY = center.y - pearl,
                    endY = center.y + pearl,
                ),
                radius = pearl - 0.5.dp.toPx(),
                style = Stroke(1.dp.toPx()),
            )
        }
        Text(
            text = digits,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontSize = if (digits.length <= 3) 15.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
        )
    }
}

/** A panel header's action: a text button with its icon before ([trailing] false) or after the label. */
private data class HomeAction(val label: String, val icon: ImageVector, val trailing: Boolean = false, val onClick: () -> Unit)

/**
 * A panel of the home tab, like the progress card: white, outlined, its [title] and [subtitle] in
 * a header with an optional [action] at its end, then its rows under a divider. The header is
 * tinted with the panel's [accent] — the colour of what it holds — and its title and action are
 * written in it (deepened on a light theme, to read).
 */
@Composable
private fun HomePanel(
    title: String?,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: HomeAction? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (scheme.surface.luminance() > 0.5f) lerp(accent, Color.Black, 0.22f) else accent
    val headerTint = accent.copy(alpha = 0.09f).compositeOver(scheme.surfaceContainerLowest)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            if (title != null) {
            Row(
                modifier = Modifier.background(headerTint).padding(start = 16.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
                action?.let { (label, icon, trailing, onClick) ->
                    // A compact button, so the header stays a slim bar: 44 dp to touch.
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 44.dp) {
                    TextButton(
                        onClick = onClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = ink),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(44.dp),
                    ) {
                        if (!trailing) {
                            Icon(icon, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(label)
                        if (trailing) {
                            Spacer(Modifier.width(4.dp))
                            Icon(icon, null, Modifier.size(18.dp))
                        }
                    }
                    }
                }
            }
            HorizontalDivider(color = accent.copy(alpha = 0.22f))
            }
            content()
        }
    }
}

/** The line between two rows of a panel, inset from its edges. */
@Composable
private fun PanelDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

/** A panel's note when it has no rows. */
@Composable
private fun PanelNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** Picks a dhikr of the library for the daily counter; the ones already on it are ticked. */
@Composable
private fun CounterPickerDialog(library: Library, added: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val adhkar = library.ofType(ItemType.DHIKR)
    val key = ArabicText.searchKey(query)
    val shown = if (key.isEmpty()) adhkar else adhkar.filter { ArabicText.searchKey(it.title + " " + it.text).contains(key) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.counter_pick)) },
        text = {
            Column {
                if (adhkar.size > 6) {
                    OutlinedTextField(
                        colors = dhikraFieldColors(),
                        shape = FieldShape,
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                if (adhkar.isEmpty()) Text(stringResource(R.string.counter_pick_empty))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(shown, key = { it.id }) { entry ->
                        val isAdded = entry.id in added
                        Surface(
                            onClick = { onPick(entry.id) },
                            enabled = !isAdded,
                            shape = MaterialTheme.shapes.small,
                            color = Color.Transparent,
                        ) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (entry.text != entry.title) {
                                        Text(
                                            text = entry.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isAdded) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ------------------------------------------------------------------------------ Overview

/**
 * A tab's heading (the calendar, the program, the favourites, the library): its title followed by a
 * rule fading out to the end, like a chapter's, with what the tab shows under it.
 */
@Composable
internal fun TabHeading(title: String, description: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rule = scheme.primary.copy(alpha = 0.35f)
    Column(modifier.fillMaxWidth().padding(bottom = 10.dp).semantics(mergeDescendants = true) { heading() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(1.5.dp)
                    .background(Brush.horizontalGradient(if (rtl) listOf(Color.Transparent, rule) else listOf(rule, Color.Transparent)))
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
    }
}

/**
 * Today's progress through the whole program: a ring with the share of steps done, a line saying
 * what is left (or that the day is complete), the steps done, and beside them the sections as a
 * small borderless table — a column per prayer time, headed by its first letter, with a small
 * rounded box for each of its sections, gold once finished. Opens the day. [light]: a card of the
 * page (white, outlined in green, dark text) rather than the dark green header's glass.
 */
@Composable
internal fun ProgressCard(
    timeline: DayTimeline,
    ordered: List<ProgramSection>,
    state: UiState,
    message: String?,
    onClick: () -> Unit,
    light: Boolean,
    modifier: Modifier = Modifier,
    /** The progress over a longer period (from the days' records); the day's is counted here. */
    onLoadPeriod: suspend (ProgressPeriod) -> PeriodProgress? = { null },
    /** The spans to pick (the day's alone without them). */
    withTabs: Boolean = true,
) {
    var periodName by rememberSaveable { mutableStateOf(ProgressPeriod.DAY.name) }
    val period = if (withTabs) ProgressPeriod.valueOf(periodName) else ProgressPeriod.DAY
    val longer by produceState<PeriodProgress?>(null, period, state.progress, state.day, state.program.id) {
        value = if (period == ProgressPeriod.DAY) null else onLoadPeriod(period)
    }
    val withSteps = ordered.filter { it.trackableItems.isNotEmpty() }
    val dayTotal = withSteps.sumOf { it.trackableItems.size }
    val dayDone = withSteps.sumOf { state.completedIn(it).coerceAtMost(it.trackableItems.size) }
    val shownLonger = longer.takeIf { period != ProgressPeriod.DAY }
    val total = shownLonger?.total ?: dayTotal
    val done = shownLonger?.done ?: dayDone
    val fraction = if (total == 0) 0f else done.toFloat() / total
    val scheme = MaterialTheme.colorScheme
    val ink = if (light) scheme.onSurface else Color.White
    val soft = if (light) scheme.onSurfaceVariant else Color.White.copy(alpha = 0.72f)
    // The orange of the ring and the gold of the line, a shade deeper on white.
    val ring = if (light) Orange else OrangeLight
    val highlight = if (light) MustardDeep else MustardLight
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (light) scheme.surfaceContainerLowest else HeaderGlass,
        contentColor = ink,
        border = if (light) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
      Column {
        // The span read: the day, or the week, month or year it is in — one bar along the card's top
        // (in the header, under the card, on its glass).
        if (light && withTabs) {
            PeriodTabs(period, light, onSelect = { periodName = it.name })
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
        }
        Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxSize(),
                    color = ring,
                    trackColor = if (light) scheme.onSurface.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f),
                    strokeWidth = 3.5.dp,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
                Text(
                    text = stringResource(R.string.progress_percent, uiDigits(Math.round(fraction * 100))),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(
                        when (period) {
                            ProgressPeriod.DAY -> R.string.today_progress
                            ProgressPeriod.WEEK -> R.string.week_progress
                            ProgressPeriod.MONTH -> R.string.month_progress
                            ProgressPeriod.YEAR -> R.string.year_progress
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                )
                if (shownLonger != null) {
                    Text(
                        text = stringResource(R.string.progress_days_recorded, uiDigits(shownLonger.days)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = highlight,
                        maxLines = 1,
                    )
                } else if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = highlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.progress_steps, uiDigits(done), uiDigits(total)),
                    style = MaterialTheme.typography.bodySmall,
                    color = soft,
                )
            }
            if (period == ProgressPeriod.DAY) SectionTable(timeline, state, light, Modifier.padding(start = 8.dp))
            else shownLonger?.let { PeriodBars(it.parts, ring, light, Modifier.padding(start = 8.dp)) }
        }
        if (!light && withTabs) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            PeriodTabs(period, light, onSelect = { periodName = it.name })
        }
      }
    }
}

/**
 * The progress card's spans — the day, the week, the month and the year — as one bar across the
 * card's whole width along its top edge, parted by faint lines, the one shown filled in green.
 */
@Composable
private fun PeriodTabs(selected: ProgressPeriod, light: Boolean, onSelect: (ProgressPeriod) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (light) scheme.primary.copy(alpha = 0.05f) else Color.Transparent)
            .padding(if (light) 0.dp else 6.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressPeriod.entries.forEachIndexed { index, period ->
            val on = period == selected
            val label = stringResource(
                when (period) {
                    ProgressPeriod.DAY -> R.string.period_day
                    ProgressPeriod.WEEK -> R.string.period_week
                    ProgressPeriod.MONTH -> R.string.period_month
                    ProgressPeriod.YEAR -> R.string.period_year
                }
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (light) Modifier else Modifier.clip(CircleShape))
                    .background(if (on) (if (light) scheme.primary else Color.White.copy(alpha = 0.18f)) else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onSelect(period) }
                    .padding(vertical = if (light) 9.dp else 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        !light -> if (on) Color.White else Color.White.copy(alpha = 0.7f)
                        on -> scheme.onPrimary
                        else -> scheme.primary
                    },
                    maxLines = 1,
                )
            }
            val nextOn = ProgressPeriod.entries.getOrNull(index + 1) == selected
            if (index < ProgressPeriod.entries.lastIndex) {
                Box(Modifier.width(1.dp).height(18.dp).background(if (on || nextOn) Color.Transparent else if (light) scheme.primary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.12f)))
            }
        }
    }
}

/**
 * A longer span's parts as bars (a day each in a week or a month, a month each in a year), each as
 * tall as its share done, in [color]; a part with no record a faint dot. Right to left in Arabic.
 */
@Composable
private fun PeriodBars(parts: List<Float?>, color: Color, light: Boolean, modifier: Modifier = Modifier) {
    val faint = if (light) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.2f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val width = if (parts.size > 12) 104.dp else (parts.size * 10).dp
    Canvas(modifier.size(width = width, height = 44.dp)) {
        val slot = size.width / parts.size
        val bar = (slot * 0.62f).coerceAtMost(6.dp.toPx())
        parts.forEachIndexed { i, share ->
            val cx = if (rtl) size.width - (i + 0.5f) * slot else (i + 0.5f) * slot
            if (share == null) {
                drawCircle(faint, radius = bar / 2.5f, center = Offset(cx, size.height - bar / 2))
            } else {
                drawLine(faint, Offset(cx, bar / 2), Offset(cx, size.height - bar / 2), bar, StrokeCap.Round)
                val top = size.height - bar / 2 - (size.height - bar) * share.coerceIn(0f, 1f)
                drawLine(color, Offset(cx, top), Offset(cx, size.height - bar / 2), bar, StrokeCap.Round)
            }
        }
    }
}

/**
 * The sections of the day as a borderless table: a column per prayer time, headed by the first
 * letter of its name (العصر and العشاء both «ع»: their order tells them apart), with a small rounded box under
 * it for each of its sections — gold once finished, faint while still to do; the column of the time
 * going on stands out. Sections with no time make a last column. Without prayer times, one row.
 */
@Composable
private fun SectionTable(timeline: DayTimeline, state: UiState, light: Boolean, modifier: Modifier = Modifier) {
    val faint = if (light) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)
    val palette = LocalDhikraPalette.current
    fun finished(section: ProgramSection) = state.completedIn(section) >= section.trackableItems.size
    val all = timeline.periods.flatMap { it.sections } + timeline.untimed
    val withSteps = all.filter { it.trackableItems.isNotEmpty() }
    if (withSteps.isEmpty()) return
    val sectionsLabel = stringResource(
        R.string.progress_sections,
        uiDigits(withSteps.count(::finished)),
        uiDigits(withSteps.size),
    )
    val dot = @Composable { isDone: Boolean ->
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(if (isDone) palette.done else faint)
        )
    }
    val timed = timeline.periods.any { it.prayer != null }
    if (!timed) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            maxItemsInEachRow = 6,
            modifier = modifier.clearAndSetSemantics { contentDescription = sectionsLabel },
        ) { withSteps.forEach { dot(finished(it)) } }
        return
    }
    // The headers: the first letter of the name after its article (العصر and العشاء both «ع»).
    val columns = timeline.periods
    val headers = columns.map { period -> period.prayer?.let { prayerInitial(it) }.orEmpty() }
    val untimed = timeline.untimed.filter { it.trackableItems.isNotEmpty() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = sectionsLabel },
    ) {
        columns.forEachIndexed { index, period ->
            TableColumn(
                header = headers[index],
                current = period.current,
                light = light,
                dots = period.sections.filter { it.trackableItems.isNotEmpty() }.map(::finished),
                dot = dot,
            )
        }
        if (untimed.isNotEmpty()) {
            TableColumn(header = "•", current = false, light = light, dots = untimed.map(::finished), dot = dot)
        }
    }
}

/** The header of the late night's column (midnight to الفجر) in [SectionTable]. */

/** One column of [SectionTable]: its header, and a dot per section under it. */
@Composable
private fun TableColumn(header: String, current: Boolean, light: Boolean, dots: List<Boolean>, dot: @Composable (Boolean) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.widthIn(min = 11.dp),
    ) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
            color = when {
                current -> if (light) MustardDeep else MustardLight
                light -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> Color.White.copy(alpha = 0.6f)
            },
            maxLines = 1,
        )
        dots.forEach { dot(it) }
    }
}

/**
 * The progress card's line: the day done, or how many sections are left — before the next prayer
 * while the period going on still has some, else for the rest of the day.
 */
@Composable
private fun progressMessage(timeline: DayTimeline, sections: List<ProgramSection>, state: UiState): String? {
    fun open(section: ProgramSection) = section.trackableItems.isNotEmpty() && state.completedIn(section) < section.trackableItems.size
    if (sections.none { it.trackableItems.isNotEmpty() }) return null
    val left = sections.count(::open)
    if (left == 0) return stringResource(R.string.progress_all_done)
    val index = timeline.currentIndex
    val nowLeft = timeline.periods.getOrNull(index)?.sections?.count(::open) ?: 0
    val nextPrayer = timeline.periods.getOrNull(index + 1)?.prayer
    return if (nowLeft > 0 && nextPrayer != null) {
        pluralStringResource(R.plurals.progress_left_before, nowLeft, uiDigits(nowLeft), stringResource(nextPrayer.label))
    } else {
        pluralStringResource(R.plurals.progress_left_today, left, uiDigits(left))
    }
}


// ------------------------------------------------------------------------------ Header


/** The gold of the progress card's line on a light card: [MustardLight] would be too pale on white. */
internal val MustardDeep = Color(0xFFA9862C)

/** The translucent white of the header's panels (the next prayer, the tabs). */
internal val HeaderGlass = Color.White.copy(alpha = 0.10f)



/**
 * The day view's tabs as one bar under the next prayer, in the same translucent glass: the icons
 * side by side, parted by faint lines; the selected one a brighter pane of the glass. Only
 * transparency draws it.
 */
@Composable
private fun DayTabBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = HeaderGlass,
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(48.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            DayTab.entries.forEachIndexed { index, tab ->
                if (index > 0) {
                    // No line beside the selected pane: it is set apart by its own glass.
                    val quiet = index == selected || index - 1 == selected
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(Color.White.copy(alpha = if (quiet) 0f else 0.16f))
                    )
                }
                val isSelected = index == selected
                val label = stringResource(tab.label)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = if (isSelected) 0.18f else 0f))
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (isSelected) 1f else 0.62f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * The program edited, over the whole screen: the program — its card, and every
 * prayer time one under the other, its heading over its tiles and a tile to add a section (see
 * [ProgramTab]). Left saved or cancelled (everything put back) from the corner; back keeps the changes.
 */
@Composable
private fun ProgramEditScreen(
    state: UiState,
    actions: HomeActions,
    timeline: DayTimeline,
    onEditProgram: ((Program) -> Program) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onSave)
    // No green header: the status bar's icons dark over the light page (light on the dark theme).
    io.github.arcm111.dhikra.ui.components.DarkStatusBarIcons()
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
            val side = ((windowWidth - MaxContentWidth) / 2).coerceAtLeast(0.dp)
            val layoutDirection = LocalLayoutDirection.current
            Box(Modifier.fillMaxSize().consumeWindowInsets(padding)) {
                ProgramTab(
                    state = state,
                    actions = actions,
                    timeline = timeline,
                    onEditProgram = onEditProgram,
                    listState = rememberLazyListState(),
                    contentPadding = PaddingValues(
                        start = padding.calculateStartPadding(layoutDirection) + side + 8.dp,
                        end = padding.calculateEndPadding(layoutDirection) + side + 16.dp,
                        top = padding.calculateTopPadding() + 12.dp,
                        bottom = padding.calculateBottomPadding(),
                    ),
                    bottomInset = padding.calculateBottomPadding(),
                    readOnly = false,
                )
                SaveCancelButtons(
                    onCancel = onCancel,
                    onSave = onSave,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                )
            }
        }
    }
}

/**
 * The program followed, on a screen of its own: its name on top (the way back beside it), its sections
 * by prayer time as the main view had them, a section opening it, and editing at hand in a corner.
 */
@Composable
private fun ProgramViewScreen(
    state: UiState,
    actions: HomeActions,
    timeline: DayTimeline,
    onEditProgram: ((Program) -> Program) -> Unit,
    onOpenSection: (String) -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                io.github.arcm111.dhikra.ui.components.PageHeader(
                    title = state.program.name.ifBlank { stringResource(R.string.default_program_name) },
                    onBack = onBack,
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
            val side = ((windowWidth - MaxContentWidth) / 2).coerceAtLeast(0.dp)
            val layoutDirection = LocalLayoutDirection.current
            Box(Modifier.fillMaxSize().consumeWindowInsets(padding)) {
                ProgramTab(
                    state = state,
                    actions = actions,
                    timeline = timeline,
                    onEditProgram = onEditProgram,
                    listState = rememberLazyListState(),
                    contentPadding = PaddingValues(
                        start = padding.calculateStartPadding(layoutDirection) + side + 8.dp,
                        end = padding.calculateEndPadding(layoutDirection) + side + 16.dp,
                        top = padding.calculateTopPadding(),
                        bottom = padding.calculateBottomPadding() + 88.dp,
                    ),
                    bottomInset = padding.calculateBottomPadding(),
                    readOnly = true,
                    onOpenSection = onOpenSection,
                )
                MainActionButton(
                    Icons.Outlined.Edit,
                    stringResource(R.string.action_edit_short),
                    onClick = onEdit,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                )
            }
        }
    }
}

/**
 * Editing's way out, floating in the bottom corner as the main action's dark green: one pill split
 * in two, cancel (everything put back) and save.
 */
@Composable
private fun SaveCancelButtons(onCancel: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        shadowElevation = 6.dp,
        modifier = modifier.height(56.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onCancel)
                    .padding(start = 16.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Close, null, tint = scheme.onPrimary.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge, color = scheme.onPrimary.copy(alpha = 0.85f))
            }
            Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 14.dp).background(scheme.onPrimary.copy(alpha = 0.3f)))
            Row(
                Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onSave)
                    .padding(start = 18.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** A screen's main action, floating in the bottom corner (the end side: the left in Arabic). */
@Composable
internal fun MainActionButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(icon, null) },
        text = { Text(label) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier,
    )
}

/** Today's Gregorian date (with the weekday) and Hijri (Umm al-Qura) date, in the app's language, in [timeZone]. */
/** How many days [day] (`yyyy-MM-dd`) is before the date now in [timeZone]: 0 for today. */
private fun daysSince(day: String, timeZone: String?): Int = runCatching {
    val zone = java.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id)
    val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { this.timeZone = zone }
    val today = format.parse(format.format(java.util.Date()))!!.time
    val then = format.parse(day)!!.time
    Math.round((today - then) / (24.0 * 3600_000.0)).toInt().coerceAtLeast(0)
}.getOrDefault(0)

private fun todayDates(timeZone: String?, daysBack: Int = 0, hijriOffset: Int = 0): Pair<String, String> {
    val zone = android.icu.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id)
    val now = java.util.Date(System.currentTimeMillis() - daysBack * 24L * 3600_000L)
    // The Hijri date with the user's adjustment (moon sighting where they live).
    val hijriNow = java.util.Date(now.time + io.github.arcm111.dhikra.data.HijriDate.shift(hijriOffset))
    fun format(style: Int, locale: String) =
        android.icu.text.DateFormat.getDateInstance(style, android.icu.util.ULocale(locale))
            .apply { this.timeZone = zone }
            .format(hijriNow)
    // The weekday, day and month: the year is the Hijri date's.
    fun dayAndMonth(locale: String) =
        android.icu.text.DateFormat.getInstanceForSkeleton("EEEEdMMMM", android.icu.util.ULocale(locale))
            .apply { this.timeZone = zone }
            .format(now)
    return runCatching {
        if (AppLanguage.current == AppLanguage.AR) {
            dayAndMonth("ar@numbers=arab") to
                format(android.icu.text.DateFormat.LONG, "ar@calendar=islamic-umalqura;numbers=arab")
        } else {
            dayAndMonth("en") to
                format(android.icu.text.DateFormat.LONG, "en@calendar=islamic-umalqura")
        }
    }.getOrDefault("" to "")
}

/** Sets the sections with no time of day apart from the day's periods: «طوال اليوم» between two rules. */
@Composable
private fun AllDayDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outlineVariant
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = color)
        Text(
            text = stringResource(R.string.day_all_day),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp).semantics { heading() },
        )
        HorizontalDivider(Modifier.weight(1f), color = color)
    }
}


@Composable
private fun EmptyDay(onEdit: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DhikraLogo(size = 88.dp)
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.empty_program), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.empty_program_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onEdit, shape = CircleShape) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_section))
        }
    }
}


// ---------------------------------------------------------------- The calendar's period cards

/**
 * The first section ahead today still to do ([finished] tells): after the current time in the period going on, else the
 * first of a later period; null when none is left.
 */
private fun DayTimeline.firstAhead(finished: (ProgramSection) -> Boolean): String? {
    val from = currentIndex.coerceAtLeast(0)
    periods.drop(from).forEach { period ->
        val now = period.entries.indexOfFirst { it is PeriodEntry.Now }
        val ahead = if (now >= 0) period.entries.drop(now + 1) else if (period.current) emptyList() else period.entries
        ahead.filterIsInstance<PeriodEntry.Section>().firstOrNull { !finished(it.section) }?.let { return it.section.id }
    }
    return null
}

/** Whether every step of [section] is done today. */
private fun isFinished(section: ProgramSection, state: UiState): Boolean {
    val total = section.trackableItems.size
    return total > 0 && state.completedIn(section) >= total
}

/**
 * A prayer period of the calendar: its header — the prayer, its time and how many of its sections
 * are done — and, open, its sections on a line with the current time across it. The period going
 * on is always open, its header the app's dark green with «الآن»; the others open with a tap.
 */
@Composable
private fun PeriodCard(
    period: DayPeriod,
    state: UiState,
    nowMinutes: Int,
    upNext: String?,
    expanded: Boolean,
    /** Opens or closes the card; null for the period going on, always open. */
    onToggle: (() -> Unit)?,
    onOpenSection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val current = period.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(if (current) 2.dp else 1.dp, scheme.primary.copy(alpha = if (current) 0.85f else 0.3f), shape)
    ) {
        PeriodHeader(period, state, expanded, onToggle)
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(vertical = 6.dp)) {
                if (period.entries.none { it is PeriodEntry.Section }) {
                    Text(
                        stringResource(R.string.cal_no_sections),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                val nowAt = period.entries.indexOfFirst { it is PeriodEntry.Now }
                period.entries.forEachIndexed { index, entry ->
                    val first = index == 0
                    val last = index == period.entries.lastIndex
                    when (entry) {
                        is PeriodEntry.Now -> NowTimelineRow(entry.minutes, first, last)
                        is PeriodEntry.Section -> SectionTimelineRow(
                            section = entry.section,
                            state = state,
                            minutes = entry.minutes,
                            // Before the current time (or in a period over): passed; after it: ahead.
                            ahead = when {
                                nowAt >= 0 -> index > nowAt
                                else -> !period.passed
                            },
                            due = current && nowAt >= 0 && index < nowAt && entry.section.id in dueIds(period, nowMinutes),
                            upNext = entry.section.id == upNext,
                            nowMinutes = nowMinutes,
                            first = first,
                            last = last,
                            onOpen = { onOpenSection(entry.section.id) },
                        )
                    }
                }
            }
        }
    }
}

/** The sections of the period going on whose time has come: the latest started, as on the home card. */
private fun dueIds(period: DayPeriod, nowMinutes: Int): Set<String> =
    nowAndNext(period.sections, period.start, period.end, nowMinutes).now.mapTo(mutableSetOf()) { it.id }

/** A period card's header: the prayer's icon on its box, name and time, how many sections are done. */
@Composable
private fun PeriodHeader(period: DayPeriod, state: UiState, expanded: Boolean, onToggle: (() -> Unit)?) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val current = period.current
    val sections = period.sections
    val finished = sections.count { isFinished(it, state) }
    val allDone = sections.isNotEmpty() && finished == sections.size
    val ink = if (current) Color.White else scheme.onSurface
    val soft = if (current) Color.White.copy(alpha = 0.8f) else scheme.onSurfaceVariant
    val blue = palette.slate.accent
    val toggle = stringResource(if (expanded) R.string.cal_collapse else R.string.cal_expand)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    current -> Modifier.background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    expanded -> Modifier.background(tintedHeader(blue, strength = 0.3f))
                    else -> Modifier
                }
            )
            .then(if (onToggle != null) Modifier.clickable(onClickLabel = toggle, onClick = onToggle) else Modifier)
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (current) Color.White.copy(alpha = 0.16f) else tintedHeader(blue, strength = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(period.prayer?.icon ?: TodayIcon, null, tint = if (current) Color.White else blue, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            period.prayer?.let { stringResource(it.label) } ?: stringResource(R.string.day_schedule),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
        if (period.prayer != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                formatClock(period.start),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = soft,
            )
        }
        if (current) {
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.now),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = GoldInk,
                modifier = Modifier.clip(CircleShape).background(MustardLight).padding(horizontal = 9.dp, vertical = 2.dp),
            )
        } else period.untilPrayer?.let { minutes ->
            Spacer(Modifier.width(8.dp))
            Text(
                untilText(minutes),
                style = MaterialTheme.typography.labelSmall,
                color = blue,
                modifier = Modifier.clip(CircleShape).background(blue.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (sections.isNotEmpty()) {
            Text(
                stringResource(R.string.cal_period_done, uiDigits(finished), uiDigits(sections.size)),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (allDone) FontWeight.SemiBold else null,
                color = when {
                    current -> Color.White.copy(alpha = 0.85f)
                    allDone -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
        if (onToggle != null) {
            val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "periodChevron")
            Icon(
                Icons.Filled.KeyboardArrowDown,
                null,
                tint = soft,
                modifier = Modifier.padding(start = 4.dp).size(22.dp).graphicsLayer { rotationZ = turn },
            )
        }
    }
}

private val CalendarTimeWidth = 50.dp
private val CalendarNodeWidth = 40.dp

/**
 * The line through a period's rows: from the row's top to its middle (unless [first]) and on to its
 * bottom (unless [last]), down the node column.
 */
private fun Modifier.timelineLine(color: Color, first: Boolean, last: Boolean): Modifier = drawBehind {
    val x = size.width / 2f
    val middle = size.height / 2f
    val width = 2.dp.toPx()
    if (!first) drawLine(color, Offset(x, 0f), Offset(x, middle), width)
    if (!last) drawLine(color, Offset(x, middle), Offset(x, size.height), width)
}

/**
 * A section on a period's line: its time, its node — gold with a tick once finished, a gold ring
 * of its steps done while under way, its icon in a ring while to do — its title and where it
 * stands, and a tap to open it; the section whose time has come is on a light gold row with a
 * button to start it or go on with it.
 */
@Composable
private fun SectionTimelineRow(
    section: ProgramSection,
    state: UiState,
    minutes: Int?,
    ahead: Boolean,
    due: Boolean,
    upNext: Boolean,
    nowMinutes: Int,
    first: Boolean,
    last: Boolean,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val total = section.trackableItems.size
    val done = state.completedIn(section)
    val finished = total > 0 && done >= total
    val tone = sectionTone(section)
    val steps = stringResource(R.string.cal_steps, uiDigits(done), uiDigits(total))
    val status = when {
        finished -> stringResource(R.string.section_finished)
        due -> stringResource(R.string.cal_due_now) + "  ·  " + steps
        ahead && minutes != null -> listOfNotNull(
            stringResource(R.string.home_next_tag).takeIf { upNext },
            untilText(Math.floorMod(minutes - nowMinutes, 24 * 60)),
            steps.takeIf { done > 0 },
        ).joinToString("  ·  ")
        total > 0 -> steps
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (due && !finished) palette.done.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(onClick = onOpen)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            minutes?.let(::formatClock).orEmpty(),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = if (finished) scheme.onSurfaceVariant else scheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(CalendarTimeWidth),
        )
        Box(
            Modifier
                .width(CalendarNodeWidth)
                .fillMaxHeight()
                .timelineLine(scheme.outlineVariant, first, last),
            contentAlignment = Alignment.Center,
        ) {
            SectionNode(section, done, total, finished, tone)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
            Text(
                section.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (status.isNotEmpty()) {
                Text(
                    status,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (due || finished) FontWeight.SemiBold else null,
                    color = when {
                        finished || due -> palette.doneText
                        upNext -> palette.slate.accent
                        else -> scheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (due && !finished) {
            Button(
                onClick = onOpen,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Text(
                    stringResource(if (done > 0) R.string.cal_continue else R.string.cal_start),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        } else {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A section's node on the line: gold with a tick once finished, a gold ring of its steps under way, its icon in a ring. */
@Composable
private fun SectionNode(section: ProgramSection, done: Int, total: Int, finished: Boolean, tone: Color) {
    val palette = LocalDhikraPalette.current
    val scheme = MaterialTheme.colorScheme
    val size = 30.dp
    when {
        finished -> Box(
            Modifier.size(size).clip(CircleShape).background(palette.done),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Check, stringResource(R.string.section_finished), tint = GoldInk, modifier = Modifier.size(18.dp)) }
        else -> Box(
            Modifier.size(size).clip(CircleShape).background(scheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center,
        ) {
            if (done > 0 && total > 0) {
                CircularProgressIndicator(
                    progress = { done.toFloat() / total },
                    modifier = Modifier.fillMaxSize(),
                    color = palette.done,
                    trackColor = palette.done.copy(alpha = 0.22f),
                    strokeWidth = 3.dp,
                    gapSize = 0.dp,
                )
            } else {
                Box(Modifier.fillMaxSize().border(1.5.dp, tone.copy(alpha = 0.55f), CircleShape))
            }
            Icon(sectionIcon(section.icon), null, tint = tone, modifier = Modifier.size(15.dp))
        }
    }
}

/** The current time on the period's line: its time, a dot on the line, and a line across with «الآن». */
@Composable
private fun NowTimelineRow(minutes: Int, first: Boolean, last: Boolean) {
    val now = LocalDhikraPalette.current.now
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().height(28.dp).padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatClock(minutes),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = now,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(CalendarTimeWidth),
        )
        Box(
            Modifier.width(CalendarNodeWidth).fillMaxHeight().timelineLine(scheme.outlineVariant, first, last),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(now))
        }
        Spacer(Modifier.width(8.dp))
        HorizontalDivider(thickness = 2.dp, color = now, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.now), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = now)
    }
}

/** The sections with no time, in a card of their own under the day's periods. */
@Composable
private fun AllDayCard(sections: List<ProgramSection>, state: UiState, onOpenSection: (String) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(1.dp, scheme.primary.copy(alpha = 0.3f), shape)
    ) {
        Text(
            stringResource(R.string.day_all_day),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
        )
        sections.forEachIndexed { index, section ->
            SectionTimelineRow(
                section = section,
                state = state,
                minutes = null,
                ahead = false,
                due = false,
                upNext = false,
                nowMinutes = 0,
                first = index == 0,
                last = index == sections.lastIndex,
                onOpen = { onOpenSection(section.id) },
            )
        }
    }
}

// ------------------------------------------------------------------------------ Yesterday

/** Under the header while yesterday's program is followed: says so, with the way back to today. */
@Composable
private fun PastDayBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.large, color = HeaderGlass, contentColor = NightInk, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(TodayIcon, null, tint = MustardLight, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.yesterday_following),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onBack) { Text(stringResource(R.string.back_to_today), color = MustardLight) }
        }
    }
}

/** Yesterday's program left unfinished: how much is left, to take it up again or put aside. */
@Composable
private fun YesterdayCard(left: Int, onContinue: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(TodayIcon, null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.yesterday_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Text(
                stringResource(R.string.yesterday_left, uiDigits(left)),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, end = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.yesterday_dismiss)) }
                TextButton(onClick = onContinue) { Text(stringResource(R.string.yesterday_continue), fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
