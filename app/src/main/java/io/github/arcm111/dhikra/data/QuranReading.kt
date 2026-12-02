package io.github.arcm111.dhikra.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** A place in the Quran reader: a surah, and a page of it as the reader cuts it. */
data class QuranPlace(val sura: Int, val page: Int)

/** A bookmark of the reader: its [place], and when it was made (epoch ms). */
data class QuranBookmark(val place: QuranPlace, val at: Long)

/**
 * The Quran reader's memory, on the phone: where reading stopped (opened there again, until another
 * surah is chosen) and the pages bookmarked.
 */
object QuranReading {
    private const val PREFS = "quran_reader"
    private const val KEY_LAST_SURA = "last_sura"
    private const val KEY_LAST_PAGE = "last_page"
    private const val KEY_BOOKMARKS = "bookmarks"
    private const val KEY_BY_NUMBER = "by_number"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun last(context: Context): QuranPlace? {
        val p = prefs(context)
        val sura = p.getInt(KEY_LAST_SURA, 0).takeIf { it in 1..Quran.SURAH_COUNT } ?: return null
        return QuranPlace(sura, p.getInt(KEY_LAST_PAGE, 0).coerceAtLeast(0))
    }

    fun setLast(context: Context, place: QuranPlace) =
        prefs(context).edit { putInt(KEY_LAST_SURA, place.sura); putInt(KEY_LAST_PAGE, place.page) }

    /** The index in the Quran's order (else by letter). */
    fun byNumber(context: Context): Boolean = prefs(context).getBoolean(KEY_BY_NUMBER, false)

    fun setByNumber(context: Context, value: Boolean) = prefs(context).edit { putBoolean(KEY_BY_NUMBER, value) }

    fun bookmarks(context: Context): List<QuranBookmark> = runCatching {
        val array = JSONArray(prefs(context).getString(KEY_BOOKMARKS, "[]"))
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            QuranBookmark(QuranPlace(o.getInt("sura"), o.getInt("page")), o.optLong("at"))
        }
    }.getOrDefault(emptyList())

    fun saveBookmarks(context: Context, bookmarks: List<QuranBookmark>) {
        val array = JSONArray()
        bookmarks.forEach { b -> array.put(JSONObject().put("sura", b.place.sura).put("page", b.place.page).put("at", b.at)) }
        prefs(context).edit { putString(KEY_BOOKMARKS, array.toString()) }
    }

    /** The bookmarks with [place] added — or taken away, when it was there already. */
    fun toggled(bookmarks: List<QuranBookmark>, place: QuranPlace, now: Long): List<QuranBookmark> =
        if (bookmarks.any { it.place == place }) bookmarks.filterNot { it.place == place }
        else listOf(QuranBookmark(place, now)) + bookmarks

    /** A name or a typed search, bare: no marks, hamza forms as alif, «سورة» and «ال» set aside. */
    private fun bare(text: String): String =
        ArabicText.searchKey(text).trim()
            .removePrefix("سوره").trim()
            .split(' ').filter { it.isNotBlank() }
            .joinToString(" ") { if (it.startsWith("ال") && it.length > 2) it.substring(2) else it }

    /**
     * Whether [surah] answers [query]: its number (typed in either digits, as its start), or its
     * name (marks, hamza forms, «سورة» and «ال» aside: «بقره», «البقرة», «سورة البقرة» all find it).
     */
    fun matches(surah: Surah, query: String): Boolean {
        val q = bare(query)
        if (q.isEmpty()) return true
        if (q.all { it.isDigit() }) return surah.number.toString().startsWith(q)
        return bare(surah.name).contains(q)
    }

    /** The Arabic letters in their order, for the surahs' index. */
    private const val ALPHABET = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي"

    /**
     * The letter a surah is listed under: the first of its name without «ال» («البقرة» under ب),
     * hamza and madda forms as alif («آل عمران», «الأنعام» under ا).
     */
    fun indexLetter(name: String): Char {
        val bare = name.trim().removePrefix("سورة ").trim().let { if (it.startsWith("ال") && it.length > 2) it.substring(2) else it }
        return when (val c = bare.firstOrNull() ?: 'ا') {
            'أ', 'إ', 'آ', 'ٱ' -> 'ا'
            'ة' -> 'ه'
            'ى' -> 'ي'
            else -> c
        }
    }

    /** The surahs by their letter, in the alphabet's order; within a letter, in the Quran's. */
    fun byLetter(surahs: List<Surah>): List<Pair<Char, List<Surah>>> =
        surahs.groupBy { indexLetter(it.name) }
            .toList()
            .sortedBy { (letter, _) -> ALPHABET.indexOf(letter).let { if (it < 0) Int.MAX_VALUE else it } }
            .map { (letter, list) -> letter to list.sortedBy { it.number } }
}
