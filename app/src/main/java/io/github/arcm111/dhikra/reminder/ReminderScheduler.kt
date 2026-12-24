package io.github.arcm111.dhikra.reminder

import io.github.arcm111.dhikra.data.isBeforeItsPrayer
import io.github.arcm111.dhikra.data.isCompleteIn
import io.github.arcm111.dhikra.data.PrayerTask
import kotlin.math.sin
import android.graphics.Paint
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.data.Program
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.ReminderSound
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.prayer.shownName
import io.github.arcm111.dhikra.ui.prayer.label
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import io.github.arcm111.dhikra.ui.uiDigits
import io.github.arcm111.dhikra.data.SectionClock

/**
 * Schedules one daily alarm per program section that has a reminder time, and one per prayer
 * whose alert is on; posts their notifications, each on the channel of its chosen sound.
 */
object ReminderScheduler {

    const val ACTION_REMIND = "io.github.arcm111.dhikra.action.REMIND"
    const val ACTION_PRAYER = "io.github.arcm111.dhikra.action.PRAYER"
    const val ACTION_STOP_SOUND = "io.github.arcm111.dhikra.action.STOP_SOUND"
    const val ACTION_PRAYER_END = "io.github.arcm111.dhikra.action.PRAYER_END"
    const val EXTRA_SECTION_ID = "section_id"
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_NOTIFICATION_ID = "notification_id"

    /** The sections' channel with the default sound: the one every reminder used before. */
    private const val CHANNEL_ID = "section_reminders"
    private const val PRAYER_CHANNEL_ID = "prayer_alerts"
    private const val PRAYER_END_CHANNEL_ID = "prayer_end"
    private const val PRAYER_END_NOTIFICATION_BASE = 0x5A1E0

    /** How long before a prayer's time ends its unfinished sections are reminded of. */
    const val PRAYER_END_LEAD_MINUTES = 30
    private const val PREFS = "dhikra_reminders"
    private const val KEY_SCHEDULED = "scheduled_sections"
    private const val PRAYER_NOTIFICATION_BASE = 0x5A1A0
    /** The section reminder shown (one at a time), and which section it is for. */
    private const val SECTION_NOTIFICATION_ID = 0x5A1B0
    private const val KEY_SHOWN_SECTION = "shown_section"

    fun scheduleAll(context: Context, program: Program) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty()

        // Sections tied to a prayer are reminded at that prayer's time each day, in the city's time.
        val city = ProgramRepository(context).loadPrayerCity()
        val source = appPrayerTimes(context)
        val zone = city?.let { source.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        val scheduled = program.sections.mapNotNull { section ->
            val anchor = section.anchor
            val trigger = if (anchor != null && city != null) {
                nextPrayerTrigger(Calendar.getInstance(zone)) { day ->
                    source.timetable(city, day)?.at(anchor.prayer)?.plus(anchor.offsetMinutes)
                }
            } else {
                null
            } ?: section.reminderMinutes?.let { minutes ->
                // A fixed time on Madinah's clock: its next moment in Madinah's day.
                if (section.onMadinahClock) nextTrigger(minutes, Calendar.getInstance(SectionClock.MADINAH)) else nextTrigger(minutes)
            } ?: return@mapNotNull null
            schedule(context, alarmManager, alarmIntent(context, section.id), trigger)
            section.id
        }.toSet()

        (previous - scheduled).forEach { id ->
            alarmManager.cancel(alarmIntent(context, id))
        }
        prefs.edit { putStringSet(KEY_SCHEDULED, scheduled) }
        schedulePrayerEnds(context, program)
    }

    /**
     * Schedules, for each prayer that has a section of [program] tied to it, the check
     * [PRAYER_END_LEAD_MINUTES] before that prayer's time ends (see [PrayerTimetable.endOf]); at that
     * moment the unfinished ones are reminded of. Cancelled when turned off or without a city.
     */
    fun schedulePrayerEnds(context: Context, program: Program) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val repository = ProgramRepository(context)
        val city = repository.loadPrayerCity()
        val enabled = repository.loadPrayerEndReminder()
        val source = appPrayerTimes(context)
        val zone = city?.let { source.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        val anchored = program.sections
            .filter { section -> !section.isBeforeItsPrayer && section.items.any { it.type.isTrackable } }
            .mapNotNull { it.anchor?.prayer }
            .toSet()
        Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
            val intent = prayerEndIntent(context, prayer)
            val trigger = if (enabled && city != null && prayer in anchored) {
                nextPrayerTrigger(Calendar.getInstance(zone)) { day ->
                    source.timetable(city, day)?.let { timetable ->
                        val end = timetable.endOf(prayer) ?: return@let null
                        // Not before the prayer itself has come.
                        (end - PRAYER_END_LEAD_MINUTES).takeIf { it > timetable.at(prayer) }
                    }
                }
            } else {
                null
            }
            if (trigger != null) schedule(context, alarmManager, intent, trigger) else alarmManager.cancel(intent)
        }
    }

    /**
     * Schedules the next alert of every prayer whose alert is on, at its time in the city the user
     * picked, and cancels the others (and all of them while no city is picked).
     */
    fun schedulePrayers(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val repository = ProgramRepository(context)
        val city = repository.loadPrayerCity()
        val alerts = repository.loadPrayerAlerts()
        val source = appPrayerTimes(context)
        // The times are the city's: its days and clock, whatever the phone's own time zone.
        val zone = city?.let { source.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
            val intent = prayerIntent(context, prayer)
            val trigger = if (city != null && alerts[prayer]?.enabled == true) {
                nextPrayerTrigger(Calendar.getInstance(zone)) { day -> source.timetable(city, day)?.at(prayer) }
            } else {
                null
            }
            if (trigger != null) schedule(context, alarmManager, intent, trigger) else alarmManager.cancel(intent)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    private fun schedule(context: Context, alarmManager: AlarmManager, intent: PendingIntent, triggerAt: Long) {
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    /** Next occurrence of [minutesOfDay], today if still ahead, otherwise tomorrow. */
    fun nextTrigger(minutesOfDay: Int, now: Calendar = Calendar.getInstance()): Long {
        val trigger = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (trigger.timeInMillis <= now.timeInMillis + 1_000) trigger.add(Calendar.DAY_OF_YEAR, 1)
        return trigger.timeInMillis
    }

    /**
     * The next time a prayer comes after [now]: today's time if still ahead, else tomorrow's (prayer
     * times move from day to day). [minutesOn] gives the prayer's time on a day (`yyyy-MM-dd`), or
     * null when there is none. Days and times are read in [now]'s time zone: give it the city's.
     */
    fun nextPrayerTrigger(now: Calendar, minutesOn: (day: String) -> Int?): Long? {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = now.timeZone }
        // From yesterday: a time past its day's midnight (العشاء's end, at the next الفجر) may be
        // still to come this morning.
        for (offset in -1..1) {
            val day = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            // (Yesterday's times are only a bonus: none, and today's and tomorrow's still count.)
            val minutes = minutesOn(dayFormat.format(day.time)) ?: if (offset < 0) continue else return null
            day.set(Calendar.HOUR_OF_DAY, minutes / 60)
            day.set(Calendar.MINUTE, minutes % 60)
            day.set(Calendar.SECOND, 0)
            day.set(Calendar.MILLISECOND, 0)
            if (day.timeInMillis > now.timeInMillis + 1_000) return day.timeInMillis
        }
        return null
    }

    private fun alarmIntent(context: Context, sectionId: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ACTION_REMIND)
                .setData("dhikra://reminder/$sectionId".toUri())
                .putExtra(EXTRA_SECTION_ID, sectionId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun prayerIntent(context: Context, prayer: Prayer): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ACTION_PRAYER)
                .setData("dhikra://prayer/${prayer.name}".toUri())
                .putExtra(EXTRA_PRAYER, prayer.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun prayerEndIntent(context: Context, prayer: Prayer): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ACTION_PRAYER_END)
                .setData("dhikra://prayer-end/${prayer.name}".toUri())
                .putExtra(EXTRA_PRAYER, prayer.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // ---------------------------------------------------------------- Channels

    /** The bundled azan, as a sound a channel can play. */
    fun azanUri(context: Context): Uri = "android.resource://${context.packageName}/${R.raw.azan}".toUri()

    /** The title of a sound picked from the phone, or null when it cannot be read. */
    fun deviceSoundTitle(context: Context, uri: String): String? = runCatching {
        RingtoneManager.getRingtone(context, uri.toUri())?.getTitle(context)
    }.getOrNull()

    /**
     * A notification channel plays the one sound it was created with, so each sound has its own
     * channel; the default sound keeps the [base] channel the app has always used.
     */
    private fun channelId(base: String, sound: ReminderSound): String = when (sound) {
        ReminderSound.Default -> base
        ReminderSound.Silent -> "${base}_silent"
        ReminderSound.Azan -> "${base}_azan"
        is ReminderSound.Device -> "${base}_sound_" + Integer.toHexString(sound.uri.hashCode())
    }

    /** The notifications of the prayers other than [prayer] (each prayer's alert and end reminder share one). */
    private fun otherPrayers(prayer: Prayer): List<Int> =
        Prayer.entries.filter { it.isPrayer && it != prayer }.map { PRAYER_NOTIFICATION_BASE + it.ordinal }

    /** Creates (if needed) the channel of [sound] for [base] and returns its id. */
    fun ensureChannel(
        context: Context,
        base: String,
        sound: ReminderSound,
        importance: Int = NotificationManagerCompat.IMPORTANCE_HIGH,
    ): String {
        @Suppress("NAME_SHADOWING") val context = context.localized() // in the app's language
        val id = channelId(base, sound)
        val (name, description) = when (base) {
            PRAYER_CHANNEL_ID -> R.string.prayer_channel to R.string.prayer_channel_desc
            PRAYER_END_CHANNEL_ID -> R.string.prayer_end_channel to R.string.prayer_end_channel_desc
            InspirationReminders.CHANNEL_ID -> R.string.inspiration_channel to R.string.inspiration_channel_desc
            EventReminders.CHANNEL_ID -> R.string.event_reminders to R.string.event_reminders_note
            else -> R.string.reminder_channel to R.string.reminder_channel_desc
        }
        val soundName = when (sound) {
            ReminderSound.Default -> null
            ReminderSound.Silent -> context.getString(R.string.sound_silent)
            ReminderSound.Azan -> context.getString(R.string.sound_azan)
            is ReminderSound.Device -> deviceSoundTitle(context, sound.uri) ?: context.getString(R.string.sound_device_fallback)
        }
        val builder = NotificationChannelCompat.Builder(id, importance)
            .setName(soundName?.let { context.getString(R.string.channel_with_sound, context.getString(name), it) } ?: context.getString(name))
            .setDescription(context.getString(description))
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        when (sound) {
            ReminderSound.Default -> Unit
            ReminderSound.Silent -> builder.setSound(null, null)
            ReminderSound.Azan -> builder.setSound(azanUri(context), attributes)
            is ReminderSound.Device -> builder.setSound(sound.uri.toUri(), attributes)
        }
        NotificationManagerCompat.from(context).createNotificationChannel(builder.build())
        return id
    }

    /**
     * Removes the app's sound channels no reminder uses any more (after a sound was changed), so
     * the phone's notification settings only list the sounds in use. The default channels stay.
     */
    fun removeUnusedChannels(context: Context) {
        val repository = ProgramRepository(context)
        val inUse = buildSet {
            add(CHANNEL_ID)
            add(PRAYER_CHANNEL_ID)
            add(channelId(CHANNEL_ID, repository.loadSectionSound()))
            add(PRAYER_END_CHANNEL_ID)
            add(channelId(PRAYER_END_CHANNEL_ID, repository.loadPrayerEndSound()))
            add(InspirationReminders.CHANNEL_ID)
            add(channelId(InspirationReminders.CHANNEL_ID, InspirationReminders.settings(context).sound))
            repository.loadPrayerAlerts().values.filter { it.enabled }.forEach { add(channelId(PRAYER_CHANNEL_ID, it.sound)) }
        }
        val manager = NotificationManagerCompat.from(context)
        manager.notificationChannelsCompat
            .map { it.id }
            .filter { id -> listOf(CHANNEL_ID, PRAYER_CHANNEL_ID, PRAYER_END_CHANNEL_ID, InspirationReminders.CHANNEL_ID).any(id::startsWith) && id !in inUse }
            .forEach(manager::deleteNotificationChannel)
    }

    // ---------------------------------------------------------------- Notifications

    private fun openAppIntent(context: Context, sectionId: String?, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .apply {
                    if (sectionId != null) {
                        setData("dhikra://section/$sectionId".toUri())
                        putExtra(EXTRA_SECTION_ID, sectionId)
                    }
                }
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    // Permission is verified by hasNotificationPermission() (POST_NOTIFICATIONS only exists on 33+).
    @SuppressLint("MissingPermission")
    /**
     * Takes away the reminders of what is now done ([sections] resolved, with [progress]): a
     * finished section's, and a prayer's (its alert or its end reminder) once its own step is
     * checked off.
     */
    fun clearDone(context: Context, sections: List<ProgramSection>, progress: Map<String, Int>) {
        val shownSection = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SHOWN_SECTION, null)
        val done = buildList {
            sections.forEach { section ->
                val steps = section.trackableItems
                if (steps.isNotEmpty() && steps.all { it.isCompleteIn(progress) }) {
                    if (section.id == shownSection) add(SECTION_NOTIFICATION_ID)
                    // (A reminder of an earlier version, one per section.)
                    add(section.id.hashCode())
                }
            }
            Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
                val tasks = io.github.arcm111.dhikra.data.prayerTasks(sections, prayer)
                if (tasks.isNotEmpty() && tasks.all { it.step.isCompleteIn(progress) }) add(PRAYER_NOTIFICATION_BASE + prayer.ordinal)
            }
        }
        AppNotifications.cancel(context, done)
    }

    fun showNotification(context: Context, section: ProgramSection, sound: ReminderSound = ReminderSound.Default) {
        @Suppress("NAME_SHADOWING") val context = context.localized() // in the app's language
        if (!hasNotificationPermission(context)) return

        val channel = ensureChannel(context, CHANNEL_ID, sound)
        // Short and plain: the section and that its time has come — what it holds is in the app.
        val open = openAppIntent(context, section.id, 0)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_primary))
            .setContentTitle(section.title)
            .setContentText(context.getString(R.string.reminder_due))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .addAction(0, context.getString(R.string.reminder_start), open)
            .setAutoCancel(true)
            // A group of its own: the system then does not bundle the app's notifications under an
            // automatic summary, which showed as a second, smaller copy of the reminder.
            .setGroup(AppNotifications.group(SECTION_NOTIFICATION_ID))
        // In Arabic: right to left and aligned right, whatever the phone's own language (the
        // system's layout follows the phone's), as the random reminders.
        if (io.github.arcm111.dhikra.ui.AppLanguage.current.isRtl) {
            val views = android.widget.RemoteViews(context.packageName, R.layout.notification_inspiration).apply {
                setTextViewText(R.id.inspiration_title, section.title)
                setTextViewText(R.id.inspiration_text, context.getString(R.string.reminder_due))
            }
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views)
                .setCustomHeadsUpContentView(views)
        }
        val notification = builder.build()
        // One section reminder at a time: the latest (the ones before are in the app's unfinished card).
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_SHOWN_SECTION, section.id) }
        AppNotifications.post(context, SECTION_NOTIFICATION_ID, notification)
    }

    /**
     * «حان الآن وقت صلاة الفجر»: the prayer, its time and the city. With the azan the notification
     * carries a stop button; dismissing or opening it stops the azan too.
     */
    @SuppressLint("MissingPermission")
    fun showPrayerNotification(context: Context, prayer: Prayer, timetable: PrayerTimetable, sound: ReminderSound) {
        @Suppress("NAME_SHADOWING") val context = context.localized() // in the app's language
        if (!hasNotificationPermission(context)) return

        val channel = ensureChannel(context, PRAYER_CHANNEL_ID, sound)
        val id = PRAYER_NOTIFICATION_BASE + prayer.ordinal
        val name = context.getString(prayer.label)
        // Told apart from the sections' reminders at a glance: the crescent in gold, a large badge,
        // the prayer's name as the header's sub-text.
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setColor(ContextCompat.getColor(context, R.color.prayer_gold))
            .setLargeIcon(prayerBadge(context))
            .setSubText(context.getString(R.string.prayer_channel))
            .setContentTitle(context.getString(R.string.prayer_alert_title, name))
            .setContentText(
                context.getString(R.string.prayer_alert_text, formatClock(timetable.at(prayer)), timetable.city.shownName)
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context, null, id))
            .setAutoCancel(true)
            .setGroup(AppNotifications.group(id))
        if (sound == ReminderSound.Azan) {
            val stop = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, ReminderReceiver::class.java)
                    .setAction(ACTION_STOP_SOUND)
                    .putExtra(EXTRA_NOTIFICATION_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, context.getString(R.string.stop_azan), stop)
        }
        // One prayer's at a time: the one before's alert (or end reminder) taken away.
        AppNotifications.post(context, id, builder.build(), replacing = otherPrayers(prayer))
    }

    /**
     * «بقي ٣٠ دقيقة على خروج وقت الظهر»: the sections tied to [prayer] still unfinished, in orange,
     * opening the first of them.
     */
    @SuppressLint("MissingPermission")
    fun showPrayerEndNotification(
        context: Context,
        prayer: Prayer,
        /** The prayer's task steps not yet checked off: nothing shows without one. */
        unprayed: List<PrayerTask>,
        sound: ReminderSound,
        /** When the prayer's time ends (a moment), for the live countdown; null without it. */
        endsAt: Long? = null,
    ) {
        @Suppress("NAME_SHADOWING") val context = context.localized() // in the app's language
        if (!hasNotificationPermission(context) || unprayed.isEmpty()) return
        val channel = ensureChannel(context, PRAYER_END_CHANNEL_ID, sound)
        // About the prayer itself. It takes the place of the prayer's own alert (the same
        // notification) and of the reminder of the section holding the prayer.
        val id = PRAYER_NOTIFICATION_BASE + prayer.ordinal
        // The reminders of the sections this one stands for, and the other prayers', give way to it.
        val shownSection = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SHOWN_SECTION, null)
        val replacing = otherPrayers(prayer) + unprayed.flatMap {
            listOfNotNull(SECTION_NOTIFICATION_ID.takeIf { _ -> it.section.id == shownSection }, it.section.id.hashCode())
        }
        val name = context.getString(prayer.label)
        val text = context.getString(R.string.prayer_end_text, name)
        // Opens the section holding the prayer, to check it off.
        val open = openAppIntent(context, unprayed.first().section.id, id)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_urgent)
            .setColor(ContextCompat.getColor(context, R.color.prayer_end_red))
            .setContentTitle(context.getString(R.string.prayer_end_title, uiDigits(PRAYER_END_LEAD_MINUTES), name))
            .setContentText(text)
            .setSubText(context.getString(R.string.prayer_end_subtext))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setGroup(AppNotifications.group(id))
        if (endsAt != null && endsAt > System.currentTimeMillis()) {
            // A live countdown to the end of the prayer's time, gone once it has ended.
            builder.setWhen(endsAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(endsAt - System.currentTimeMillis())
        }
        AppNotifications.post(context, id, builder.build(), replacing = replacing)
    }

    /** The prayer alerts' large icon: the crescent in white on a gold disc. */
    private fun prayerBadge(context: Context): android.graphics.Bitmap? = runCatching {
        val size = (64 * context.resources.displayMetrics.density).toInt()
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.prayer_gold) }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        val icon = ContextCompat.getDrawable(context, R.drawable.ic_notification_prayer)!!.mutate()
        icon.setTint(android.graphics.Color.WHITE)
        val inset = size / 5
        icon.setBounds(inset, inset, size - inset, size - inset)
        icon.draw(canvas)
        bitmap
    }.getOrNull()
}
