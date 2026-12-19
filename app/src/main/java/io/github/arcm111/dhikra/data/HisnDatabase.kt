package io.github.arcm111.dhikra.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.annotation.WorkerThread
import java.io.File
import java.io.IOException

/** A theme of the adhkar library (by purpose): its [name] in the app's language. */
data class HisnTheme(val id: Int, val key: String, val name: String)

/** An occasion (a chapter of Hisn al-Muslim) under its [theme], with how many texts it has. */
data class HisnChapter(val id: Int, val theme: Int, val name: String, val search: String, val textCount: Int)

/** A text of an occasion: what is said, how many times, its virtue, source and grading. */
data class HisnText(
    val id: Int,
    val chapter: Int,
    val type: ItemType,
    val content: String,
    val count: Int,
    val fadl: String?,
    val source: String?,
    val grade: String?,
)

/**
 * Hisn al-Muslim (حصن المسلم, by Sa'id ibn Wahf al-Qahtani) bundled with the app — `assets/hisn.db`,
 * built by `scripts/hisn/build_hisn_db.py` from the HisnElmoslem app's data (muslimpack, GPL-3.0) —
 * opened read-only (copied once into the no-backup files, as SQLite can't open it inside the APK).
 */
class HisnDatabase private constructor(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var database: SQLiteDatabase? = null

    @WorkerThread
    fun themes(english: Boolean): List<HisnTheme> = read {
        rawQuery("SELECT id, key, name_ar, name_en FROM theme ORDER BY id", null).use { c ->
            buildList { while (c.moveToNext()) add(HisnTheme(c.getInt(0), c.getString(1), c.getString(if (english) 3 else 2))) }
        }
    }

    @WorkerThread
    fun chapters(): List<HisnChapter> = read {
        rawQuery(
            "SELECT c.id, c.theme, c.name, c.search, (SELECT count(*) FROM text t WHERE t.chapter = c.id) FROM chapter c ORDER BY c.ord",
            null,
        ).use { c ->
            buildList { while (c.moveToNext()) add(HisnChapter(c.getInt(0), c.getInt(1), c.getString(2), c.getString(3), c.getInt(4))) }
        }
    }

    @WorkerThread
    fun texts(chapter: Int): List<HisnText> = read {
        rawQuery("SELECT id, chapter, type, content, count, fadl, source, grade FROM text WHERE chapter = ? ORDER BY ord", arrayOf(chapter.toString()))
            .use { c -> buildList { while (c.moveToNext()) add(text(c)) } }
    }

    /** Every text, by occasion. */
    @WorkerThread
    fun allTexts(): List<HisnText> = read {
        rawQuery("SELECT id, chapter, type, content, count, fadl, source, grade FROM text ORDER BY chapter, ord", null)
            .use { c -> buildList { while (c.moveToNext()) add(text(c)) } }
    }

    /** The texts whose words hold [key] (a search key: marks and hamza forms set aside), up to [limit]. */
    @WorkerThread
    fun search(key: String, limit: Int = 60): List<HisnText> = if (key.isBlank()) emptyList() else read {
        rawQuery(
            "SELECT id, chapter, type, content, count, fadl, source, grade FROM text WHERE search LIKE ? ORDER BY chapter, ord LIMIT $limit",
            arrayOf("%$key%"),
        ).use { c -> buildList { while (c.moveToNext()) add(text(c)) } }
    }

    private fun text(c: android.database.Cursor) = HisnText(
        id = c.getInt(0),
        chapter = c.getInt(1),
        type = when (c.getString(2)) {
            "quran" -> ItemType.QURAN
            "dua" -> ItemType.DUA
            else -> ItemType.DHIKR
        },
        content = c.getString(3),
        count = c.getInt(4),
        fadl = c.getString(5),
        source = c.getString(6),
        grade = c.getString(7),
    )

    private fun <T> read(block: SQLiteDatabase.() -> List<T>): List<T> = try {
        database().block()
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read the adhkar", e)
        emptyList()
    }

    private fun database(): SQLiteDatabase = database ?: synchronized(this) {
        database ?: open().also { database = it }
    }

    private fun open(): SQLiteDatabase {
        val file = File(appContext.noBackupFilesDir, FILE_NAME)
        if (!file.exists()) install(file)
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
    }

    /** Copies the asset through a temporary file (a copy cut short never opened); older versions removed. */
    private fun install(target: File) {
        val dir = target.parentFile ?: throw IOException("No directory for $target")
        dir.listFiles { file -> file.name.startsWith(FILE_PREFIX) }?.forEach { it.delete() }
        val partial = File(dir, "$FILE_NAME.partial")
        appContext.assets.open(ASSET).use { input -> partial.outputStream().use { input.copyTo(it) } }
        if (!partial.renameTo(target)) throw IOException("Unable to install $target")
    }

    companion object {
        private const val TAG = "HisnDatabase"
        private const val ASSET = "hisn.db"

        /** Version of the asset: bump it whenever the asset changes, so installed copies are replaced. */
        private const val VERSION = 1
        private const val FILE_PREFIX = "hisn-v"
        private const val FILE_NAME = "$FILE_PREFIX$VERSION.db"

        @Volatile
        private var instance: HisnDatabase? = null

        fun get(context: Context): HisnDatabase = instance ?: synchronized(this) {
            instance ?: HisnDatabase(context).also { instance = it }
        }

        /** The library entry a text becomes when kept (a favourite, a step): its id, then the entry. */
        fun entryId(text: HisnText) = "hisn_${text.id}"
    }
}
