package io.github.arcm111.dhikra.reminder

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.localized

/**
 * The app's reminders in one group of its own. Android otherwise bundles an app's notifications
 * (from four or so) under a summary of its own — shown as a second, smaller copy of a reminder.
 * Here the app keeps the group's summary itself: posted, silent, only while two or more of its
 * reminders show; taken away otherwise. Looked at again whenever one is posted, cancelled,
 * dismissed (each reminder's delete intent), or the app comes to the front.
 */
object AppNotifications {
    const val GROUP = "io.github.arcm111.dhikra.REMINDERS"
    const val ACTION_REFRESH = "io.github.arcm111.dhikra.action.REFRESH_GROUP"
    private const val SUMMARY_ID = 0x5A1F0
    private const val SUMMARY_CHANNEL = "reminders_group"

    /**
     * Posts [notification] (as [id]) in the app's group — taking away [replacing] first (those it
     * takes the place of) — then sees to the group's summary.
     */
    fun post(context: Context, id: Int, notification: Notification, replacing: Collection<Int> = emptyList()) {
        // Dismissed by a swipe: the summary looked at again (a delete intent of its own kept).
        if (notification.deleteIntent == null) notification.deleteIntent = refreshIntent(context)
        val manager = NotificationManagerCompat.from(context)
        replacing.filter { it != id }.forEach(manager::cancel)
        manager.notify(id, notification)
        refreshSummary(context, gone = replacing.filter { it != id })
    }

    /** Takes [ids] away, then sees to the group's summary. */
    fun cancel(context: Context, ids: Collection<Int>) {
        val manager = NotificationManagerCompat.from(context)
        ids.forEach(manager::cancel)
        refreshSummary(context, gone = ids)
    }

    private fun refreshIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            SUMMARY_ID,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /**
     * The summary while two or more of the app's reminders show (their titles in it); else none.
     * [gone]: those just taken away (the system may list them a moment longer).
     */
    fun refreshSummary(context: Context, gone: Collection<Int> = emptyList()) {
        @Suppress("NAME_SHADOWING") val context = context.localized()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val shown = runCatching { manager.activeNotifications.toList() }.getOrDefault(emptyList())
            .filter { it.notification.group == GROUP && it.id != SUMMARY_ID && it.id !in gone && (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
        if (shown.size < 2) {
            NotificationManagerCompat.from(context).cancel(SUMMARY_ID)
            return
        }
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat.Builder(SUMMARY_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.reminders_group_channel))
                .setSound(null, null)
                .build(),
        )
        val titles = shown.sortedByDescending { it.postTime }
            .mapNotNull { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() }
        val count = context.resources.getQuantityString(R.plurals.reminders_count, shown.size, io.github.arcm111.dhikra.ui.uiDigits(shown.size))
        val inbox = NotificationCompat.InboxStyle().setSummaryText(count)
        titles.take(5).forEach { inbox.addLine(it) }
        val open = PendingIntent.getActivity(
            context,
            SUMMARY_ID,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val summary = NotificationCompat.Builder(context, SUMMARY_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(count)
            .setContentText(titles.joinToString(" · "))
            .setStyle(inbox)
            .setGroup(GROUP)
            .setGroupSummary(true)
            // The summary never sounds: its reminders do.
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setSilent(true)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(SUMMARY_ID, summary)
    }
}
