package io.github.arcm111.dhikra.reminder

import io.github.arcm111.dhikra.data.prayerTasks
import io.github.arcm111.dhikra.data.PrayerTimetable
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.isCompleteIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import io.github.arcm111.dhikra.widget.Widgets

/**
 * Fires when a section's reminder time or a prayer's time arrives: notifies with the chosen sound
 * and schedules the next day. Also stops the azan when its notification's stop button is tapped.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderScheduler.ACTION_REMIND -> {
                val sectionId = intent.getStringExtra(ReminderScheduler.EXTRA_SECTION_ID) ?: return
                goAsyncOnIo(context) { appContext ->
                    // Only the program being followed has reminders.
                    val repository = ProgramRepository(appContext)
                    val bundle = repository.load().bundle
                    // At today's time: a section tied to a prayer moves with it; Madinah's clock read locally.
                    // A section already done today (read early) is not reminded of.
                    val progress = repository.loadProgress(io.github.arcm111.dhikra.data.ProgramDay.today(appContext))
                    bundle.program.resolvedWith(bundle.library).section(sectionId)
                        ?.takeUnless { section -> section.trackableItems.let { it.isNotEmpty() && it.all { step -> step.isCompleteIn(progress) } } }
                        ?.withPrayerTimes(todaysTimetable(appContext, repository))
                        ?.inLocalClock(TimeZone.getDefault())
                        ?.let { ReminderScheduler.showNotification(appContext, it, repository.loadSectionSound()) }
                    ReminderScheduler.scheduleAll(appContext, bundle.program)
                }
            }

            ReminderScheduler.ACTION_PRAYER -> {
                val prayer = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER)
                    ?.let { name -> Prayer.entries.firstOrNull { it.name == name } } ?: return
                goAsyncOnIo(context) { appContext ->
                    val repository = ProgramRepository(appContext)
                    val alert = repository.loadPrayerAlerts()[prayer]
                    val timetable = todaysTimetable(appContext, repository)
                    // The prayer already marked as prayed (its task in the program done): no alert.
                    val bundle = repository.load().bundle
                    val progress = repository.loadProgress(io.github.arcm111.dhikra.data.ProgramDay.today(appContext))
                    val tasks = prayerTasks(bundle.program.resolvedWith(bundle.library).sections, prayer)
                    val prayed = tasks.isNotEmpty() && tasks.all { it.step.isCompleteIn(progress) }
                    if (alert?.enabled == true && timetable != null && !prayed) {
                        ReminderScheduler.showPrayerNotification(appContext, prayer, timetable, alert.sound)
                    }
                    ReminderScheduler.schedulePrayers(appContext)
                }
            }

            // Half an hour before a prayer's time ends: the prayer not yet checked off (its task step).
            ReminderScheduler.ACTION_PRAYER_END -> {
                val prayer = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER)
                    ?.let { name -> Prayer.entries.firstOrNull { it.name == name } } ?: return
                goAsyncOnIo(context) { appContext ->
                    val repository = ProgramRepository(appContext)
                    val bundle = repository.load().bundle
                    if (repository.loadPrayerEndReminder()) {
                        val progress = repository.loadProgress(io.github.arcm111.dhikra.data.ProgramDay.today(appContext))
                        val unprayed = prayerTasks(bundle.program.resolvedWith(bundle.library).sections, prayer)
                            .filter { !it.step.isCompleteIn(progress) }
                        // When the prayer's time ends, for the countdown (in the city's clock).
                        val endsAt = todaysTimetable(appContext, repository)?.let { timetable ->
                            timetable.endOf(prayer)?.let { end -> endMillis(appContext, repository, end) }
                        }?.let { end ->
                            // After midnight العشاء ends this morning, not the next one.
                            if (end - System.currentTimeMillis() > 12 * 3_600_000L) end - 24 * 3_600_000L else end
                        }
                        ReminderScheduler.showPrayerEndNotification(appContext, prayer, unprayed, repository.loadPrayerEndSound(), endsAt)
                    }
                    ReminderScheduler.schedulePrayerEnds(appContext, bundle.program)
                }
            }

            // One of the reminders dismissed: the group's summary looked at again.
            AppNotifications.ACTION_REFRESH -> AppNotifications.refreshSummary(context)

            // An occasion tomorrow (its eve, at Maghrib): told, then the next one's alarm set.
            EventReminders.ACTION -> {
                goAsyncOnIo(context) { appContext ->
                    EventReminders.eventOf(intent)?.takeIf { EventReminders.stillTomorrow(appContext, it) }?.let { EventReminders.show(appContext, it) }
                    EventReminders.schedule(appContext)
                }
            }

            // A random reminder: one of the texts picked, then the coming ones (the next day's after the last).
            InspirationReminders.ACTION -> {
                goAsyncOnIo(context) { appContext ->
                    val library = ProgramRepository(appContext).load().library
                    InspirationReminders.pick(appContext, library.entries)?.let { InspirationReminders.show(appContext, it) }
                    InspirationReminders.schedule(appContext)
                }
            }

            // Cancelling the notification stops the sound it is playing.
            ReminderScheduler.ACTION_STOP_SOUND -> {
                val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                if (id != -1) AppNotifications.cancel(context, listOf(id))
            }
        }
    }

    /** Today's [minutes] (after midnight, up to 24:00) in the picked city's time zone, as a moment. */
    private fun endMillis(context: Context, repository: ProgramRepository, minutes: Int): Long? {
        val source = appPrayerTimes(context)
        val zone = repository.loadPrayerCity()?.let { source.city(it)?.timeZone }?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        return java.util.Calendar.getInstance(zone).apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            add(java.util.Calendar.MINUTE, minutes)
        }.timeInMillis
    }

    /** The prayer timetable of "today" in the picked city's own time zone — the day whose times are due now. */
    private fun todaysTimetable(context: Context, repository: ProgramRepository): PrayerTimetable? {
        val source = appPrayerTimes(context)
        return repository.loadPrayerCity()?.let { cityId ->
            val zone = source.city(cityId)?.timeZone?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(Date())
            source.timetable(cityId, today)
        }
    }
}

/** Restores reminders and prayer alerts after reboot, app update or clock/timezone changes. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESCHEDULE_ACTIONS) return
        goAsyncOnIo(context) { appContext ->
            ReminderScheduler.scheduleAll(appContext, ProgramRepository(appContext).load().active)
            ReminderScheduler.schedulePrayers(appContext)
            InspirationReminders.schedule(appContext)
            EventReminders.schedule(appContext)
            runCatching { Widgets.updateAll(appContext) }
        }
    }

    private companion object {
        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}

private fun BroadcastReceiver.goAsyncOnIo(context: Context, block: (Context) -> Unit) {
    val pending = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block(appContext)
        } finally {
            pending.finish()
        }
    }
}
