package io.github.arcm111.dhikra.data

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.core.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persists the user's programs and the library they share (as a JSON file, see
 * [ProgramJson.encodeStore]), today's progress and the user's learned reading speeds. The Quran
 * passages of the library are stored as references and get their text from [quran]. All methods
 * perform blocking I/O: call them off the main thread.
 */
class ProgramRepository(
    context: Context,
    private val quran: QuranSource = QuranDatabase.get(context),
) {

    private val appContext = context.applicationContext
    private val storeFile = AtomicFile(File(appContext.filesDir, STORE_FILE))
    /** The single program file of the versions before several programs; read once, then kept as is. */
    private val legacyFile = AtomicFile(File(appContext.filesDir, LEGACY_PROGRAM_FILE))
    private val prayerLogFile = AtomicFile(File(appContext.filesDir, PRAYER_LOG_FILE))
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Every day's progress and summary, kept for the overall progress and to take a day up again. */
    val history = ProgressHistory(appContext)

    /** The stored programs and library (or the defaults), with the text of the Quran passages. */
    fun load(): ProgramStore = withQuranText(loadStored())

    /** The stored programs and library without the Quran passages' text: enough for titles (the widgets). */
    fun loadWithoutQuranText(): ProgramStore = loadStored()

    /** [store] with the text of its libraries' Quran passages filled in. */
    fun withQuranText(store: ProgramStore): ProgramStore =
        store.mapLibraries { _, library -> library.withQuranText(quran) }

    /** [bundle] with the text of its library's Quran passages filled in. */
    fun withQuranText(bundle: ProgramBundle): ProgramBundle =
        bundle.copy(library = bundle.library.withQuranText(quran))

    /** One at a time: the screens, the widgets and the reminders load at once as the app starts, and a load may save too. */
    private fun loadStored(): ProgramStore = synchronized(storeLock) { withPrayerTasks(withHisnProgram(loadPrograms())) }

    private fun loadPrograms(): ProgramStore {
        val stored = runCatching { readStored() }
            .onFailure {
                Log.w(TAG, "Unable to read the programs, falling back to the defaults", it)
                backUp(storeFile, "programs-unreadable.json")
            }
            .getOrNull()
            ?.let(::withSeparateReminders)
        val seededVersion = prefs.getInt(KEY_DEFAULTS_VERSION, 0)
        if (stored != null && seededVersion >= DefaultProgram.VERSION) return stored
        // Seeded from older defaults (or never seeded): the built-in programs are replaced by (or
        // joined by) the current ones. The previous file is kept aside, never read again by the app.
        if (stored != null) backUp(storeFile, "programs-backup-v$seededVersion.json")
        return seedDefaults(stored)
    }

    /** The stored programs; the single program of older versions becomes the first one. */
    private fun readStored(): ProgramStore? {
        if (storeFile.baseFile.exists()) {
            val json = storeFile.readFully().decodeToString()
            val store = ProgramJson.decodeStore(json)
            if (!ProgramJson.hasSharedLibrary(json)) return store
            // One library shared by all the programs, before each had its own: every program
            // keeps a copy of it, but the built-in ones get their texts back as they came (an edit
            // made through the user's own program changed them too). The file is kept aside.
            backUp(storeFile, "programs-shared-library.json")
            return store.withBuiltInTexts(DefaultProgram.store()).also(::save)
        }
        if (!legacyFile.baseFile.exists()) return null
        // Its ids are kept, so today's progress and the learned reading speeds carry over.
        val bundle = ProgramJson.decode(legacyFile.readFully().decodeToString())
        val program = bundle.program.copy(id = DefaultProgram.PROGRAM_ID)
        return ProgramStore(listOf(program), program.id, bundle.library).also(::save)
    }

    /**
     * Adds the current built-in programs (replacing older versions) and their texts to [stored],
     * keeping the user's own programs and the one being followed; or, the first time, starts with
     * the built-in programs alone, following the starter. Today's progress starts over.
     */
    private fun seedDefaults(stored: ProgramStore?): ProgramStore {
        val defaults = DefaultProgram.store()
        val store = stored?.withDefaults(defaults) ?: defaults
        save(store)
        prefs.edit {
            putInt(KEY_DEFAULTS_VERSION, DefaultProgram.VERSION)
            // The built-in reminders come as the library's own.
            putBoolean(KEY_REMINDERS_SEPARATE, true)
            remove(KEY_PROGRESS_DAY)
            remove(KEY_PROGRESS)
        }
        return store
    }

    /**
     * Once: the texts picked for the random reminders (a list of ids, before the reminders had
     * their own place in the library) made the library's reminders — see
     * [ProgramStore.withSeparateReminders]. The file before is kept aside.
     */
    private fun withSeparateReminders(store: ProgramStore): ProgramStore {
        if (prefs.getBoolean(KEY_REMINDERS_SEPARATE, false)) return store
        val ids = io.github.arcm111.dhikra.reminder.InspirationReminders.legacyIds(appContext)
        val moved = store.withSeparateReminders(ids)
        if (moved != store) {
            backUp(storeFile, "programs-before-reminders.json")
            save(moved)
        }
        prefs.edit { putBoolean(KEY_REMINDERS_SEPARATE, true) }
        return moved
    }

    /**
     * Once: each of the five prayers made a task of the section after it, in every program without
     * it (see [Program.withPrayerTasks]), everything else in them kept. The file before is kept
     * aside. Done once the file is seen to have them: else again on the next load.
     */
    private fun withPrayerTasks(store: ProgramStore): ProgramStore {
        if (prefs.getBoolean(KEY_PRAYER_TASKS, false)) return store
        val changed = store.withPrayerTasks()
        if (changed != store) {
            backUp(storeFile, "programs-before-prayer-tasks.json")
            save(changed)
            val saved = runCatching { ProgramJson.decodeStore(storeFile.readFully().decodeToString()) }.getOrNull()
            if (saved == null || saved.programs.map { it.ids } != changed.programs.map { it.ids }) {
                Log.w(TAG, "The prayers' tasks were not saved")
                return changed
            }
        }
        prefs.edit { putBoolean(KEY_PRAYER_TASKS, true) }
        return changed
    }

    /**
     * Once: the program of Hisn al-Muslim added to the programs stored before it was built in, and
     * its texts to their libraries; everything else in them (and the day's progress) kept. Taken off afterwards, it stays off.
     */
    private fun withHisnProgram(store: ProgramStore): ProgramStore {
        if (prefs.getBoolean(KEY_HISN_PROGRAM, false)) return store
        val changed = store.withAdded(DefaultProgram.HISN_ID, DefaultProgram.store())
        if (changed != store) {
            backUp(storeFile, "programs-before-hisn.json")
            save(changed)
        }
        prefs.edit { putBoolean(KEY_HISN_PROGRAM, true) }
        return changed
    }

    /** Copies [file] aside as [name], without overwriting an earlier copy. */
    private fun backUp(file: AtomicFile, name: String) {
        val source = file.baseFile
        val target = File(appContext.filesDir, name)
        if (!source.exists() || target.exists()) return
        runCatching { source.copyTo(target) }.onFailure { Log.w(TAG, "Unable to back up $source", it) }
    }

    fun save(store: ProgramStore): Unit = synchronized(storeLock) {
        val out = storeFile.startWrite()
        try {
            out.write(ProgramJson.encodeStore(store).encodeToByteArray())
            storeFile.finishWrite(out)
        } catch (e: Exception) {
            storeFile.failWrite(out)
            throw e
        }
    }

    // ---- Daily progress: itemId -> completed repetitions, a fresh map every day. ----

    /**
     * The progress counted on [day]: the latest day's is kept with the preferences (the widgets and
     * the floating counter read it often), every day's also in the [history].
     */
    fun loadProgress(day: String): Map<String, Int> {
        if (prefs.getString(KEY_PROGRESS_DAY, null) == day) {
            return prefs.getString(KEY_PROGRESS, null)?.let(::decodeIntMap).orEmpty()
        }
        return history.loadProgress(day).orEmpty()
    }

    /**
     * Saves [day]'s progress. An earlier day taken up again (see [history]) never replaces the
     * latest day's progress, which the widgets and the floating counter count on.
     */
    fun saveProgress(day: String, progress: Map<String, Int>) {
        val latest = prefs.getString(KEY_PROGRESS_DAY, null)
        if (latest == null || day >= latest) {
            prefs.edit {
                putString(KEY_PROGRESS_DAY, day)
                putString(KEY_PROGRESS, JSONObject(progress.filterValues { it > 0 }).toString())
            }
        }
        history.saveProgress(day, progress)
    }

    // ---- The prayers of each day, to tell the missed ones (see [PrayerLog]). ----

    fun loadPrayerLog(): PrayerLog =
        if (!prayerLogFile.baseFile.exists()) PrayerLog()
        else runCatching { PrayerLog.decode(JSONObject(prayerLogFile.readFully().decodeToString())) }
            .onFailure {
                Log.w(TAG, "Unable to read the prayers kept", it)
                backUp(prayerLogFile, "prayer-log-unreadable.json")
            }
            .getOrDefault(PrayerLog())

    fun savePrayerLog(log: PrayerLog) {
        val out = prayerLogFile.startWrite()
        try {
            out.write(log.encode().toString().encodeToByteArray())
            prayerLogFile.finishWrite(out)
        } catch (e: Exception) {
            prayerLogFile.failWrite(out)
            Log.w(TAG, "Unable to save the prayers", e)
        }
    }

    // ---- The daily counter's adhkar and the favourites: lists of ids, kept across days. ----

    fun loadCounters(): List<String> = loadList(KEY_COUNTERS)

    fun saveCounters(entryIds: List<String>) = saveList(KEY_COUNTERS, entryIds)

    fun loadFavourites(): List<String> = loadList(KEY_FAVOURITES)

    fun saveFavourites(refs: List<String>) = saveList(KEY_FAVOURITES, refs)

    private fun loadList(key: String): List<String> =
        prefs.getString(key, null)?.let { json ->
            runCatching {
                val array = org.json.JSONArray(json)
                (0 until array.length()).map { array.getString(it) }.distinct()
            }.getOrNull()
        }.orEmpty()

    private fun saveList(key: String, values: List<String>) =
        prefs.edit { putString(key, org.json.JSONArray(values).toString()) }

    // ---- Reading speed (letters per second), learned per item plus a global default. ----

    fun loadSpeeds(): Map<String, Float> =
        prefs.getString(KEY_SPEEDS, null)?.let { json ->
            runCatching {
                val obj = JSONObject(json)
                obj.keys().asSequence().associateWith { obj.getDouble(it).toFloat() }
            }.getOrNull()
        }.orEmpty()

    fun saveSpeeds(speeds: Map<String, Float>) =
        prefs.edit { putString(KEY_SPEEDS, JSONObject(speeds.mapValues { it.value.toDouble() }).toString()) }

    fun loadDefaultSpeed(): Float = prefs.getFloat(KEY_DEFAULT_SPEED, DEFAULT_LETTERS_PER_SECOND)

    fun saveDefaultSpeed(speed: Float) = prefs.edit { putFloat(KEY_DEFAULT_SPEED, speed) }

    // ---- Display preferences ----

    fun loadTextScale(): Float = prefs.getFloat(KEY_TEXT_SCALE, 1f)

    /** The floating counter's size, a share of its default (the bubble follows a change at once). */
    fun loadOverlayScale(): Float = prefs.getFloat(KEY_OVERLAY_SCALE, 1f)

    fun saveOverlayScale(scale: Float) = prefs.edit { putFloat(KEY_OVERLAY_SCALE, scale) }

    /** Whether a counter open on the whole screen goes on floating when the app is left. */
    fun loadOverlayAuto(): Boolean = prefs.getBoolean(KEY_OVERLAY_AUTO, true)

    fun saveOverlayAuto(enabled: Boolean) = prefs.edit { putBoolean(KEY_OVERLAY_AUTO, enabled) }

    /** How the floating counter fades while left alone (the bubble follows a change at once). */
    fun loadOverlayFade(): OverlayFade = OverlayFade(
        enabled = prefs.getBoolean(OverlayFade.KEY_ENABLED, true),
        opacity = prefs.getFloat(OverlayFade.KEY_OPACITY, OverlayFade.DEFAULT_OPACITY)
            .coerceIn(OverlayFade.MIN_OPACITY, OverlayFade.MAX_OPACITY),
        delaySeconds = prefs.getInt(OverlayFade.KEY_DELAY, OverlayFade.DEFAULT_DELAY_SECONDS)
            .coerceIn(OverlayFade.MIN_DELAY_SECONDS, OverlayFade.MAX_DELAY_SECONDS),
    )

    fun saveOverlayFade(fade: OverlayFade) = prefs.edit {
        putBoolean(OverlayFade.KEY_ENABLED, fade.enabled)
        putFloat(OverlayFade.KEY_OPACITY, fade.opacity)
        putInt(OverlayFade.KEY_DELAY, fade.delaySeconds)
    }

    fun saveTextScale(scale: Float) = prefs.edit { putFloat(KEY_TEXT_SCALE, scale) }

    /** The city the user picked for their prayer times, or null when none was picked yet. */
    fun loadPrayerCity(): String? = prefs.getString(KEY_PRAYER_CITY, null)

    fun savePrayerCity(cityId: String) = prefs.edit { putString(KEY_PRAYER_CITY, cityId) }

    /** Whether the first launch's "choose your city" question was answered (a city, or later). */
    fun loadCityAsked(): Boolean = prefs.getBoolean(KEY_CITY_ASKED, false)

    fun saveCityAsked() = prefs.edit { putBoolean(KEY_CITY_ASKED, true) }

    /** The day the offer to take up yesterday's program was put aside (it stays aside that day). */
    fun loadYesterdayDismissed(): String? = prefs.getString(KEY_YESTERDAY_DISMISSED, null)

    fun saveYesterdayDismissed(day: String) = prefs.edit { putString(KEY_YESTERDAY_DISMISSED, day) }

    // ---- Reminder sounds ----

    /** The sound of the sections' reminders; [ReminderSound.Default] until one is chosen. */
    fun loadSectionSound(): ReminderSound = ReminderSound.fromKey(prefs.getString(KEY_SECTION_SOUND, null))

    fun saveSectionSound(sound: ReminderSound) = prefs.edit { putString(KEY_SECTION_SOUND, sound.key) }

    /**
     * The reminder 30 minutes before a prayer's time ends while a section tied to that prayer is
     * unfinished: on until turned off.
     */
    fun loadPrayerEndReminder(): Boolean = prefs.getBoolean(KEY_PRAYER_END, true)

    fun savePrayerEndReminder(enabled: Boolean) = prefs.edit { putBoolean(KEY_PRAYER_END, enabled) }

    /** The sound of the reminder before a prayer's time ends. */
    fun loadPrayerEndSound(): ReminderSound = ReminderSound.fromKey(prefs.getString(KEY_PRAYER_END_SOUND, null))

    fun savePrayerEndSound(sound: ReminderSound) = prefs.edit { putString(KEY_PRAYER_END_SOUND, sound.key) }

    /** The alert of each of the five prayers (sunrise has none); all off until turned on. */
    fun loadPrayerAlerts(): Map<Prayer, PrayerAlert> =
        Prayer.entries.filter { it.isPrayer }.associateWith { PrayerAlert.decode(prefs.getString(prayerAlertKey(it), null)) }

    fun savePrayerAlert(prayer: Prayer, alert: PrayerAlert) =
        prefs.edit { putString(prayerAlertKey(prayer), alert.encode()) }

    private fun prayerAlertKey(prayer: Prayer) = KEY_PRAYER_ALERT_PREFIX + prayer.name

    // ---- Prayer-time calculation ----

    /** The method, Asr school and per-prayer adjustments the user chose (none: the country's defaults). */
    fun loadPrayerSettings(): PrayerSettings = PrayerSettings(
        method = PrayerMethod.fromName(prefs.getString(KEY_PRAYER_METHOD, null)),
        madhab = AsrMadhab.fromName(prefs.getString(KEY_PRAYER_MADHAB, null)),
        adjustments = Prayer.entries.associateWith { prefs.getInt(KEY_PRAYER_ADJUST_PREFIX + it.name, 0) }
            .filterValues { it != 0 },
    )

    fun savePrayerSettings(settings: PrayerSettings) = prefs.edit {
        settings.method?.let { putString(KEY_PRAYER_METHOD, it.name) } ?: remove(KEY_PRAYER_METHOD)
        settings.madhab?.let { putString(KEY_PRAYER_MADHAB, it.name) } ?: remove(KEY_PRAYER_MADHAB)
        Prayer.entries.forEach { prayer ->
            val minutes = settings.adjustment(prayer)
            if (minutes == 0) remove(KEY_PRAYER_ADJUST_PREFIX + prayer.name)
            else putInt(KEY_PRAYER_ADJUST_PREFIX + prayer.name, minutes)
        }
    }

    private fun decodeIntMap(json: String): Map<String, Int> = runCatching {
        val obj = JSONObject(json)
        obj.keys().asSequence().associateWith { obj.getInt(it) }
    }.getOrDefault(emptyMap())

    companion object {
        private const val TAG = "ProgramRepository"

        /** Held while the programs' file is read or written (there are several repositories). */
        private val storeLock = Any()
        private const val STORE_FILE = "programs.json"
        private const val LEGACY_PROGRAM_FILE = "program.json"
        private const val PREFS = "dhikra"
        private const val PRAYER_LOG_FILE = "prayer-log.json"
        private const val KEY_HISN_PROGRAM = "hisn_program_added"
        private const val KEY_PRAYER_TASKS = "prayer_tasks_added"
        private const val KEY_PROGRESS_DAY = "progress_day"
        private const val KEY_PROGRESS = "progress"
        private const val KEY_SPEEDS = "reading_speeds"
        private const val KEY_COUNTERS = "daily_counters"
        private const val KEY_FAVOURITES = "favourites"
        private const val KEY_DEFAULT_SPEED = "default_reading_speed"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_OVERLAY_SCALE = "overlay_scale"
        private const val KEY_OVERLAY_AUTO = "overlay_auto"
        private const val KEY_PRAYER_CITY = "prayer_city"
        private const val KEY_CITY_ASKED = "city_asked"
        private const val KEY_YESTERDAY_DISMISSED = "yesterday_dismissed"
        private const val KEY_SECTION_SOUND = "section_reminder_sound"
        private const val KEY_PRAYER_END = "prayer_end_reminder"
        private const val KEY_PRAYER_END_SOUND = "prayer_end_sound"
        private const val KEY_PRAYER_ALERT_PREFIX = "prayer_alert_"
        private const val KEY_PRAYER_METHOD = "prayer_method"
        private const val KEY_PRAYER_MADHAB = "prayer_madhab"
        private const val KEY_PRAYER_ADJUST_PREFIX = "prayer_adjust_"
        /** [DefaultProgram.VERSION] the stored program was seeded with. */
        private const val KEY_DEFAULTS_VERSION = "defaults_version"
        private const val KEY_REMINDERS_SEPARATE = "reminders_separate"

        /** Comfortable recitation pace used before the app has learned the user's speed. */
        const val DEFAULT_LETTERS_PER_SECOND = 7f
        const val MIN_LETTERS_PER_SECOND = 1.5f
        const val MAX_LETTERS_PER_SECOND = 40f

        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        /** The day before [day] (`yyyy-MM-dd`). */
        fun dayBefore(day: String): String {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = runCatching { format.parse(day) }.getOrNull() ?: Date()
            return format.format(java.util.Calendar.getInstance().apply {
                time = date
                add(java.util.Calendar.DAY_OF_YEAR, -1)
            }.time)
        }
    }
}
