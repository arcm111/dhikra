package io.github.arcm111.dhikra.reminder

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationManagerCompat

/**
 * The app's reminders, each in a group of its own: each shows alone, and is swiped away alone.
 * (In one group, they were folded into one under a summary, and a swipe took them all away.)
 * Android bundles an app's ungrouped notifications (from four or so) under a summary of its own,
 * which a swipe also takes away whole: a group of its own keeps each out of that too. A summary
 * left by an earlier version is taken away whenever one is posted, cancelled or dismissed, or the
 * app comes to the front.
 */
object AppNotifications {
    private const val GROUP = "io.github.arcm111.dhikra.REMINDERS"
    const val ACTION_REFRESH = "io.github.arcm111.dhikra.action.REFRESH_GROUP"
    private const val SUMMARY_ID = 0x5A1F0
    private const val OLD_SUMMARY_CHANNEL = "reminders_group"

    /** The group of its own of the reminder [id]. */
    fun group(id: Int): String = "$GROUP.$id"

    /** Posts [notification] (as [id]), taking away [replacing] first (those it takes the place of). */
    fun post(context: Context, id: Int, notification: Notification, replacing: Collection<Int> = emptyList()) {
        val manager = NotificationManagerCompat.from(context)
        replacing.filter { it != id }.forEach(manager::cancel)
        manager.notify(id, notification)
        refreshSummary(context)
    }

    /** Takes [ids] away. */
    fun cancel(context: Context, ids: Collection<Int>) {
        val manager = NotificationManagerCompat.from(context)
        ids.forEach(manager::cancel)
        refreshSummary(context)
    }

    /** Takes away the group summary an earlier version kept (the reminders now each stand alone). */
    fun refreshSummary(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(SUMMARY_ID)
        manager.deleteNotificationChannel(OLD_SUMMARY_CHANNEL)
    }
}
