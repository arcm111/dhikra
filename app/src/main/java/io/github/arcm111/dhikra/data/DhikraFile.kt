package io.github.arcm111.dhikra.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** What a Dhikra file carries. */
enum class DhikraKind(val code: Int, val key: String) {
    /** A program, with the library texts and groups it reads. */
    PROGRAM(1, "program"),

    /** Favourite texts and groups ([DhikraContent.refs]: [Favourites] references). */
    FAVOURITES(2, "favourites"),

    /** The texts picked for the random reminders ([DhikraContent.refs]: "entry:<id>"). */
    REMINDERS(3, "reminders"),

    /** Library texts or groups shared on their own ([DhikraContent.refs]). */
    ITEMS(4, "items");

    companion object {
        fun fromCode(code: Int): DhikraKind? = entries.firstOrNull { it.code == code }
    }
}

/**
 * The content of a Dhikra file: its [kind]; the program (empty but for its [ProgramBundle.program]
 * name, unless [kind] is [DhikraKind.PROGRAM]) and the library texts and groups it brings; and for the
 * other kinds, the [refs] it lists, in order.
 */
data class DhikraContent(
    val kind: DhikraKind,
    val bundle: ProgramBundle,
    val refs: List<String> = emptyList(),
) {
    val library: Library get() = bundle.library
}

/**
 * The app's own file format (`*.dhikra`), for a program, favourites, the reminders' texts or a few
 * library texts shared from one phone to another — a file only Dhikra reads:
 *
 * ```
 * "DHKR"  format version (1 byte)  kind (1 byte, [DhikraKind.code])  gzip( UTF-8 JSON )
 * ```
 *
 * the JSON being `{ "kind": "...", "refs": [ ... ], "content": <a program file, see [ProgramJson]> }`:
 * the texts and groups (Quran passages as references only) and, for a program, its sections. The
 * program files of earlier versions (`*.dhikra.json`, plain JSON) are still read by [decode].
 */
object DhikraFile {
    const val EXTENSION = ".dhikra"

    /** How the files are announced when shared: their own type, so the receiving phone hands them to Dhikra. */
    const val MIME_TYPE = "application/vnd.dhikra"

    const val VERSION = 1
    private val MAGIC = "DHKR".toByteArray(Charsets.US_ASCII)
    private const val HEADER_SIZE = 6

    /** The most a file may unpack to: a whole library is far less. */
    private const val MAX_JSON_BYTES = 16 * 1024 * 1024

    fun encode(content: DhikraContent): ByteArray {
        val json = JSONObject().apply {
            put("kind", content.kind.key)
            if (content.refs.isNotEmpty()) put("refs", JSONArray(content.refs))
            put("content", JSONObject(ProgramJson.encode(content.bundle)))
        }.toString()
        val out = ByteArrayOutputStream()
        out.write(MAGIC)
        out.write(VERSION)
        out.write(content.kind.code)
        GZIPOutputStream(out).use { it.write(json.encodeToByteArray()) }
        return out.toByteArray()
    }

    /** Whether [bytes] start like a Dhikra file. */
    fun isDhikraFile(bytes: ByteArray): Boolean =
        bytes.size >= HEADER_SIZE && MAGIC.indices.all { bytes[it] == MAGIC[it] }

    /**
     * Reads a Dhikra file — or a program file of an earlier version (plain JSON). Throws
     * [ProgramFormatException] when it is neither, or is damaged.
     */
    fun decode(bytes: ByteArray): DhikraContent {
        if (!isDhikraFile(bytes)) {
            // An earlier version's program file.
            val text = bytes.decodeToString().trimStart('﻿', ' ', '\n', '\r', '\t')
            if (!text.startsWith("{")) throw ProgramFormatException("Not a Dhikra file")
            return DhikraContent(DhikraKind.PROGRAM, ProgramJson.decode(text))
        }
        val version = bytes[4].toInt() and 0xFF
        if (version > VERSION) throw ProgramFormatException("Made by a newer version of the app ($version)")
        val kind = DhikraKind.fromCode(bytes[5].toInt() and 0xFF) ?: throw ProgramFormatException("Unknown content")
        val json = try {
            GZIPInputStream(ByteArrayInputStream(bytes, HEADER_SIZE, bytes.size - HEADER_SIZE)).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > MAX_JSON_BYTES) throw ProgramFormatException("Too large")
                }
                out.toByteArray().decodeToString()
            }
        } catch (e: java.io.IOException) {
            throw ProgramFormatException("Damaged file", e)
        }
        return try {
            val root = JSONObject(json)
            val refs = root.optJSONArray("refs")?.let { array -> (0 until array.length()).map { array.getString(it) } }.orEmpty()
            val content = root.optJSONObject("content") ?: throw ProgramFormatException("Missing content")
            DhikraContent(kind, ProgramJson.decode(content.toString()), refs.distinct())
        } catch (e: org.json.JSONException) {
            throw ProgramFormatException("Invalid content", e)
        }
    }

    // ---- What is put in a file

    /** A program with only the library texts, groups and subsections it reads. */
    fun program(program: Program, library: Library): DhikraContent =
        DhikraContent(DhikraKind.PROGRAM, ProgramBundle(program, library.readBy(program)))

    /**
     * Texts and groups listed by [refs] ([Favourites] references; the reminders' entry ids as
     * "entry:<id>"), with the texts the groups read. References to what [library] no longer holds
     * are left out.
     */
    fun items(kind: DhikraKind, refs: List<String>, library: Library, name: String = ""): DhikraContent {
        val kept = refs.filter { ref ->
            val id = ref.substringAfter(':')
            if (ref.startsWith("group:")) library.group(id) != null else library.entry(id) != null
        }
        val groups = kept.filter { it.startsWith("group:") }.mapNotNull { library.group(it.substringAfter(':')) }
        val entryIds = kept.filter { it.startsWith("entry:") }.map { it.substringAfter(':') } + groups.flatMap { g -> g.items.map { it.entryId } }
        val entries = entryIds.distinct().mapNotNull(library::entry)
        return DhikraContent(kind, ProgramBundle(Program(name = name), Library(entries, groups)), kept)
    }
}

/** What of this library [program] reads: the texts and groups of its steps, and of the subsections they read. */
fun Library.readBy(program: Program): Library {
    val steps = program.sections.flatMap { it.items }
    val blocks = steps.filter { it.isBlock }.map { it.blockId }.distinct().mapNotNull(::block)
    val all = steps + blocks.flatMap { it.items }
    val groups = all.filter { it.type.isContent && it.groupId.isNotEmpty() }.map { it.groupId }.distinct().mapNotNull(::group)
    val entryIds = all.filter { it.type.isContent && it.entryId.isNotEmpty() }.map { it.entryId } + groups.flatMap { g -> g.items.map { it.entryId } }
    return Library(entries = entryIds.distinct().mapNotNull(::entry), groups = groups, blocks = blocks)
}
