package io.github.arcm111.dhikra.ui

import io.github.arcm111.dhikra.data.withPrayerFirst
import io.github.arcm111.dhikra.data.ProgramDay
import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.SectionEdit
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.DailyCounter
import io.github.arcm111.dhikra.data.DefaultProgram
import io.github.arcm111.dhikra.data.Library
import io.github.arcm111.dhikra.data.LibraryBlock
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.data.LibraryGroup
import io.github.arcm111.dhikra.data.PrayerSettings
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerAlert
import io.github.arcm111.dhikra.data.PrayerLog
import io.github.arcm111.dhikra.data.afterPrayerSections
import io.github.arcm111.dhikra.data.prayerTasks
import io.github.arcm111.dhikra.data.prayersDone
import io.github.arcm111.dhikra.data.sharedPrayers
import io.github.arcm111.dhikra.data.Timing
import io.github.arcm111.dhikra.data.timingAt
import io.github.arcm111.dhikra.data.trackedPrayers
import io.github.arcm111.dhikra.data.withPrayerTasks
import io.github.arcm111.dhikra.data.PrayerTimesSource
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramBundle
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramJson
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.ProgramStore
import io.github.arcm111.dhikra.data.QuranDatabase
import io.github.arcm111.dhikra.data.QuranLookup
import io.github.arcm111.dhikra.data.ReminderSound
import io.github.arcm111.dhikra.data.isProgressOf
import io.github.arcm111.dhikra.data.newId
import io.github.arcm111.dhikra.data.ProgramSummary
import io.github.arcm111.dhikra.data.DhikraContent
import io.github.arcm111.dhikra.data.DhikraFile
import io.github.arcm111.dhikra.data.DhikraKind
import io.github.arcm111.dhikra.data.ImportReview
import io.github.arcm111.dhikra.ui.library.collectionName
import io.github.arcm111.dhikra.reminder.InspirationReminders
import io.github.arcm111.dhikra.data.isCompleteIn
import io.github.arcm111.dhikra.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import io.github.arcm111.dhikra.widget.Widgets
import io.github.arcm111.dhikra.data.CounterStore
import io.github.arcm111.dhikra.overlay.CounterOverlayService
import io.github.arcm111.dhikra.data.ReadingSpeeds
import io.github.arcm111.dhikra.data.OverlayFade

data class UiState(
    val loading: Boolean = true,
    /** The program being followed, as stored: content steps only reference library entries. */
    val program: Program = Program(name = ""),
    /** All the user's programs, [program] included; they share the [library]. */
    val programs: List<Program> = emptyList(),
    val library: Library = Library(),
    /** The other programs' own libraries, by program id (each program has its own). */
    val libraries: Map<String, Library> = emptyMap(),
    /** The program as displayed, with every step's library text filled in. */
    val schedule: Program = Program(name = ""),
    /** The day whose program is followed: today, or the day before taken up again ([followingPast]). */
    val day: String = "",
    /** itemId -> repetitions completed on [day]. */
    val progress: Map<String, Int> = emptyMap(),
    /** The real today (`yyyy-MM-dd`), whatever [day] is followed. */
    val today: String = "",
    /** Today's progress while an earlier [day] is followed: the daily counter always counts today. */
    val todayProgress: Map<String, Int> = emptyMap(),
    /** Sections of yesterday's program left unfinished, offered to be taken up again (0: nothing to offer). */
    val yesterdayLeft: Int = 0,
    /** itemId -> learned reading speed in letters per second. */
    val speeds: Map<String, Float> = emptyMap(),
    val defaultSpeed: Float = ProgramRepository.DEFAULT_LETTERS_PER_SECOND,
    val textScale: Float = 1f,
    val selectedSectionId: String? = null,
    /** The section whose time of day it currently is. */
    val nowSectionId: String? = null,
    /** A file read and checked, waiting for the user to confirm its import. */
    val pendingImport: ImportReview? = null,
    /** Today's prayer times in the city the user picked; null until a city is picked. */
    val prayerTimes: PrayerTimetable? = null,
    /** How the prayer times are calculated (method, Asr school, minutes added). */
    val prayerSettings: PrayerSettings = PrayerSettings(),
    /** The sound of the sections' reminders. */
    val sectionSound: ReminderSound = ReminderSound.Default,
    /** The alert of each of the five prayers. */
    val prayerAlerts: Map<Prayer, PrayerAlert> = emptyMap(),
    /** The reminder before a prayer's time ends (its sections unfinished), and its sound. */
    val prayerEndReminder: Boolean = true,
    val prayerEndSound: ReminderSound = ReminderSound.Default,
    /** A section to show in the section view at once (a reminder was tapped); cleared once shown. */
    val openSectionRequest: String? = null,
    /** The floating counter's size, a share of its default. */
    val overlayScale: Float = 1f,
    /** How the floating counter fades while left alone. */
    val overlayFade: OverlayFade = OverlayFade(),
    /** Leaving the app with a counter open floats it over the other apps. */
    val overlayAuto: Boolean = true,
    /** The first launch: no city yet, and the user was not asked for one. */
    val askCity: Boolean = false,
    /** A daily counter to show at once (a widget's counter was tapped); cleared once shown. */
    val openCounterRequest: String? = null,
    /** The adhkar of the daily counter (library entry ids), in the order they were added. */
    val counters: List<String> = emptyList(),
    /** The library texts and groups marked as favourites, see [Favourites]. */
    val favourites: List<String> = emptyList(),
    /** The prayers of each day, to tell the missed ones. */
    val prayerLog: PrayerLog = PrayerLog(),
) {
    /** Whether yesterday's program is being followed again, rather than today's. */
    val followingPast: Boolean get() = today.isNotEmpty() && day.isNotEmpty() && day != today

    /** Today's count of [entryId] on the daily counter (today's, even while yesterday is followed). */
    fun counterCount(entryId: String): Int = (if (followingPast) todayProgress else progress)[DailyCounter.key(entryId)] ?: 0

    /** What is stored: every program with its own library, the one being followed. */
    val store: ProgramStore get() = ProgramStore(programs.ifEmpty { listOf(program) }, program.id, library, libraries)

    /** The programs reading [library]: only the one followed, each program having its own library. */
    val libraryReaders: List<Program> get() = listOf(program)

    /** Repetitions done today; for a group, how many of its texts are done. */
    fun doneCount(item: ProgramItem): Int =
        if (item.isGroup) item.members.count(::isComplete).coerceAtMost(item.target)
        else (progress[item.id] ?: 0).coerceAtMost(item.target)

    fun isComplete(item: ProgramItem): Boolean = item.target > 0 && doneCount(item) >= item.target
    fun speedFor(item: ProgramItem): Float = speeds[item.id] ?: defaultSpeed
    /** The reading speed of the daily counter of [entryId]. */
    fun counterSpeed(entryId: String): Float = speeds[ReadingSpeeds.counterKey(entryId)] ?: defaultSpeed
    fun completedIn(section: ProgramSection): Int = section.trackableItems.count(::isComplete)

    /**
     * Whether anything of [section] was counted on [day]: a repetition, a text of a group, a step
     * marked done (its steps' progress is kept under their ids, a group's texts as "<step id>/…").
     */
    fun hasProgress(section: ProgramSection): Boolean {
        val ids = section.items.mapTo(mutableSetOf()) { it.id }
        return progress.any { (key, count) -> count > 0 && isProgressOf(key, ids) }
    }
}

sealed interface UiEvent {
    data class Message(@StringRes val text: Int) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgramRepository(application)

    /** The bundled Quran text, for the editors that pick Quran passages. */
    val quran: QuranLookup = QuranDatabase.get(application).lookup

    /** Where prayer times come from: a mock timetable until the real source is chosen. */
    val prayerSource: PrayerTimesSource = appPrayerTimes(application)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var saveJob: Job? = null
    private var dirty = false
    private var pendingSectionSelection: String? = null

    init {
        // A count made outside the app's screen (the widget, the floating counter): show it.
        viewModelScope.launch {
            CounterStore.changes.collect { if (it == CounterStore.Source.OUTSIDE) reloadFromStorage() }
        }
        viewModelScope.launch { keepPrayerLog() }
        viewModelScope.launch {
            val today = ProgramDay.today(getApplication())
            val loaded = withContext(Dispatchers.IO) {
                val store = repository.load()
                val timetable = repository.loadPrayerCity()?.let { prayerSource.timetable(it, today) }
                UiState(
                    loading = false,
                    program = store.active,
                    programs = store.programs,
                    library = store.library,
                    libraries = store.libraries,
                    schedule = store.active.resolvedWith(store.library).withPrayerTimes(timetable),
                    day = today,
                    today = today,
                    progress = repository.loadProgress(today),
                    speeds = repository.loadSpeeds(),
                    defaultSpeed = repository.loadDefaultSpeed(),
                    textScale = repository.loadTextScale(),
                    overlayScale = repository.loadOverlayScale(),
                    overlayFade = repository.loadOverlayFade(),
                    overlayAuto = repository.loadOverlayAuto(),
                    prayerTimes = timetable,
                    sectionSound = repository.loadSectionSound(),
                    prayerAlerts = repository.loadPrayerAlerts(),
                    prayerEndReminder = repository.loadPrayerEndReminder(),
                    prayerEndSound = repository.loadPrayerEndSound(),
                    prayerSettings = repository.loadPrayerSettings(),
                    counters = repository.loadCounters(),
                    favourites = repository.loadFavourites(),
                    prayerLog = repository.loadPrayerLog(),
                    // The prayer times follow the city: it is asked for until one is chosen.
                    askCity = repository.loadPrayerCity() == null,
                ).let { it.copy(yesterdayLeft = yesterdayLeft(store, today)) }
            }
            val now = currentSectionByTime(loaded.schedule, loaded.prayerTimes?.at(Prayer.FAJR))
            val selected = pendingSectionSelection?.takeIf { loaded.program.section(it) != null } ?: now
            _state.update {
                loaded.copy(
                    selectedSectionId = selected,
                    nowSectionId = now,
                    pendingImport = it.pendingImport,
                    openSectionRequest = it.openSectionRequest,
                    openCounterRequest = it.openCounterRequest,
                )
            }
            sharePrayers()
            withContext(Dispatchers.IO) {
                ReminderScheduler.scheduleAll(application, loaded.program)
                ReminderScheduler.schedulePrayers(application)
                io.github.arcm111.dhikra.reminder.InspirationReminders.schedule(application)
                // The occasions' eves; the Hijri adjustment read for the screens that show dates.
                io.github.arcm111.dhikra.data.HijriDate.offsetDays(application)
                io.github.arcm111.dhikra.reminder.EventReminders.schedule(application)
            }
        }
    }

    // ---------------------------------------------------------------- Navigation

    fun selectSection(sectionId: String) {
        if (_state.value.loading) pendingSectionSelection = sectionId
        else if (_state.value.selectedSectionId != sectionId) {
            _state.update { it.copy(selectedSectionId = sectionId) }
        }
    }

    /** Selects [sectionId] and asks for the section view to show it (a reminder was tapped). */
    fun openSection(sectionId: String) {
        selectSection(sectionId)
        _state.update { it.copy(openSectionRequest = sectionId) }
    }

    /** Asks for the daily counter of [entryId] to be shown (a widget's counter was tapped). */
    fun openCounter(entryId: String) {
        _state.update { it.copy(openCounterRequest = entryId) }
    }

    /** The counter was opened for [UiState.openCounterRequest]. */
    fun consumeOpenCounter() {
        _state.update { it.copy(openCounterRequest = null) }
    }

    /** The section view was opened for [UiState.openSectionRequest]. */
    fun consumeOpenSection() {
        _state.update { it.copy(openSectionRequest = null) }
    }

    /**
     * Called whenever the app comes back to the foreground (and before each count). Starts the new
     * day's program when its day has begun (at الفجر, see [ProgramDay]) and follows the current
     * time slot ([UiState.nowSectionId]), but never moves the section view by itself: a section
     * coming due while the app is in use does not take the user away from what they are reading.
     *
     * [inUse]: a count is being made, or a section is open. The day turning then does not cut it
     * short: the day just over stays followed (as yesterday's program taken up again, with the way
     * back to today), its progress kept, until the user goes back to today.
     */
    fun refreshDay(inUse: Boolean = false) {
        @Suppress("NAME_SHADOWING") val inUse = inUse || sectionOpen
        val current = _state.value
        if (current.loading) return
        val today = ProgramDay.today(getApplication())
        if (current.followingPast) {
            // The day just over stays only while its section is still being read; out of it, today's.
            if (!inUse || current.today != today) backToToday()
            return
        }
        val newDay = current.day != today
        if (newDay && inUse) {
            // The day ended mid-section: it goes on, followed as the day before.
            val todayProgress = repository.loadProgress(today)
            _state.update { it.copy(today = today, todayProgress = todayProgress, yesterdayLeft = 0) }
            return
        }
        // A new day has its own prayer times, and the sections tied to them move with them.
        val prayerTimes = if (newDay) current.prayerTimes?.let { t -> prayerSource.timetable(t.city.id, today) } else current.prayerTimes
        val schedule = if (newDay) current.program.resolvedWith(current.library).withPrayerTimes(prayerTimes) else current.schedule
        val now = currentSectionByTime(schedule, prayerTimes?.at(Prayer.FAJR))
        if (!newDay && now == current.nowSectionId) return
        _state.update {
            it.copy(
                day = today,
                today = today,
                progress = if (newDay) emptyMap() else it.progress,
                prayerTimes = prayerTimes,
                schedule = schedule,
                nowSectionId = now,
                // The day just over, if left unfinished, can be taken up again.
                yesterdayLeft = if (newDay) unfinishedSections(current.schedule, current.progress) else it.yesterdayLeft,
            )
        }
    }

    /** A section is open (the section view): see [refreshDay]. */
    private var sectionOpen = false

    fun setSectionOpen(open: Boolean) {
        sectionOpen = open
        // Leaving the section that went on past the day's end: on to today's program.
        if (!open) refreshDay()
    }

    // ---------------------------------------------------------------- Yesterday

    /**
     * Takes up yesterday's program again: its sections at yesterday's times, its progress to go on
     * with. The daily counter keeps counting today. Over when [backToToday] is called, or at midnight.
     */
    fun continuePreviousDay() {
        val current = _state.value
        if (current.loading || current.followingPast) return
        val today = ProgramDay.today(getApplication())
        val yesterday = ProgramRepository.dayBefore(today)
        viewModelScope.launch {
            val (progress, timetable) = withContext(Dispatchers.IO) {
                repository.loadProgress(yesterday) to current.prayerTimes?.let { prayerSource.timetable(it.city.id, yesterday) }
            }
            _state.update {
                val schedule = it.program.resolvedWith(it.library).withPrayerTimes(timetable ?: it.prayerTimes)
                it.copy(
                    day = yesterday,
                    today = today,
                    todayProgress = it.progress,
                    progress = progress,
                    prayerTimes = timetable ?: it.prayerTimes,
                    schedule = schedule,
                    yesterdayLeft = 0,
                )
            }
        }
    }

    /** Back to today's program after following yesterday's. */
    fun backToToday() {
        val current = _state.value
        if (!current.followingPast) return
        val today = ProgramDay.today(getApplication())
        viewModelScope.launch {
            val (progress, timetable) = withContext(Dispatchers.IO) {
                repository.loadProgress(today) to current.prayerTimes?.let { prayerSource.timetable(it.city.id, today) }
            }
            _state.update {
                val schedule = it.program.resolvedWith(it.library).withPrayerTimes(timetable)
                it.copy(
                    day = today,
                    today = today,
                    todayProgress = emptyMap(),
                    progress = progress,
                    prayerTimes = timetable,
                    schedule = schedule,
                    nowSectionId = currentSectionByTime(schedule, timetable?.at(Prayer.FAJR)),
                    yesterdayLeft = 0,
                )
            }
        }
    }

    /** The offer to take up yesterday is put aside for today. */
    fun dismissYesterday() {
        _state.update { it.copy(yesterdayLeft = 0) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveYesterdayDismissed(_state.value.today) }
    }

    /**
     * How many of the sections of yesterday's program were left unfinished — 0 when the app was not
     * used yesterday, or the offer was put aside today.
     */
    private fun yesterdayLeft(store: ProgramStore, today: String): Int {
        if (repository.loadYesterdayDismissed() == today) return 0
        val yesterday = ProgramRepository.dayBefore(today)
        val progress = repository.history.loadProgress(yesterday) ?: return 0
        if (progress.keys.none { !it.startsWith("counter/") }) return 0
        return unfinishedSections(store.active.resolvedWith(store.library), progress)
    }

    /** The sections of [schedule] with steps, not all of them done in [progress]. */
    private fun unfinishedSections(schedule: Program, progress: Map<String, Int>): Int =
        if (progress.isEmpty()) 0
        else schedule.sections.count { section ->
            val steps = section.trackableItems
            steps.isNotEmpty() && steps.any { !it.isCompleteIn(progress) }
        }

    // ---------------------------------------------------------------- Progress

    fun increment(item: ProgramItem) = updateProgress { progress ->
        progress[item.id] = ((progress[item.id] ?: 0) + 1).coerceAtMost(item.target)
    }

    /** Takes back the last repetition (e.g. after an accidental tap). */
    fun decrement(item: ProgramItem) = updateProgress { progress ->
        val count = (progress[item.id] ?: 0) - 1
        if (count > 0) progress[item.id] = count else progress.remove(item.id)
    }

    /** Marks a step done (or not); for a group, every one of its texts. */
    fun setComplete(item: ProgramItem, complete: Boolean) = updateProgress { progress ->
        item.trackedParts().forEach { part ->
            if (complete) progress[part.id] = part.target else progress.remove(part.id)
        }
    }

    fun resetItem(item: ProgramItem) = updateProgress { progress ->
        item.trackedParts().forEach { progress.remove(it.id) }
    }

    /** The items whose progress is stored: a group's texts, or the step itself. */
    private fun ProgramItem.trackedParts(): List<ProgramItem> = if (isGroup) members else listOf(this)

    /**
     * Starts the section [sectionId] over for the day followed: every repetition counted, text of a
     * group read and step marked done in it is cleared. The other sections keep their progress.
     */
    fun resetSection(sectionId: String) {
        val stepIds = _state.value.program.section(sectionId)?.items?.mapTo(mutableSetOf()) { it.id } ?: return
        // A group's texts are tracked as "<step id>/<entry id>", a subsection's steps as "<step id>/<its step id>".
        updateProgress { progress -> progress.keys.removeAll { isProgressOf(it, stepIds) } }
    }

    /** Starts today over for the program being followed; the other programs keep their progress. */
    fun resetToday() {
        val stepIds = _state.value.program.sections.flatMapTo(mutableSetOf()) { s -> s.items.map { it.id } }
        // A group's texts are tracked as "<step id>/<entry id>".
        updateProgress { progress -> progress.keys.removeAll { isProgressOf(it, stepIds) } }
    }

    /**
     * Called each time the user taps while the reader effect is running: one repetition has
     * been read in [elapsedMs]. The reading speed is adapted towards the user's real pace and
     * stored, then the counter is incremented.
     */
    fun onRepetitionRead(item: ProgramItem, elapsedMs: Long) {
        learnSpeed(item.id, item.text, elapsedMs)
        increment(item)
    }

    /** As [onRepetitionRead], for the daily counter of [entryId] (its own speed, then +1). */
    fun onCounterRepetitionRead(entryId: String, text: String, elapsedMs: Long) {
        learnSpeed(ReadingSpeeds.counterKey(entryId), text, elapsedMs)
        countDhikr(entryId)
    }

    private fun learnSpeed(key: String, text: String, elapsedMs: Long) {
        val current = _state.value
        val learned = ReadingSpeeds.learn(
            itemSpeed = current.speeds[key] ?: current.defaultSpeed,
            defaultSpeed = current.defaultSpeed,
            letters = ArabicText.totalLetters(text),
            elapsedMs = elapsedMs,
        ) ?: return
        val speeds = current.speeds + (key to learned.item)
        _state.update { it.copy(speeds = speeds, defaultSpeed = learned.default) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSpeeds(speeds)
            repository.saveDefaultSpeed(learned.default)
        }
    }

    // ---------------------------------------------------------------- Missed prayers

    /**
     * Keeps the day's prayers (those the program has as tasks, and those checked off) in the
     * [UiState.prayerLog] as they change, and the days the app was not opened on. Begins with the
     * first day the prayer times are known.
     */
    private suspend fun keepPrayerLog() {
        _state
            .filter { !it.loading && it.day.isNotEmpty() }
            .distinctUntilChanged { a, b ->
                a.day == b.day && a.today == b.today && a.progress == b.progress && a.programs == b.programs && a.schedule == b.schedule && a.prayerTimes == b.prayerTimes
            }
            .conflate()
            .collect { state ->
                withContext(Dispatchers.Default) {
                    val sections = state.schedule.sections
                    val others = state.programs.filterNot { it.id == state.program.id }
                    // A prayer checked off in any of the programs was prayed (they may be switched during the day).
                    fun done(progress: Map<String, Int>) =
                        others.fold(prayersDone(sections, progress)) { done, program -> done + prayersDone(program.sections, progress) }
                    val tracked = trackedPrayers(sections)
                    val begun = state.prayerTimes?.let { state.prayerLog.begun(state.today, it, minutesNow(it.city.timeZone)) } ?: state.prayerLog
                    val missing = begun.unrecorded(state.today).associateWith { done(repository.loadProgress(it)) }
                    val doneToday = done(state.progress)
                    // When a prayer is checked off, into its time: today's now; a day before's, once its time is over.
                    val times = state.prayerTimes
                    val timing: (Prayer) -> Timing? = { prayer ->
                        if (state.day == state.today) times?.timingAt(prayer, minutesNow(times.city.timeZone)) else Timing(1, 1)
                    }
                    updatePrayerLog { log ->
                        // Changed meanwhile: told anew right after (what a prayer's time was set to is not undone).
                        val latest = _state.value
                        if (latest.day != state.day || latest.progress != state.progress) return@updatePrayerLog log
                        val started = if (log.start == null) log.copy(start = begun.start, skipped = begun.skipped) else log
                        missing.entries.fold(started) { kept, (day, done) -> kept.with(day, tracked, done) }
                            .with(state.day, tracked, doneToday, timing)
                    }
                }
            }
    }

    /**
     * The missed [prayer] of [day] made up (قضاء), or not after all. On the day followed its task in
     * the program is checked (or unchecked) with it.
     */
    fun setPrayerMadeUp(day: String, prayer: Prayer, madeUp: Boolean) {
        viewModelScope.launch(Dispatchers.Default) { updatePrayerLog { it.madeUp(day, prayer, madeUp) } }
        val current = _state.value
        if (day != current.day) return
        val tasks = prayerTasks(current.schedule.sections, prayer).map { it.step }
        if (tasks.isNotEmpty()) updateProgress { progress ->
            tasks.forEach { if (madeUp) progress[it.id] = it.target else progress.remove(it.id) }
        }
    }

    /**
     * [prayer] of [day] was prayed at [minutes] (of the day's clock), told afterwards: kept as prayed
     * then, missed no more, and its task in the day's program checked.
     */
    fun setPrayerPrayed(day: String, prayer: Prayer, minutes: Int) {
        val current = _state.value
        val followed = day == current.day
        val tasks = prayerTasks(current.schedule.sections, prayer).map { it.step }
        if (followed && tasks.isNotEmpty()) updateProgress { progress -> tasks.forEach { progress[it.id] = it.target } }
        viewModelScope.launch(Dispatchers.Default) {
            val times = prayerTimesOn(day)
            updatePrayerLog { it.prayed(day, prayer, times?.timingAt(prayer, minutes)) }
            // A day before's record of the program too, if it has one: taken up again, it says the same.
            if (!followed) withContext(Dispatchers.IO) {
                val progress = repository.history.loadProgress(day)
                if (!progress.isNullOrEmpty()) repository.saveProgress(day, progress + tasks.associate { it.id to it.target })
            }
        }
    }

    /** The prayer times of [day] (`yyyy-MM-dd`) in the user's city; null without one. */
    suspend fun prayerTimesOn(day: String): PrayerTimetable? = withContext(Dispatchers.IO) {
        repository.loadPrayerCity()?.let { prayerSource.timetable(it, day) }
    }

    private suspend fun updatePrayerLog(transform: (PrayerLog) -> PrayerLog) = prayerLogLock.withLock {
        val before = _state.value.prayerLog
        val after = transform(before)
        if (after == before) return@withLock
        _state.update { it.copy(prayerLog = after) }
        withContext(Dispatchers.IO) { repository.savePrayerLog(after) }
        // The prayers' timing widget follows.
        Widgets.refresh(getApplication())
    }

    private val prayerLogLock = Mutex()

    /** The time of day in [zone], as minutes after midnight. */
    private fun minutesNow(zone: String?): Int =
        java.util.Calendar.getInstance(zone?.let(java.util.TimeZone::getTimeZone) ?: java.util.TimeZone.getDefault()).let { it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE) }

    // ---------------------------------------------------------------- Daily counter

    /** Adds the dhikr [entryId] to the daily counter (at the end; once). */
    fun addCounter(entryId: String) {
        val counters = _state.value.counters
        if (entryId in counters) return
        saveCounters(counters + entryId)
    }

    /** Takes [entryId] off the daily counter, with today's count. */
    fun removeCounter(entryId: String) {
        if (CounterOverlayService.shownEntryId == entryId) CounterOverlayService.stop(getApplication())
        saveCounters(_state.value.counters - entryId)
        updateCounterProgress { it.remove(DailyCounter.key(entryId)) }
    }

    private fun saveCounters(counters: List<String>) {
        _state.update { it.copy(counters = counters) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCounters(counters) }
        Widgets.refresh(getApplication())
    }

    /** One more on today's count of [entryId]: it has no end, only rising targets. */
    fun countDhikr(entryId: String) = updateCounterProgress { progress ->
        val key = DailyCounter.key(entryId)
        progress[key] = (progress[key] ?: 0) + 1
    }

    fun undoDhikr(entryId: String) = updateCounterProgress { progress ->
        val key = DailyCounter.key(entryId)
        val count = (progress[key] ?: 0) - 1
        if (count > 0) progress[key] = count else progress.remove(key)
    }

    fun resetDhikr(entryId: String) = updateCounterProgress { it.remove(DailyCounter.key(entryId)) }

    // ---------------------------------------------------------------- Favourites

    /** Marks a library text or group ([Favourites.entry] / [Favourites.group]) as a favourite, or not. */
    fun toggleFavourite(ref: String) {
        val favourites = _state.value.favourites.let { if (ref in it) it - ref else it + ref }
        _state.update { it.copy(favourites = favourites) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveFavourites(favourites) }
    }

    private fun updateProgress(block: (MutableMap<String, Int>) -> Unit) {
        refreshDay(inUse = true)
        val current = _state.value
        val changed = current.progress.toMutableMap().also(block)
        // A prayer is the same in every program: checked off (or not) in one, it is in all.
        val sections = current.schedule.sections
        val unchecked = prayersDone(sections, current.progress, strict = true) - prayersDone(sections, changed, strict = true)
        val progress = sharedPrayers(prayerSections(current), changed, unchecked)
        _state.update { it.copy(progress = progress) }
        val summary = ProgramSummary.of(current.program.id, current.schedule, progress)
        viewModelScope.launch(Dispatchers.IO) {
            // What is now done needs no reminder left in the notifications.
            ReminderScheduler.clearDone(getApplication(), current.schedule.sections, progress)
            repository.saveProgress(current.day, progress)
            // The day's record, for the overall progress.
            repository.history.saveSummary(current.day, summary, counterCounts(progress))
            CounterStore.appSaved()
            Widgets.refresh(getApplication())
        }
    }

    /** The sections of every program (resolved), the one followed first: for the prayers they share. */
    private fun prayerSections(state: UiState): List<List<ProgramSection>> {
        val others = state.programs.filterNot { it.id == state.program.id }
        val key = others to state.libraries
        val resolved = otherSections?.takeIf { it.first == key }?.second
            ?: others.map { it.resolvedWith(state.libraries[it.id] ?: Library()).sections }.also { otherSections = key to it }
        return listOf(state.schedule.sections) + resolved
    }

    private var otherSections: Pair<Pair<List<Program>, Map<String, Library>>, List<List<ProgramSection>>>? = null

    /** The prayers checked off in another program (before switching to this one) checked off in this one too. */
    private fun sharePrayers() {
        val current = _state.value
        if (current.loading) return
        if (sharedPrayers(prayerSections(current), current.progress) != current.progress) updateProgress { }
    }

    /**
     * Changes the daily counter's counts: today's, even while yesterday's program is followed
     * (as the widget and the floating counter count).
     */
    private fun updateCounterProgress(block: (MutableMap<String, Int>) -> Unit) {
        refreshDay(inUse = true)
        val current = _state.value
        if (!current.followingPast) return updateProgress(block)
        val progress = current.todayProgress.toMutableMap().also(block)
        _state.update { it.copy(todayProgress = progress) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProgress(current.today, progress)
            CounterStore.appSaved()
            Widgets.refresh(getApplication())
        }
    }

    /**
     * The followed program's progress over [period] (the one holding the program's day): the days'
     * records, today's as counted now.
     */
    suspend fun periodProgress(period: io.github.arcm111.dhikra.data.ProgressPeriod): io.github.arcm111.dhikra.data.PeriodProgress {
        val state = _state.value
        val today = state.day
        val live = ProgramSummary.of(state.program.id, state.schedule, state.progress)
        val weekStart = if (io.github.arcm111.dhikra.ui.AppLanguage.current.isRtl) Calendar.SATURDAY else Calendar.getInstance().firstDayOfWeek
        return withContext(Dispatchers.IO) {
            io.github.arcm111.dhikra.data.periodProgress(period, today, weekStart) { day ->
                if (day == today) live
                else repository.history.loadSummary(day)?.programs?.firstOrNull { it.programId == state.program.id }
            }
        }
    }

    /** The daily counter's counts among [progress] (entry id → count). */
    private fun counterCounts(progress: Map<String, Int>): Map<String, Int> =
        progress.filterKeys { it.startsWith(COUNTER_PREFIX) }.mapKeys { it.key.removePrefix(COUNTER_PREFIX) }

    /**
     * Reads today's progress and counters again from storage: a home-screen widget may have
     * counted while the app was away. Called when the app comes back to the foreground.
     */
    fun reloadFromStorage() {
        if (_state.value.loading) return
        refreshDay()
        val day = _state.value.day
        val today = _state.value.today
        viewModelScope.launch {
            val (progress, counters) = withContext(Dispatchers.IO) { repository.loadProgress(day) to repository.loadCounters() }
            val todayProgress = if (day != today) withContext(Dispatchers.IO) { repository.loadProgress(today) } else emptyMap()
            // The floating counter learns reading speeds too.
            val (speeds, defaultSpeed) = withContext(Dispatchers.IO) { repository.loadSpeeds() to repository.loadDefaultSpeed() }
            _state.update {
                if (it.day == day) {
                    it.copy(progress = progress, todayProgress = todayProgress, counters = counters, speeds = speeds, defaultSpeed = defaultSpeed)
                } else {
                    it
                }
            }
            // Counted outside the app (the floating counter, a widget): what is now done needs no reminder.
            withContext(Dispatchers.IO) { ReminderScheduler.clearDone(getApplication(), _state.value.schedule.sections, progress) }
        }
    }

    // ---------------------------------------------------------------- Preferences

    fun setOverlayFade(fade: OverlayFade) {
        _state.update { it.copy(overlayFade = fade) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveOverlayFade(fade) }
    }

    fun setOverlayAuto(enabled: Boolean) {
        _state.update { it.copy(overlayAuto = enabled) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveOverlayAuto(enabled) }
    }

    fun setOverlayScale(scale: Float) {
        _state.update { it.copy(overlayScale = scale) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveOverlayScale(scale) }
    }

    fun setTextScale(scale: Float) {
        _state.update { it.copy(textScale = scale) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveTextScale(scale) }
    }

    /** The first launch's question is answered with [cityId]: it becomes the user's city. */
    fun chooseFirstCity(cityId: String) {
        setPrayerCity(cityId)
        dismissCityQuestion()
    }

    /** The first launch's question is put off ("later"): it is not asked again. */
    fun dismissCityQuestion() {
        _state.update { it.copy(askCity = false) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCityAsked() }
    }

    /** Shows the prayer times of [cityId] and remembers it as the user's city. */
    fun setPrayerCity(cityId: String) {
        val day = _state.value.day.ifEmpty { ProgramDay.today(getApplication()) }
        viewModelScope.launch {
            // The city is read from the bundled database: off the main thread.
            val timetable = withContext(Dispatchers.IO) { prayerSource.timetable(cityId, day) } ?: return@launch
            withPrayerTimes(timetable)
            withContext(Dispatchers.IO) {
                repository.savePrayerCity(cityId)
                ReminderScheduler.schedulePrayers(getApplication())
                // Sections tied to a prayer follow the new city's times.
                ReminderScheduler.scheduleAll(getApplication(), _state.value.program)
            }
        }
    }

    /** Shows [timetable]'s prayer times, with the sections tied to a prayer at their times. */
    private fun withPrayerTimes(timetable: PrayerTimetable) {
        _state.update {
            val schedule = it.program.resolvedWith(it.library).withPrayerTimes(timetable)
            it.copy(prayerTimes = timetable, schedule = schedule, nowSectionId = currentSectionByTime(schedule, timetable.at(Prayer.FAJR)))
        }
    }

    /** Changes how the prayer times are calculated; the day's times and the alerts follow. */
    fun setPrayerSettings(settings: PrayerSettings) {
        _state.update { it.copy(prayerSettings = settings) }
        val cityId = _state.value.prayerTimes?.city?.id
        val day = _state.value.day.ifEmpty { ProgramDay.today(getApplication()) }
        viewModelScope.launch {
            val timetable = withContext(Dispatchers.IO) {
                repository.savePrayerSettings(settings)
                ReminderScheduler.schedulePrayers(getApplication())
                ReminderScheduler.scheduleAll(getApplication(), _state.value.program)
                cityId?.let { prayerSource.timetable(it, day) }
            }
            if (timetable != null) withPrayerTimes(timetable)
        }
    }

    // ---------------------------------------------------------------- Reminder sounds

    fun setSectionSound(sound: ReminderSound) {
        _state.update { it.copy(sectionSound = sound) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSectionSound(sound)
            ReminderScheduler.removeUnusedChannels(getApplication())
        }
    }

    /** Turns the reminder before a prayer's time ends on or off. */
    fun setPrayerEndReminder(enabled: Boolean) {
        _state.update { it.copy(prayerEndReminder = enabled) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePrayerEndReminder(enabled)
            ReminderScheduler.schedulePrayerEnds(getApplication(), _state.value.program)
        }
    }

    fun setPrayerEndSound(sound: ReminderSound) {
        _state.update { it.copy(prayerEndSound = sound) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePrayerEndSound(sound)
            ReminderScheduler.removeUnusedChannels(getApplication())
        }
    }

    /** Turns a prayer's alert on or off or changes its sound, and reschedules the alerts. */
    fun setPrayerAlert(prayer: Prayer, alert: PrayerAlert) {
        _state.update { it.copy(prayerAlerts = it.prayerAlerts + (prayer to alert)) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePrayerAlert(prayer, alert)
            ReminderScheduler.schedulePrayers(getApplication())
            ReminderScheduler.removeUnusedChannels(getApplication())
        }
    }

    // ---------------------------------------------------------------- Editing

    /** Applies an edit to the program; it is persisted (debounced) and reminders rescheduled. */
    fun editProgram(transform: (Program) -> Program) = edit { it.copy(program = transform(it.program)) }

    /**
     * Saves a section edited in the program tab's popup — the section and the library texts and
     * groups changed with it — all at once.
     */
    fun saveSectionEdit(change: SectionEdit) = edit { bundle ->
        val saved = change.applyTo(bundle)
        // A section newly put after a prayer gets the prayer as a task, if the program has it nowhere yet.
        if (bundle.program.section(change.section.id)?.anchor == change.section.anchor) saved
        else saved.copy(program = saved.program.withPrayerTasks(saved.library) { it.id == change.section.id })
    }

    /** Adds or replaces a template of the followed program, with the library texts its edit changed. */
    fun saveTemplate(change: SectionEdit, forPrayer: Boolean) = edit { bundle ->
        val template = io.github.arcm111.dhikra.data.SectionTemplate(change.section, forPrayer)
        bundle.copy(
            program = bundle.program.upsertTemplate(template.withPrayerFirst()),
            library = change.libraryAfter(bundle.library),
        )
    }

    /** Adds or replaces a library subsection, with the texts and groups written for it. */
    fun saveBlock(block: LibraryBlock, entries: List<LibraryEntry>, groups: List<LibraryGroup>) =
        edit { it.copy(library = it.library.merge(Library(entries, groups, listOf(block)))) }

    /** Deletes a library subsection; the sections and templates that read it keep its steps as their own. */
    fun deleteBlock(blockId: String) = edit { it.withoutBlock(blockId) }

    /** Puts the followed program and its library back as they were ([bundle]): editing cancelled. */
    fun restoreBundle(bundle: io.github.arcm111.dhikra.data.ProgramBundle) = edit { bundle }

    /** Adds or updates an entry of the library collections. */
    fun saveEntry(entry: LibraryEntry) = edit { it.copy(library = it.library.upsert(entry)) }

    /** Deletes a library entry of the followed program, with its steps that read it (it also leaves its groups). */
    fun deleteEntry(entryId: String) = editStore { it.withoutEntry(entryId) }

    /** Adds or updates a group of library texts. */
    fun saveGroup(group: LibraryGroup) = edit { it.copy(library = it.library.upsertGroup(group)) }

    /** Saves [copy], a copy of the group [originalId], right after it in the library. */
    fun saveGroupCopy(copy: LibraryGroup, originalId: String) =
        edit { it.copy(library = it.library.upsertGroup(copy, after = originalId)) }

    /** Deletes a group of the followed program, with its steps that read it; its texts stay in the library. */
    fun deleteGroup(groupId: String) = editStore { it.withoutGroup(groupId) }

    /** Edits the program being followed and the library. */
    private fun edit(transform: (ProgramBundle) -> ProgramBundle) =
        editStore { it.withBundle(transform(it.bundle)) }

    /** Applies an edit; it is persisted (debounced) and the reminders rescheduled. */
    private fun editStore(transform: (ProgramStore) -> ProgramStore) {
        val current = _state.value.store
        commit(transform(current), reselect = false)
    }

    /**
     * Shows [store] and saves it after a short delay. [reselect] opens the section of the current
     * time, for a program that has just been switched to.
     */
    private fun commit(store: ProgramStore, reselect: Boolean) {
        apply(store, reselect)
        dirty = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            persist(store)
        }
    }

    private fun apply(store: ProgramStore, reselect: Boolean = false) {
        val program = store.active
        _state.update { state ->
            val schedule = program.resolvedWith(store.library).withPrayerTimes(state.prayerTimes)
            state.copy(
                program = program,
                programs = store.programs,
                library = store.library,
                libraries = store.libraries,
                schedule = schedule,
                selectedSectionId = if (reselect) currentSectionByTime(schedule, state.prayerTimes?.at(Prayer.FAJR))
                else state.selectedSectionId?.takeIf { program.section(it) != null }
                    ?: program.sections.firstOrNull()?.id,
                nowSectionId = currentSectionByTime(schedule, state.prayerTimes?.at(Prayer.FAJR)),
            )
        }
        // Another program followed, or one more: the prayers already checked off are in it too.
        if (reselect) sharePrayers()
    }

    private suspend fun persist(store: ProgramStore) = withContext(Dispatchers.IO) {
        repository.save(store)
        Widgets.refresh(getApplication())
        dirty = false
        // Only the program being followed has reminders.
        ReminderScheduler.scheduleAll(getApplication(), store.active)
    }

    // ---------------------------------------------------------------- Programs

    /** Switches to the program [programId]: its sections, progress and reminders. */
    fun selectProgram(programId: String) {
        val current = _state.value.store
        if (current.active.id == programId) return
        commit(current.select(programId), reselect = true)
    }

    /**
     * Adds a program named [name] and switches to it: a section after each of the five prayers, with
     * only the prayer in it, and its own copy of the built-in library: its texts can be changed
     * without touching another program's.
     */
    fun createProgram(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val sections = afterPrayerSections(arabic = io.github.arcm111.dhikra.ui.AppLanguage.current.isRtl)
        addPrograms { it.add(Program(name = trimmed, sections = sections), DefaultProgram.library()) }
    }

    /**
     * Adds a copy of the program followed, named [name] — its sections, steps and templates with fresh ids,
     * and a copy of its library — and switches to it.
     */
    fun duplicateProgram(name: String) {
        val copy = _state.value.store.active.duplicate(name)
        commit(_state.value.store.let { it.add(copy, it.library) }, reselect = true)
    }

    /** Deletes the program [programId], unless it is the last one. */
    fun deleteProgram(programId: String) {
        val current = _state.value.store
        commit(current.remove(programId), reselect = current.active.id == programId)
    }

    /**
     * Replaces the program being followed by its built-in version (the starter, for a program of
     * the user's own); the built-in texts are put back into its library, as they came.
     */
    fun restoreDefault() {
        val library = DefaultProgram.library()
        addPrograms { store ->
            val others = store.programs.filterNot { it.id == store.active.id }
            val program = (DefaultProgram.program(store.active.id) ?: DefaultProgram.create())
                .withIdsOutside(others.flatMapTo(mutableSetOf()) { it.ids })
                .copy(id = store.active.id)
            store.add(program, store.library.merge(library))
        }
    }

    /**
     * Adds [bundle]'s program as a new program, with its texts as its own library, and switches to
     * it. Its sections and steps get new ids where they clash with the other programs'.
     */
    private fun importProgram(bundle: ProgramBundle) = addPrograms { store ->
        // Its prayers as tasks, as in every program.
        val program = bundle.program.copy(id = newId()).withIdsOutside(store.ids).withPrayerTasks(bundle.library)
        store.add(program, bundle.library)
    }

    /**
     * Applies [transform], which brings in programs and texts from outside, once their Quran
     * passages (only references) have their text read from the bundled Quran text.
     */
    private fun addPrograms(transform: (ProgramStore) -> ProgramStore) {
        saveJob?.cancel()
        val changed = transform(_state.value.store)
        viewModelScope.launch {
            val withText = withContext(Dispatchers.IO) { repository.withQuranText(changed) }
            _state.update { it.copy(pendingImport = null) }
            commit(withText, reselect = true)
        }
    }

    // ---------------------------------------------------------------- Import / export

    private fun currentBundle() = _state.value.store.bundle

    /** Writes the program followed, as a Dhikra file, to [uri] (a file the user created). */
    fun exportTo(uri: Uri) {
        val bundle = currentBundle()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = DhikraFile.encode(DhikraFile.program(bundle.program, bundle.library))
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?.use { it.write(bytes) }
                        ?: error("No output stream")
                }.isSuccess
            }
            _events.send(UiEvent.Message(if (ok) R.string.export_done else R.string.export_failed))
        }
    }

    /** The program followed as a Dhikra file to share: a content Uri, or null. */
    suspend fun prepareShareFile(): Uri? {
        val bundle = currentBundle()
        return shareFile(DhikraFile.program(bundle.program, bundle.library), exportFileName(bundle.program))
    }

    /** The favourites as a Dhikra file to share, or null (none, or it could not be written). */
    suspend fun prepareFavouritesFile(name: String): Uri? {
        val state = _state.value
        if (state.favourites.isEmpty()) return null
        return shareFile(DhikraFile.items(DhikraKind.FAVOURITES, state.favourites, state.library), fileName(name))
    }

    /** The library's reminders as a Dhikra file to share, or null. */
    suspend fun prepareRemindersFile(name: String): Uri? {
        val ids = _state.value.library.reminders.map { it.id }
        if (ids.isEmpty()) return null
        val refs = ids.map(io.github.arcm111.dhikra.data.Favourites::entry).sorted()
        return shareFile(DhikraFile.items(DhikraKind.REMINDERS, refs, _state.value.library), fileName(name))
    }

    /** A library text or group ([ref]) as a Dhikra file to share, or null. */
    suspend fun prepareItemFile(ref: String): Uri? {
        val library = _state.value.library
        val id = ref.substringAfter(':')
        val title = if (ref.startsWith("group:")) library.group(id)?.title else library.entry(id)?.title
        return shareFile(DhikraFile.items(DhikraKind.ITEMS, listOf(ref), library), fileName(title.orEmpty()))
    }

    /** Several library texts or groups ([refs]) as one Dhikra file to share, or null. */
    suspend fun prepareItemsFile(refs: List<String>): Uri? {
        if (refs.isEmpty()) return null
        val library = _state.value.library
        val first = refs.first().substringAfter(':')
        val type = (library.entry(first)?.type ?: library.group(first)?.type)
        val name = type?.let { getApplication<Application>().localized().getString(it.collectionName) }.orEmpty()
        return shareFile(DhikraFile.items(DhikraKind.ITEMS, refs, library), fileName(name))
    }

    /** Writes [content] to a cache file named [name] and returns a shareable content Uri, or null. */
    private suspend fun shareFile(content: DhikraContent, name: String): Uri? = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        runCatching {
            val dir = File(app.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, name)
            file.writeBytes(DhikraFile.encode(content))
            FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        }.getOrNull()
    }.also { if (it == null) _events.send(UiEvent.Message(R.string.share_failed)) }

    fun exportFileName(program: Program = _state.value.program): String = fileName(program.name)

    private fun fileName(name: String): String {
        val base = name.ifBlank { "dhikra" }.replace(Regex("""[\\/:*?"<>|\s]+"""), "_").take(40)
        return base + DhikraFile.EXTENSION
    }

    /**
     * Reads a Dhikra file (or an earlier version's program file) and checks what it brings against
     * the library; the user then confirms the import ([confirmImport]), conflicts shown.
     */
    fun loadImport(uri: Uri) {
        viewModelScope.launch {
            val review = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().also { require(it.size <= MAX_IMPORT_BYTES) }
                    } ?: error("Unreadable")
                    val content = DhikraFile.decode(bytes)
                    // The Quran passages are only references: their text is read before comparing.
                    val withText = content.copy(bundle = repository.withQuranText(content.bundle))
                    // A program comes with its own library: nothing of the followed program's to compare with.
                    ImportReview.of(withText, if (content.kind == DhikraKind.PROGRAM) Library() else _state.value.library)
                }.getOrNull()
            }
            val empty = review == null || when (review.kind) {
                DhikraKind.PROGRAM -> review.content.bundle.program.sections.isEmpty()
                else -> review.items.isEmpty()
            }
            if (empty) {
                _events.send(UiEvent.Message(R.string.import_failed))
            } else {
                _state.update { it.copy(pendingImport = review) }
            }
        }
    }

    /**
     * Imports the file waiting for confirmation: its new texts and groups, the conflicting ones
     * whose reference is in [takeTheirs] (the others stay as they are here), then what it carries —
     * a new program, favourites, the reminders' texts, or only the texts.
     */
    fun confirmImport(takeTheirs: Set<String>) {
        val review = _state.value.pendingImport ?: return
        // Dismissed right away: a program lands once its Quran texts are read.
        _state.update { it.copy(pendingImport = null) }
        val applied = review.apply(if (review.kind == DhikraKind.PROGRAM) Library() else _state.value.library, takeTheirs)
        val content = applied.content
        when (review.kind) {
            DhikraKind.PROGRAM -> importProgram(content.bundle)
            DhikraKind.FAVOURITES -> {
                editStore { it.copy(library = applied.library) }
                val favourites = _state.value.favourites.let { current -> current + content.refs.filterNot { it in current } }
                _state.update { it.copy(favourites = favourites) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveFavourites(favourites) }
            }
            DhikraKind.REMINDERS -> {
                // The file's texts become reminders of the followed program's library (a copy of
                // one its steps read).
                val ids = content.refs.filter { it.startsWith("entry:") }.mapTo(mutableSetOf()) { it.substringAfter(':') }
                editStore { store ->
                    val withTexts = store.copy(library = applied.library)
                    withTexts.withSeparateReminders(ids).copy(libraries = withTexts.libraries)
                }
                viewModelScope.launch(Dispatchers.IO) { InspirationReminders.schedule(getApplication(), replan = true) }
            }
            DhikraKind.ITEMS -> editStore { it.copy(library = applied.library) }
        }
        val done = when (review.kind) {
            DhikraKind.PROGRAM -> R.string.import_done
            DhikraKind.FAVOURITES -> R.string.import_done_favourites
            DhikraKind.REMINDERS -> R.string.import_done_reminders
            DhikraKind.ITEMS -> R.string.import_done_items
        }
        viewModelScope.launch { _events.send(UiEvent.Message(done)) }
    }

    fun dismissImport() = _state.update { it.copy(pendingImport = null) }

    override fun onCleared() {
        // Flush a debounced edit that has not been written yet.
        if (dirty) runCatching { repository.save(_state.value.store) }
    }

    private companion object {
        const val SAVE_DEBOUNCE_MS = 300L
        val COUNTER_PREFIX = DailyCounter.key("")
        const val MAX_IMPORT_BYTES = 4 * 1024 * 1024

        /**
         * The section whose reminder time most recently passed in the program's day, or its first
         * section before any has come. The day runs from [fajr] (see [ProgramDay]): the hours
         * before it are the end of its night, after midnight; without it, from midnight.
         */
        fun currentSectionByTime(program: Program, fajr: Int? = null): String? {
            fun dayMinutes(minutes: Int) = if (fajr != null && minutes < fajr) minutes + 24 * 60 else minutes
            val now = dayMinutes(Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) })
            val timed = program.sections.filter { it.reminderMinutes != null }
            return timed.filter { dayMinutes(it.reminderMinutes!!) <= now }.maxByOrNull { dayMinutes(it.reminderMinutes!!) }?.id
                ?: timed.minByOrNull { dayMinutes(it.reminderMinutes!!) }?.id
                ?: program.sections.firstOrNull()?.id
        }
    }
}
