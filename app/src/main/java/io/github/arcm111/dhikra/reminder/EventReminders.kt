package io.github.arcm111.dhikra.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.EventKind
import io.github.arcm111.dhikra.data.HijriDate
import io.github.arcm111.dhikra.data.IslamicEvent
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.ReminderSound
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.ui.localized
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * The occasions reminded of the evening before — at Maghrib, when their Hijri day begins (19:00
 * without prayer times): one alarm, for the next occasion; once it has rung, the one after.
 */
object EventReminders {
    const val ACTION = "io.github.arcm111.dhikra.action.OCCASION"
    const val CHANNEL_ID = "occasions"
    private const val EXTRA_EVENT = "event"
    private const val REQUEST = 0x0CCA5
    private const val NOTIFICATION_ID = 0x0CCA6

    private fun intent(context: Context, event: IslamicEvent?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION).apply { event?.let { putExtra(EXTRA_EVENT, it.name) } },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** The occasion an alarm of [intent] is for. */
    fun eventOf(intent: Intent): IslamicEvent? =
        intent.getStringExtra(EXTRA_EVENT)?.let { name -> IslamicEvent.entries.firstOrNull { it.name == name } }

    /** Sets the alarm for the next occasion (or none: reminders off). */
    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        if (!HijriDate.remindersOn(context)) {
            alarmManager.cancel(intent(context, null))
            return
        }
        val repository = ProgramRepository(context)
        val city = repository.loadPrayerCity()
        val source = appPrayerTimes(context)
        val zone = city?.let { source.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        val now = System.currentTimeMillis()
        val coming = runCatching {
            HijriDate.coming(now, zone, HijriDate.offsetDays(context), HijriDate.showOptional(context), count = 8)
        }.getOrDefault(emptyList())
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }
        for (c in coming) {
            // The evening before: Maghrib of the day before (its Hijri day begins then).
            val eve = Calendar.getInstance(zone).apply { timeInMillis = c.millis; add(Calendar.DAY_OF_YEAR, -1) }
            val maghrib = city?.let { source.timetable(it, day.format(eve.time))?.at(Prayer.MAGHRIB) } ?: (19 * 60)
            eve.set(Calendar.HOUR_OF_DAY, maghrib / 60)
            eve.set(Calendar.MINUTE, maghrib % 60)
            eve.set(Calendar.SECOND, 0)
            eve.set(Calendar.MILLISECOND, 0)
            if (eve.timeInMillis > now + 60_000) {
                setAlarm(context, alarmManager, intent(context, c.event), eve.timeInMillis)
                return
            }
        }
        alarmManager.cancel(intent(context, null))
    }

    private fun setAlarm(context: Context, alarmManager: AlarmManager, pending: PendingIntent, at: Long) {
        try {
            if (ReminderScheduler.canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    /** «غدًا: يوم عرفة», with what the day holds (and its fast, where there is one). */
    fun show(context: Context, event: IslamicEvent) {
        @Suppress("NAME_SHADOWING") val context = context.localized()
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        val channel = ReminderScheduler.ensureChannel(context, CHANNEL_ID, ReminderSound.Default, NotificationManagerCompat.IMPORTANCE_DEFAULT)
        val title = context.getString(R.string.event_reminder, context.getString(event.title))
        val fast = when (event) {
            IslamicEvent.ARAFAH -> IslamicEvent.FAST_ARAFAH
            IslamicEvent.ASHURA -> IslamicEvent.FAST_ASHURA
            else -> null
        }
        val text = listOfNotNull(
            context.getString(event.note),
            fast?.let { context.getString(it.title) + ": " + context.getString(it.note) },
            if (event.kind == EventKind.OBSERVED_BY_SOME) context.getString(R.string.events_observed_by_some) else null,
        ).joinToString("\n")
        val open = PendingIntent.getActivity(
            context,
            REQUEST,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(title).bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setGroup(AppNotifications.group(NOTIFICATION_ID))
            .build()
        AppNotifications.post(context, NOTIFICATION_ID, notification)
    }

    /** Whether [event] still falls tomorrow (the dates may have been moved since the alarm was set). */
    fun stillTomorrow(context: Context, event: IslamicEvent): Boolean {
        val zone = TimeZone.getDefault()
        val coming = runCatching {
            HijriDate.coming(System.currentTimeMillis(), zone, HijriDate.offsetDays(context), HijriDate.showOptional(context), count = 3)
        }.getOrDefault(emptyList())
        return coming.any { it.event == event && it.daysAway in 0..1 }
    }
}
