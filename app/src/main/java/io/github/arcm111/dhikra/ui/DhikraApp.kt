package io.github.arcm111.dhikra.ui

import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.ProgramJson
import io.github.arcm111.dhikra.data.DhikraFile
import io.github.arcm111.dhikra.reminder.ReminderScheduler
import io.github.arcm111.dhikra.ui.editor.EditorScreen
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.home.HomeScreen
import io.github.arcm111.dhikra.ui.library.CollectionScreen
import io.github.arcm111.dhikra.ui.library.AboutScreen
import io.github.arcm111.dhikra.ui.library.LibraryItemViewer
import io.github.arcm111.dhikra.ui.library.SettingsActions
import io.github.arcm111.dhikra.ui.library.SettingsScreen
import io.github.arcm111.dhikra.ui.prayer.PrayerSettingsScreen
import io.github.arcm111.dhikra.ui.prayer.QiblaScreen
import io.github.arcm111.dhikra.ui.today.TodayScreen
import io.github.arcm111.dhikra.ui.theme.EmphasizedAccelerate
import io.github.arcm111.dhikra.ui.theme.EmphasizedDecelerate
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import kotlinx.coroutines.launch
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.ui.counter.DailyCounterScreen
import io.github.arcm111.dhikra.ui.home.StepReader
import io.github.arcm111.dhikra.ui.prayer.FirstCityDialog

private enum class AppDialog { RestoreDefault, ResetToday, TextSize, NewProgram, DeleteProgram }

/** Screens of the app. Saved as plain strings so the current screen survives recreation. */
private object Route {
    /** The start screen: the day's prayer times and sections. */
    const val TODAY = "today"

    /** The section view: one section's steps, a page per section. */
    const val HOME = "home"
    const val EDITOR = "editor"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val CALENDAR = "calendar"
    const val QURAN = "quran"
    const val ADHKAR = "adhkar"
    const val GUIDE = "guide"
    /** The library hub; a text or group opened from it ("hubitem/" + reference); the Quran at a place ("quranat/" + "sura,page"). */
    const val HUB = "hub"
    const val HUB_ITEM = "hubitem/"
    const val QURAN_AT = "quranat/"
    /** The favourites and the library, screens of their own (from the menu). */
    const val FAVOURITES = "favourites"
    const val LIBRARY = "library"
    /** The qibla compass (from the prayer tab, and the guide). */
    const val QIBLA = "qibla"

    /** A favourite in the step view, read-only (its reference follows). */
    const val FAVOURITE = "favourite/"
    /** The prayer times' settings (the times are on the main view's prayer tab). */
    const val PRAYER = "prayer"
    const val COLLECTION = "collection/"

    /** The daily counter of one dhikr (its library entry id follows). */
    const val COUNTER = "counter/"


    /** The editor on one section only. */
    const val EDITOR_SECTION = "editor-section/"

    /** A library text or group read full screen (its [io.github.arcm111.dhikra.data.Favourites] reference follows). */
    const val ITEM = "item/"

    fun editorSection(sectionId: String) = EDITOR_SECTION + sectionId

    /** Separates the screens of the saved back stack. */
    const val SEPARATOR = "|"

    fun collection(type: ItemType) = COLLECTION + type.key

    /** How deep [route] is, to slide forwards or backwards. */
    fun depth(route: String) = when {
        route == TODAY -> 0
        route == HOME -> 1
        route.startsWith(COLLECTION) -> 3
        else -> 2
    }
}

@Composable
fun DhikraApp(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // The screens back leads through, the shown one last ("today|home|settings"): a plain string,
    // so it survives recreation. Each screen goes back to the one it was opened from.
    var backStack by rememberSaveable { mutableStateOf(Route.TODAY) }
    val route = backStack.substringAfterLast(Route.SEPARATOR)
    val navigate = { to: String -> backStack += Route.SEPARATOR + to }
    val back = { backStack = backStack.substringBeforeLast(Route.SEPARATOR, Route.TODAY) }
    var dialog by rememberSaveable { mutableStateOf<AppDialog?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(resources.getString(event.text))
            }
        }
    }
    // With a section open, a day that ends does not cut it short.
    LaunchedEffect(route) { viewModel.setSectionOpen(route == Route.HOME) }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDay()
        onPauseOrDispose { }
    }

    // Ask for the notification permission once, when the program has reminders.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    val hasReminders = state.program.sections.any { it.reminderMinutes != null }
    LaunchedEffect(hasReminders, state.loading) {
        if (!state.loading && hasReminders && !askedNotifications &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            askedNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(DhikraFile.MIME_TYPE)
    ) { uri -> uri?.let(viewModel::exportTo) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::loadImport) }

    if (state.loading) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    // Sharing a Dhikra file (a program, the favourites, the reminders' texts, a library text).
    val shareFile: (uri: android.net.Uri, subject: String) -> Unit = { uri, subject ->
        val send = Intent(Intent.ACTION_SEND)
            .setType(DhikraFile.MIME_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(subject, uri)
        context.startActivity(Intent.createChooser(send, resources.getString(R.string.action_share)))
    }
    // Sharing the program followed: from the settings, and from the program tab.
    val shareProgram: () -> Unit = {
        scope.launch { viewModel.prepareShareFile()?.let { shareFile(it, state.program.name) } }
    }
    val shareFavourites: () -> Unit = {
        scope.launch {
            val name = resources.getString(R.string.favourites_title)
            viewModel.prepareFavouritesFile(name)?.let { shareFile(it, name) }
        }
    }
    val shareReminders: () -> Unit = {
        scope.launch {
            val name = resources.getString(R.string.inspiration_settings)
            viewModel.prepareRemindersFile(name)?.let { shareFile(it, name) }
        }
    }
    val shareItem: (String) -> Unit = { ref ->
        scope.launch { viewModel.prepareItemFile(ref)?.let { shareFile(it, resources.getString(R.string.app_name)) } }
    }
    val homeActions = HomeActions(
        onSelectSection = viewModel::selectSection,
        onSelectProgram = viewModel::selectProgram,
        onCreateProgram = { dialog = AppDialog.NewProgram },
        onEdit = { navigate(Route.EDITOR) },
        onOpenCollection = { navigate(Route.collection(it)) },
        onOpenSettings = { navigate(Route.SETTINGS) },
        onOpenAbout = { navigate(Route.ABOUT) },
        onTextSize = { dialog = AppDialog.TextSize },
        onResetToday = { dialog = AppDialog.ResetToday },
        onIncrement = viewModel::increment,
        onDecrement = viewModel::decrement,
        onRepetitionRead = viewModel::onRepetitionRead,
        onSetComplete = viewModel::setComplete,
        onResetItem = viewModel::resetItem,
        onResetSection = viewModel::resetSection,
        onOpenPrayerSettings = { navigate(Route.PRAYER) },
        onSelectCity = viewModel::setPrayerCity,
        onEditSection = { sectionId -> navigate(Route.editorSection(sectionId)) },
        onOpenCounter = { entryId -> navigate(Route.COUNTER + entryId) },
        onAddCounter = viewModel::addCounter,
        onRemoveCounter = viewModel::removeCounter,
        // A favourite opens alone in the step view, only to read (nothing to check off).
        onOpenFavourite = { ref -> navigate(Route.FAVOURITE + ref) },
        onToggleFavourite = viewModel::toggleFavourite,
        onEditProgram = viewModel::editProgram,
        onSaveEntry = viewModel::saveEntry,
        onSaveGroup = viewModel::saveGroup,
        onDeleteEntry = viewModel::deleteEntry,
        onDeleteGroup = viewModel::deleteGroup,
        onSaveGroupCopy = viewModel::saveGroupCopy,
        onSaveSectionEdit = viewModel::saveSectionEdit,
        onSaveTemplate = viewModel::saveTemplate,
        onSaveBlock = viewModel::saveBlock,
        onDeleteBlock = viewModel::deleteBlock,
        onRestoreBundle = viewModel::restoreBundle,
        onDuplicateProgram = { viewModel.duplicateProgram(resources.getString(R.string.section_copy, state.program.name)) },
        onShareProgram = shareProgram,
        onExportProgram = { exportLauncher.launch(viewModel.exportFileName()) },
        onDeleteProgram = if (state.programs.size > 1) ({ dialog = AppDialog.DeleteProgram }) else null,
        onShareFavourites = shareFavourites,
        onOpenItem = { ref -> navigate(Route.ITEM + ref) },
        onShareItems = { refs ->
            scope.launch { viewModel.prepareItemsFile(refs)?.let { shareFile(it, resources.getString(R.string.app_name)) } }
        },
        onContinueYesterday = viewModel::continuePreviousDay,
        onBackToToday = viewModel::backToToday,
        onDismissYesterday = viewModel::dismissYesterday,
        onLoadPeriodProgress = viewModel::periodProgress,
        onPrayerMadeUp = viewModel::setPrayerMadeUp,
        onOpenCalendar = { navigate(Route.CALENDAR) },
        onOpenQuran = { navigate(Route.QURAN) },
        onOpenAdhkar = { navigate(Route.ADHKAR) },
        onOpenGuide = { navigate(Route.GUIDE) },
        onOpenHub = { navigate(Route.HUB) },
        onOpenHubItem = { ref -> navigate(Route.HUB_ITEM + ref) },
        onOpenQuranAt = { place -> navigate(Route.QURAN_AT + "${place.sura},${place.page}") },
        onOpenFavourites = { navigate(Route.FAVOURITES) },
        onOpenLibrary = { navigate(Route.LIBRARY) },
        onOpenQibla = { navigate(Route.QIBLA) },
    )
    val settingsActions = SettingsActions(
        onTextSize = { dialog = AppDialog.TextSize },
        onShare = shareProgram,
        onExport = { exportLauncher.launch(viewModel.exportFileName()) },
        onImport = {
            // Dhikra files (often typed as plain binary by file managers), and earlier versions' JSON files.
            importLauncher.launch(arrayOf(DhikraFile.MIME_TYPE, "application/octet-stream", ProgramJson.MIME_TYPE, "text/plain"))
        },
        onResetToday = { dialog = AppDialog.ResetToday },
        onRestoreDefault = { dialog = AppDialog.RestoreDefault },
    )

    BackHandler(enabled = route != Route.TODAY) { back() }
    // Keeps each screen's scroll positions while the other one is shown.
    val screenStates = rememberSaveableStateHolder()
    // A section was tapped on the day view, or in a reminder: show it in the section view, with
    // the day view to go back to. The section view starts afresh on it, unless it is the one shown.
    LaunchedEffect(state.openSectionRequest) {
        if (state.openSectionRequest == null) return@LaunchedEffect
        if (route != Route.HOME) screenStates.removeState(Route.HOME)
        backStack = Route.TODAY + Route.SEPARATOR + Route.HOME
        viewModel.consumeOpenSection()
    }
    // The first launch: ask for the user's city, which the prayer times and the schedule follow.
    if (state.askCity && !state.loading) {
        FirstCityDialog(
            source = viewModel.prayerSource,
            onPick = viewModel::chooseFirstCity,
        )
    }
    // A widget's counter was tapped: show that counter, with the day view to go back to.
    LaunchedEffect(state.openCounterRequest) {
        val entryId = state.openCounterRequest ?: return@LaunchedEffect
        backStack = Route.TODAY + Route.SEPARATOR + Route.COUNTER + entryId
        viewModel.consumeOpenCounter()
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            // Material shared-axis X: going forward slides toward the end side (left in RTL).
            val forward = Route.depth(targetState) >= Route.depth(initialState)
            val direction = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
            (slideInHorizontally(tween(420, easing = EmphasizedDecelerate)) { direction * it / 5 } +
                fadeIn(tween(220, delayMillis = 90))) togetherWith
                (slideOutHorizontally(tween(300, easing = EmphasizedAccelerate)) { -direction * it / 5 } +
                    fadeOut(tween(120)))
        },
        label = "screen",
    ) { current ->
        screenStates.SaveableStateProvider(current) {
            when {
                current == Route.EDITOR -> EditorScreen(
                    program = state.program,
                    library = state.library,
                    onBack = back,
                    onEdit = viewModel::editProgram,
                    onSaveEntry = viewModel::saveEntry,
                    onSaveGroup = viewModel::saveGroup,
                    onDelete = if (state.programs.size > 1) ({ dialog = AppDialog.DeleteProgram }) else null,
                    prayerTimes = state.prayerTimes,
                )
                current == Route.SETTINGS -> SettingsScreen(
                    onBack = back,
                    actions = settingsActions,
                    sectionSound = state.sectionSound,
                    onSectionSound = viewModel::setSectionSound,
                    overlayScale = state.overlayScale,
                    onOverlayScale = viewModel::setOverlayScale,
                    overlayFade = state.overlayFade,
                    onOverlayFade = viewModel::setOverlayFade,
                    overlayAuto = state.overlayAuto,
                    onOverlayAuto = viewModel::setOverlayAuto,
                    onShareReminders = shareReminders,
                    reminderCount = state.library.reminders.size,
                    onOpenPrayerSettings = { navigate(Route.PRAYER) },
                )
                current == Route.ABOUT -> AboutScreen(onBack = back)
                current == Route.QURAN -> io.github.arcm111.dhikra.ui.quran.QuranScreen(state = state, actions = homeActions, onBack = back)
                current == Route.ADHKAR -> io.github.arcm111.dhikra.ui.hisn.AdhkarScreen(state = state, actions = homeActions, onBack = back)
                current == Route.GUIDE -> io.github.arcm111.dhikra.ui.guide.GuideScreen(state = state, actions = homeActions, onBack = back)
                current == Route.HUB -> io.github.arcm111.dhikra.ui.hub.HubScreen(
                    state = state,
                    actions = homeActions,
                    onBack = back,
                    onOpenHisn = { navigate(Route.ADHKAR) },
                    onOpenGuide = { navigate(Route.GUIDE) },
                    onOpenItem = { ref -> navigate(Route.HUB_ITEM + ref) },
                )
                current == Route.FAVOURITES -> io.github.arcm111.dhikra.ui.today.FavouritesScreen(state = state, actions = homeActions, onBack = back)
                current == Route.LIBRARY -> androidx.compose.material3.Scaffold(
                    topBar = { io.github.arcm111.dhikra.ui.components.PageHeader(title = stringResource(R.string.library), onBack = back) },
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
                ) { padding ->
                    io.github.arcm111.dhikra.ui.library.LibraryTab(
                        library = state.library,
                        programs = state.libraryReaders,
                        favourites = state.favourites,
                        onSave = viewModel::saveEntry,
                        onDelete = viewModel::deleteEntry,
                        onSaveGroup = viewModel::saveGroup,
                        onDeleteGroup = viewModel::deleteGroup,
                        onSaveGroupCopy = viewModel::saveGroupCopy,
                        onToggleFavourite = viewModel::toggleFavourite,
                        listState = androidx.compose.foundation.lazy.rememberLazyListState(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 8.dp, end = 16.dp, top = padding.calculateTopPadding() + 12.dp, bottom = 24.dp),
                        bottomInset = padding.calculateBottomPadding(),
                        onOpenItem = { ref -> navigate(Route.ITEM + ref) },
                        onShareItems = homeActions.onShareItems,
                    )
                }
                current.startsWith(Route.QURAN_AT) -> {
                    val place = current.removePrefix(Route.QURAN_AT).split(',').mapNotNull { it.toIntOrNull() }
                        .takeIf { it.size == 2 }?.let { io.github.arcm111.dhikra.data.QuranPlace(it[0], it[1]) }
                    io.github.arcm111.dhikra.ui.quran.QuranScreen(state = state, actions = homeActions, onBack = back, openAt = place)
                }
                current.startsWith(Route.HUB_ITEM) -> {
                    val ref = current.removePrefix(Route.HUB_ITEM)
                    LibraryItemViewer(
                        ref = ref,
                        library = state.library,
                        favourites = state.favourites,
                        onToggleFavourite = viewModel::toggleFavourite,
                        programs = state.libraryReaders,
                        onSaveEntry = viewModel::saveEntry,
                        onDeleteEntry = viewModel::deleteEntry,
                        onSaveGroup = viewModel::saveGroup,
                        onDeleteGroup = viewModel::deleteGroup,
                        onShareFile = { shareItem(it) },
                        onDismiss = back,
                        textScale = state.textScale,
                        lockOriginals = true,
                    )
                }
                current == Route.CALENDAR -> io.github.arcm111.dhikra.ui.calendar.CalendarScreen(
                    onBack = back,
                    timeZone = state.prayerTimes?.city?.timeZone,
                    prayers = io.github.arcm111.dhikra.ui.calendar.rememberCalendarPrayers(state, viewModel::setPrayerMadeUp),
                )
                current == Route.QIBLA -> QiblaScreen(
                    city = state.prayerTimes?.city,
                    source = viewModel.prayerSource,
                    onSelectCity = viewModel::setPrayerCity,
                    onBack = back,
                )
                current == Route.PRAYER -> PrayerSettingsScreen(
                    city = state.prayerTimes?.city,
                    source = viewModel.prayerSource,
                    onSelectCity = viewModel::setPrayerCity,
                    onBack = back,
                    alerts = state.prayerAlerts,
                    onAlertChange = viewModel::setPrayerAlert,
                    settings = state.prayerSettings,
                    onSettingsChange = viewModel::setPrayerSettings,
                    prayerEnd = state.prayerEndReminder,
                    onPrayerEnd = viewModel::setPrayerEndReminder,
                    prayerEndSound = state.prayerEndSound,
                    onPrayerEndSound = viewModel::setPrayerEndSound,
                )
                current.startsWith(Route.COLLECTION) -> CollectionScreen(
                    type = ItemType.fromKey(current.removePrefix(Route.COLLECTION)),
                    library = state.library,
                    programs = state.libraryReaders,
                    onBack = back,
                    onSave = viewModel::saveEntry,
                    onDelete = viewModel::deleteEntry,
                    onSaveGroup = viewModel::saveGroup,
                    onDeleteGroup = viewModel::deleteGroup,
                    onSaveGroupCopy = viewModel::saveGroupCopy,
                    favourites = state.favourites,
                    onToggleFavourite = viewModel::toggleFavourite,
                    onOpenItem = { ref -> navigate(Route.ITEM + ref) },
                )
                current == Route.TODAY -> TodayScreen(
                    state = state,
                    actions = homeActions,
                    onOpenSection = viewModel::openSection,
                    onEditProgram = viewModel::editProgram,
                )
                current.startsWith(Route.EDITOR_SECTION) -> EditorScreen(
                    program = state.program,
                    library = state.library,
                    onBack = back,
                    onEdit = viewModel::editProgram,
                    onSaveEntry = viewModel::saveEntry,
                    onSaveGroup = viewModel::saveGroup,
                    sectionId = current.removePrefix(Route.EDITOR_SECTION),
                    prayerTimes = state.prayerTimes,
                )
                current.startsWith(Route.COUNTER) -> {
                    val entry = state.library.entry(current.removePrefix(Route.COUNTER))
                    if (entry == null) {
                        LaunchedEffect(Unit) { back() }
                    } else {
                        DailyCounterScreen(
                            entry = entry,
                            count = state.counterCount(entry.id),
                            textScale = state.textScale,
                            lettersPerSecond = state.counterSpeed(entry.id),
                            onCount = { viewModel.countDhikr(entry.id) },
                            onRepetitionRead = { elapsed -> viewModel.onCounterRepetitionRead(entry.id, entry.text, elapsed) },
                            onUndo = { viewModel.undoDhikr(entry.id) },
                            onReset = { viewModel.resetDhikr(entry.id) },
                            onClose = back,
                        )
                    }
                }
                current.startsWith(Route.ITEM) -> {
                    val ref = current.removePrefix(Route.ITEM)
                    LibraryItemViewer(
                        ref = ref,
                        library = state.library,
                        favourites = state.favourites,
                        onToggleFavourite = viewModel::toggleFavourite,
                        programs = state.libraryReaders,
                        onSaveEntry = viewModel::saveEntry,
                        onDeleteEntry = viewModel::deleteEntry,
                        onSaveGroup = viewModel::saveGroup,
                        onDeleteGroup = viewModel::deleteGroup,
                        onShareFile = { shareItem(it) },
                        onDismiss = back,
                        textScale = state.textScale,
                    )
                }
                current.startsWith(Route.FAVOURITE) -> {
                    val ref = current.removePrefix(Route.FAVOURITE)
                    val title = stringResource(R.string.favourites_title)
                    val section = remember(ref, state.library, title) { Favourites.section(listOf(ref), state.library, title) }
                    StepReader(
                        section = section,
                        startId = Favourites.STEP_PREFIX + ref,
                        state = state,
                        actions = homeActions,
                        onClose = { back() },
                        readOnly = true,
                    )
                }
                else -> HomeScreen(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    actions = homeActions,
                    onBack = back,
                )
            }
        }
    }

    // A Dhikra file opened: what it brings, conflicts shown, before anything is imported.
    state.pendingImport?.let { review ->
        ImportReviewDialog(
            review = review,
            onImport = viewModel::confirmImport,
            onDismiss = viewModel::dismissImport,
        )
    }

    when (dialog) {
        AppDialog.RestoreDefault -> ConfirmDialog(
            title = stringResource(R.string.action_restore_default),
            message = stringResource(R.string.restore_message),
            confirm = stringResource(R.string.confirm),
            onConfirm = { viewModel.restoreDefault(); dialog = null },
            onDismiss = { dialog = null },
        )
        AppDialog.ResetToday -> ConfirmDialog(
            title = stringResource(R.string.action_reset_today),
            message = stringResource(R.string.reset_today_message),
            confirm = stringResource(R.string.confirm),
            onConfirm = { viewModel.resetToday(); dialog = null },
            onDismiss = { dialog = null },
        )
        AppDialog.TextSize -> TextSizeDialog(
            initial = state.textScale,
            onConfirm = { viewModel.setTextScale(it); dialog = null },
            onDismiss = { dialog = null },
        )
        AppDialog.NewProgram -> NewProgramDialog(
            onCreate = { name -> viewModel.createProgram(name); dialog = null },
            onDismiss = { dialog = null },
        )
        AppDialog.DeleteProgram -> ConfirmDialog(
            title = stringResource(R.string.delete_program),
            message = stringResource(
                R.string.delete_program_message,
                state.program.name.ifBlank { stringResource(R.string.default_program_name) },
            ),
            confirm = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deleteProgram(state.program.id)
                dialog = null
                backStack = Route.TODAY
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TextSizeDialog(initial: Float, onConfirm: (Float) -> Unit, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_text_size)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.text_size_sample),
                    style = ReadingStyles.dua(scale),
                    color = LocalDhikraPalette.current.dua.ink,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.8f..1.6f, steps = 7)
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(scale) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks for the name of a new, empty program. */
@Composable
private fun NewProgramDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val create = { if (name.isNotBlank()) onCreate(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_program)) },
        text = {
            OutlinedTextField(
                colors = dhikraFieldColors(),
                shape = FieldShape,
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.program_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { create() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = create, enabled = name.isNotBlank()) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
    LaunchedEffect(Unit) { focus.requestFocus() }
}
