package io.github.arcm111.dhikra.reminder

import kotlin.math.ceil
import io.github.arcm111.dhikra.data.ReminderSound
import io.github.arcm111.dhikra.ui.uiDigits
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.LibraryEntry
import io.github.arcm111.dhikra.ui.localized
import java.util.Calendar
import kotlin.random.Random

/**
 * Random reminders: the library's reminders (texts of their own, see [LibraryEntry.reminder]), one shown a
 * few times a day at random times within the day's hours, the whole text in the notification.
 */
object InspirationReminders {
    const val ACTION = "io.github.arcm111.dhikra.action.INSPIRE"
    const val CHANNEL_ID = "inspiration"
    private const val PREFS = "dhikra_inspiration"
    private const val KEY_IDS = "ids"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_PER_DAY = "per_day"
    private const val KEY_FROM = "from"
    private const val KEY_TO = "to"
    private const val KEY_SOUND = "sound"
    private const val KEY_PLANNED = "planned"
    private const val REQUEST_BASE = 0x1A5E0
    private const val NOTIFICATION_ID = 0x1A5E0
    const val MAX_PER_DAY = 8

    /** How the reminders come: on or off, how many a day, between which hours (minutes of the day). */
    data class Settings(
        val enabled: Boolean = true,
        val perDay: Int = 3,
        val fromMinutes: Int = 8 * 60,
        val toMinutes: Int = 22 * 60,
        /** Their sound (each sound its own notification channel). */
        val sound: ReminderSound = ReminderSound.Default,
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * The texts picked for the reminders before they had their own place in the library (ids;
     * until the user picked their own, the built-in ones): what [ProgramRepository] moves into the
     * library's reminders once.
     */
    fun legacyIds(context: Context): Set<String> {
        val prefs = prefs(context)
        if (!prefs.contains(KEY_IDS)) return io.github.arcm111.dhikra.data.DefaultProgram.reminderIds.toSet()
        return prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toSet()
    }

    fun settings(context: Context): Settings = prefs(context).let {
        Settings(
            enabled = it.getBoolean(KEY_ENABLED, true),
            perDay = it.getInt(KEY_PER_DAY, 3).coerceIn(1, MAX_PER_DAY),
            fromMinutes = it.getInt(KEY_FROM, 8 * 60),
            toMinutes = it.getInt(KEY_TO, 22 * 60),
            sound = ReminderSound.fromKey(it.getString(KEY_SOUND, null)),
        )
    }

    fun saveSettings(context: Context, settings: Settings) {
        prefs(context).edit {
            putBoolean(KEY_ENABLED, settings.enabled)
            putInt(KEY_PER_DAY, settings.perDay)
            putInt(KEY_FROM, settings.fromMinutes)
            putInt(KEY_TO, settings.toMinutes)
            putString(KEY_SOUND, settings.sound.key)
        }
        schedule(context, replan = true)
        ReminderScheduler.removeUnusedChannels(context)
    }

    /**
     * The times (millis) of a day's reminders, each at a random minute of its own slice of the
     * day's hours ([Settings.fromMinutes] to [Settings.toMinutes]), so they are spread over them:
     * today's from a few minutes from now — as many as the share of the hours left calls for —
     * unless [fromTomorrow] or today's hours are over, then the next day's, all [Settings.perDay].
     */
    fun plan(now: Calendar, settings: Settings, random: Random = Random.Default, fromTomorrow: Boolean = false): List<Long> {
        val from = settings.fromMinutes.coerceIn(0, 24 * 60 - 1)
        val to = settings.toMinutes.coerceIn(from + 1, 24 * 60)
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = !fromTomorrow && maxOf(from, nowMinutes + 5) < to
        val start = if (today) maxOf(from, nowMinutes + 5) else from
        val day = (now.clone() as Calendar).apply {
            if (!today) add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val perDay = settings.perDay.coerceIn(1, MAX_PER_DAY)
        // Part of today's hours left: only its share of the day's reminders, not all of them in it.
        val count = if (today) ceil(perDay * (to - start) / (to - from).toFloat()).toInt().coerceIn(1, perDay) else perDay
        val slice = (to - start).toFloat() / count
        return (0 until count).map { i ->
            val minute = start + (slice * i + random.nextFloat() * slice).toInt()
            day.timeInMillis + minute * 60_000L
        }
    }

    /**
     * The reminders to arm at [now] (millis): those of the [planned] ones still ahead; once a plan's
     * reminders are all over, the next day's (not more of today's, which crowded them into the end
     * of the day's hours); a new plan for the rest of today when there was none yet, or on [replan].
     */
    fun upcoming(now: Long, planned: List<Long>?, settings: Settings, replan: Boolean, random: Random = Random.Default): List<Long> {
        val ahead = planned.orEmpty().filter { it > now }
        if (!replan && ahead.isNotEmpty()) return ahead
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        return plan(calendar, settings, random, fromTomorrow = !replan && !planned.isNullOrEmpty())
    }

    /**
     * Arms the coming reminders: the ones planned and still ahead ([replan] false, after a reboot or
     * on opening the app), else a new plan — after the day's last one, the next day's.
     */
    fun schedule(context: Context, replan: Boolean = false) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        (0 until MAX_PER_DAY).forEach { alarms.cancel(alarmIntent(context, it)) }
        val settings = settings(context)
        if (!settings.enabled) {
            prefs(context).edit { remove(KEY_PLANNED) }
            return
        }
        val planned = prefs(context).getString(KEY_PLANNED, null)?.split(',')?.mapNotNull { it.toLongOrNull() }
        val times = upcoming(System.currentTimeMillis(), planned, settings, replan)
        prefs(context).edit { putString(KEY_PLANNED, times.joinToString(",")) }
        times.forEachIndexed { index, at ->
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(context, index))
        }
    }

    private fun alarmIntent(context: Context, index: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_BASE + index,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** One of the picked texts, at random; null when none of them is in [entries] any more. */
    /** One of the library's reminders ([LibraryEntry.reminder]) among [entries], at random. */
    @Suppress("UNUSED_PARAMETER")
    fun pick(context: Context, entries: List<LibraryEntry>, random: Random = Random.Default): LibraryEntry? =
        entries.filter { it.reminder && it.text.isNotBlank() }.randomOrNull(random)

    // ---------------------------------------------------------------- The notification

    @SuppressLint("MissingPermission")
    fun show(context: Context, entry: LibraryEntry) {
        @Suppress("NAME_SHADOWING") val context = context.localized()
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        val channel = ReminderScheduler.ensureChannel(
            context,
            CHANNEL_ID,
            settings(context).sound,
            importance = NotificationManagerCompat.IMPORTANCE_DEFAULT,
        )
        val open = PendingIntent.getActivity(
            context,
            REQUEST_BASE,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // The whole text, expanded — the Quran with its ayah markers, as in the reader.
        val text = if (entry.type == ItemType.QURAN) ArabicText.withAyahMarkers(entry.text) else entry.text
        val excerpt = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        // A Quran passage: its surah and ayat («سورة البقرة ٢٥٧»), whatever its library title.
        val title = quranTitle(context, entry) ?: entry.title.ifBlank { context.getString(R.string.inspiration_title) }
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accent(entry.type))
            .setContentTitle(title)
            .setContentText(excerpt)
            .setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(title).bigText(text))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setGroup(AppNotifications.GROUP)
        if (io.github.arcm111.dhikra.ui.AppLanguage.current.isRtl) {
            // In Arabic: the text right to left and aligned right, in a layout of the app's own (the
            // system's aligns it as the phone's language does), under the system's header.
            fun views(lines: Int) = android.widget.RemoteViews(context.packageName, R.layout.notification_inspiration).apply {
                setTextViewText(R.id.inspiration_title, title)
                setTextViewText(R.id.inspiration_text, if (lines == 1) excerpt else text)
                setInt(R.id.inspiration_text, "setMaxLines", lines)
            }
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                // Collapsed, the title and one line fit the height Android gives it.
                .setCustomContentView(views(1))
                .setCustomBigContentView(views(Int.MAX_VALUE))
        }
        AppNotifications.post(context, NOTIFICATION_ID, builder.build())
    }

    /** The collection's colour, for the notification's icon and app name. */
    private fun accent(type: ItemType): Int = when (type) {
        ItemType.QURAN -> 0xFF2E7D5B.toInt()
        ItemType.DUA -> 0xFF3B6EA8.toInt()
        else -> 0xFF7A5BA6.toInt()
    }

    /**
     * A Quran passage's title for its reminder: «سورة البقرة (٢٥٧)», «سورة الأحزاب (٤١ - ٤٣)»; null
     * for another text, or when the surah's name can't be read. Reads the bundled Quran text: call
     * off the main thread.
     */
    private fun quranTitle(context: Context, entry: LibraryEntry): String? {
        val ref = entry.quran?.takeIf { entry.type == ItemType.QURAN } ?: return null
        val name = runCatching { io.github.arcm111.dhikra.data.QuranDatabase.get(context).surahs() }.getOrNull()
            ?.firstOrNull { it.number == ref.sura }?.name ?: return null
        val ayat = if (ref.from == ref.to) uiDigits(ref.from) else uiDigits("${ref.from} - ${ref.to}")
        return context.getString(R.string.inspiration_quran_title, name, ayat)
    }
}
