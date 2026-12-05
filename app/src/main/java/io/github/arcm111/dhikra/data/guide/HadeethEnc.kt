package io.github.arcm111.dhikra.data.guide

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * An entry of HadeethEnc.com (موسوعة الأحاديث النبوية), shown as they publish it: their terms allow
 * use with no modification, addition or deletion, and with clear attribution to HadeethEnc.com.
 */
data class HadeethEncEntry(
    val id: String,
    val title: String,
    val hadeeth: String,
    val attribution: String,
    val grade: String,
    val explanation: String,
    val hints: List<String>,
    val wordsMeanings: List<Pair<String, String>>,
    val reference: String,
)

/**
 * The optional online explanation of a hadith, from HadeethEnc.com. Off until the user turns it on;
 * an entry is fetched once, when asked for, and kept on the phone. Nothing about the user is sent.
 */
object HadeethEnc {
    private const val PREFS = "guide"
    private const val KEY_ENABLED = "hadeethenc_enabled"
    private const val API = "https://hadeethenc.com/api/v1/hadeeths/one/?language=ar&id="
    private const val USER_AGENT = "Dhikra/1.1 (+https://github.com/arcm111/dhikra)"
    const val SITE = "https://hadeethenc.com"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ENABLED, on) }

    private fun file(context: Context, id: String) = File(File(context.noBackupFilesDir, "hadeethenc"), "$id.json")

    /** The entry kept on the phone, if it was fetched before. */
    fun cached(context: Context, id: String): HadeethEncEntry? =
        file(context, id).takeIf { it.exists() }?.let { runCatching { parse(it.readText()) }.getOrNull() }

    /** Fetches the entry (call off the main thread) and keeps it; throws when offline or on an error. */
    fun fetch(context: Context, id: String): HadeethEncEntry {
        require(id.all { it.isDigit() }) { "id $id" }
        val connection = (URL(API + id).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val entry = parse(body)
            file(context, id).apply { parentFile?.mkdirs() }.writeText(body)
            return entry
        } finally {
            connection.disconnect()
        }
    }

    fun parse(json: String): HadeethEncEntry {
        val o = JSONObject(json)
        val hints = o.optJSONArray("hints")
        val words = o.optJSONArray("words_meanings")
        return HadeethEncEntry(
            id = o.getString("id"),
            title = o.optString("title"),
            hadeeth = o.optString("hadeeth"),
            attribution = o.optString("attribution"),
            grade = o.optString("grade"),
            explanation = o.optString("explanation"),
            hints = if (hints == null) emptyList() else List(hints.length()) { hints.getString(it) },
            wordsMeanings = if (words == null) emptyList() else List(words.length()) { i ->
                val w = words.optJSONObject(i)
                (w?.optString("word").orEmpty()) to (w?.optString("meaning").orEmpty())
            }.filter { it.first.isNotBlank() },
            reference = o.optString("reference"),
        )
    }
}
