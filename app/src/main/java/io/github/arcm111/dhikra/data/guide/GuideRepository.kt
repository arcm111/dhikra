package io.github.arcm111.dhikra.data.guide

import android.content.Context
import androidx.core.content.edit

/** The guide from the app's assets (read once), and the steps the user bookmarked. */
object GuideRepository {
    private const val DIR = "guide"
    private const val PREFS = "guide"
    private const val KEY_BOOKMARKS = "bookmarks"

    @Volatile
    private var cached: Guide? = null

    /** The guide; reads the assets the first time (call off the main thread). */
    fun load(context: Context): Guide = cached ?: synchronized(this) {
        cached ?: read(context.applicationContext).also { cached = it }
    }

    private fun read(context: Context): Guide {
        fun asset(path: String) = context.assets.open("$DIR/$path").bufferedReader().use { it.readText() }
        val topics = GuideParser.topics(asset("topics.json"))
        val sections = topics.flatMap { it.sectionIds }.associateWith { GuideParser.section(asset("sections/$it.json")) }
        return Guide(topics, sections, GuideParser.evidence(asset("evidence.json")), GuideParser.prayers(asset("rawatib.json")))
    }

    fun bookmarks(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_BOOKMARKS, emptySet()).orEmpty().toSet()

    fun setBookmarked(context: Context, stepId: String, bookmarked: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = bookmarks(context).let { if (bookmarked) it + stepId else it - stepId }
        prefs.edit { putStringSet(KEY_BOOKMARKS, now) }
    }
}
