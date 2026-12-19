package io.github.arcm111.dhikra.recitation

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import androidx.core.net.toUri
import java.text.Collator

/** An app whose sound can be listened to: its package and name; [likely] to play recitations (see [HeardApps.likely]). */
data class HeardApp(val packageName: String, val name: String, val likely: Boolean = false)

/**
 * The app whose recitation is followed, as its reader chose and kept on the phone; none chosen:
 * whichever is playing.
 */
object HeardApps {
    private const val PREFS = "recitation"
    private const val KEY_APP = "app"

    /** The app chosen; null: all of them (also when the one chosen is no longer on the phone). */
    fun chosen(context: Context): HeardApp? {
        val packageName = prefs(context).getString(KEY_APP, null) ?: return null
        return info(context, packageName)?.let { HeardApp(packageName, it.loadLabel(context.packageManager).toString()) }
    }

    /** Only [packageName] from now on; null: all the apps. */
    fun choose(context: Context, packageName: String?) = prefs(context).edit {
        if (packageName == null) remove(KEY_APP) else putString(KEY_APP, packageName)
    }

    /** What Android knows the app by when it plays. */
    internal fun uid(context: Context, packageName: String): Int? = info(context, packageName)?.uid

    /** The apps on the phone that can be opened, but this one, by name. Reads each one's name: not for the main thread. */
    fun installed(context: Context): List<HeardApp> {
        val packages = context.packageManager
        val browsers = packages.queryIntentActivities(
            Intent(Intent.ACTION_VIEW, "https://example.com".toUri()).addCategory(Intent.CATEGORY_BROWSABLE), PackageManager.MATCH_ALL,
        ).mapNotNullTo(mutableSetOf()) { it.activityInfo?.packageName }
        val players = PLAYER_SERVICES.flatMapTo(mutableSetOf()) { service ->
            packages.queryIntentServices(Intent(service), 0).mapNotNull { it.serviceInfo?.packageName }
        }
        val byName = Collator.getInstance()
        return packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .mapNotNull { it.activityInfo?.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { app ->
                val name = app.loadLabel(packages).toString()
                val plays = app.packageName in browsers || app.packageName in players ||
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    (app.category == ApplicationInfo.CATEGORY_AUDIO || app.category == ApplicationInfo.CATEGORY_VIDEO)
                HeardApp(app.packageName, name, likely(app.packageName, name, plays))
            }
            .sortedWith { a, b -> byName.compare(a.name, b.name) }
    }

    /** Whether an app may well play a recitation: it [plays] (a browser, a player), or is about the Quran. */
    internal fun likely(packageName: String, name: String, plays: Boolean): Boolean =
        plays || QURAN.any { it in packageName.lowercase() || it in name.lowercase() }

    private fun info(context: Context, packageName: String): ApplicationInfo? =
        try {
            context.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** What the apps that play music or talks offer to cars and watches. */
    private val PLAYER_SERVICES = listOf("android.media.browse.MediaBrowserService", "androidx.media3.session.MediaLibraryService")
    private val QURAN = listOf("quran", "qur'an", "qur’an", "koran", "mushaf", "قرآن", "القران", "مصحف")
}
