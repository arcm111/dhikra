package io.github.arcm111.dhikra.data

/** What the section editor's panel lists: everything, one collection, the groups or the subsections. */
enum class StepFilter(val type: ItemType? = null) {
    ALL, QURAN(ItemType.QURAN), DUA(ItemType.DUA), DHIKR(ItemType.DHIKR), GROUPS, BLOCKS
}

/** A drawer of the section editor: one collection's texts, the groups (of one collection), or the subsections. */
enum class DrawerKind(val type: ItemType? = null) {
    QURAN(ItemType.QURAN), DHIKR(ItemType.DHIKR), DUA(ItemType.DUA), GROUP, BLOCK
}

/** Something the section editor's panel can add to a section. */
sealed interface StepSource {
    /** Tells it apart in the list and in the basket. */
    val key: String
    val title: String

    /** A single text, said [count] times unless told otherwise; [outside] while it is not in the library yet. */
    data class Text(val entry: LibraryEntry, val count: Int = 1, val outside: Boolean = false) : StepSource {
        override val key get() = "entry:${entry.id}"
        override val title get() = entry.title.ifBlank { entry.text }
    }

    data class Group(val group: LibraryGroup) : StepSource {
        override val key get() = "group:${group.id}"
        override val title get() = group.title
    }

    data class Block(val block: LibraryBlock) : StepSource {
        override val key get() = "block:${block.id}"
        override val title get() = block.title
    }

    /** A task written in a program (tasks have no library): added as a copy of [item]. */
    data class Task(val item: ProgramItem) : StepSource {
        override val key get() = "task:${item.title.trim()}"
        override val title get() = item.title
    }
}

/** What a search of the panel found, by where it comes from. */
data class StepResults(
    val library: List<StepSource> = emptyList(),
    val hisn: List<StepSource.Text> = emptyList(),
    val surahs: List<StepSource.Text> = emptyList(),
) {
    /** A surah asked for by its name or number, not to be lost under the texts that mention it. */
    val surahsFirst: Boolean get() = surahs.size in 1..FEW

    val isEmpty: Boolean get() = library.isEmpty() && hisn.isEmpty() && surahs.isEmpty()

    private companion object {
        const val FEW = 3
    }
}

/**
 * The quick search of the section editor: the [library] first, then the texts of Hisn al-Muslim
 * ([hisn], as the library entries they would become, said so many times each), then whole surahs
 * ([surahs], likewise). What the library already has is not listed twice. The words are prepared
 * once, so each letter typed only looks them up.
 */
class StepSearch(
    library: Library,
    hisn: List<StepSource.Text> = emptyList(),
    surahs: List<Pair<Surah, StepSource.Text>> = emptyList(),
) {
    private class Indexed<T>(val source: T, val type: ItemType?, val title: String, val words: String)

    private val hisnCounts = hisn.associate { it.entry.id to it.count }

    private val own: List<Indexed<StepSource>> = buildList {
        ItemType.CONTENT.forEach { type ->
            library.groupsOfType(type).forEach { group ->
                val texts = group.items.mapNotNull { library.entry(it.entryId)?.title }.joinToString(" ")
                add(indexed(StepSource.Group(group), type, group.title, group.description + " " + texts))
            }
            library.ofType(type).forEach { entry ->
                val source = StepSource.Text(entry, count = hisnCounts[entry.id] ?: 1)
                add(indexed(source, type, entry.title, entry.description + " " + entry.text))
            }
        }
        library.blocks.sortedBy { ArabicText.searchKey(it.title) }.forEach { add(indexed(StepSource.Block(it), null, it.title, "")) }
    }

    private val ownTexts = library.entries.filter { !it.reminder }.mapTo(hashSetOf()) { ArabicText.matchKey(it.text) }

    private val hisnTexts = hisn
        .filter { library.entry(it.entry.id) == null && ArabicText.matchKey(it.entry.text) !in ownTexts }
        .map { indexed(it, it.entry.type, it.entry.title, it.entry.description + " " + it.entry.text) }

    /** The library's own text of a whole surah stands for it. */
    private val surahTexts: List<Pair<Surah, StepSource.Text>> = surahs.map { (surah, source) ->
        val owned = library.entries.firstOrNull { it.quran == source.entry.quran && !it.reminder }
        surah to if (owned != null) StepSource.Text(owned) else source.withFreeId(library)
    }

    fun find(query: String, filter: StepFilter): StepResults {
        val words = ArabicText.searchKey(query).split(' ').filter { it.isNotEmpty() }
        val library = own.filter { item ->
            when (filter) {
                StepFilter.ALL -> true
                StepFilter.GROUPS -> item.source is StepSource.Group
                StepFilter.BLOCKS -> item.source is StepSource.Block
                else -> item.type == filter.type
            }
        }.ranked(words)
        // With nothing typed, the list is the library's — and the collection's, when one is chosen.
        if (filter == StepFilter.GROUPS || filter == StepFilter.BLOCKS || (words.isEmpty() && filter == StepFilter.ALL)) {
            return StepResults(library)
        }
        val listed = library.mapTo(hashSetOf()) { it.key }
        return StepResults(
            library = library,
            hisn = hisnTexts.filter { filter.type == null || it.type == filter.type }.ranked(words),
            surahs = if (filter.type != null && filter.type != ItemType.QURAN) emptyList()
            else surahTexts.filter { (surah, source) -> source.key !in listed && QuranReading.matches(surah, query) }.map { it.second },
        )
    }

    /**
     * What the drawer [kind] lists: the library's own, in alphabetical order ([ArabicText.titleOrder]);
     * for a collection's texts, then Hisn al-Muslim's of that collection in the book's order, and for
     * the Quran the surahs in the mushaf's. Only those holding every word of [query]. The groups are
     * those of the collection [groupType].
     */
    fun drawer(query: String, kind: DrawerKind, groupType: ItemType = ItemType.DHIKR): StepResults {
        val words = ArabicText.searchKey(query).split(' ').filter { it.isNotEmpty() }
        val library = own.filter { item ->
            when (kind) {
                DrawerKind.GROUP -> item.source is StepSource.Group && item.type == groupType
                DrawerKind.BLOCK -> item.source is StepSource.Block
                else -> item.source is StepSource.Text && item.type == kind.type
            }
        }.matching(words).map { it.source }.sortedWith(compareBy(ArabicText.titleOrder) { it.title })
        if (kind.type == null) return StepResults(library)
        val listed = library.mapTo(hashSetOf()) { it.key }
        return StepResults(
            library = library,
            hisn = hisnTexts.filter { it.type == kind.type }.matching(words).map { it.source },
            surahs = if (kind != DrawerKind.QURAN) emptyList()
            else surahTexts.filter { (surah, source) -> source.key !in listed && (words.isEmpty() || QuranReading.matches(surah, query)) }
                .map { it.second },
        )
    }

    /** Those holding every one of [words], in their title or (unless they make a number) their words. */
    private fun <T> List<Indexed<T>>.matching(words: List<String>): List<Indexed<T>> {
        if (words.isEmpty()) return this
        val number = words.joinToString(" ").all { it.isDigit() || it == ' ' }
        return filter { item -> words.all { it in item.title || (!number && it in item.words) } }
    }

    /** Those holding every one of [words], the ones titled so first; all of them when nothing is typed. */
    private fun <T> List<Indexed<T>>.ranked(words: List<String>): List<T> {
        if (words.isEmpty()) return map { it.source }
        val phrase = words.joinToString(" ")
        // A number is a surah's, or in a title: not one of the references among the words.
        val number = phrase.all { it.isDigit() || it == ' ' }
        return filter { item -> words.all { it in item.title || (!number && it in item.words) } }
            .sortedBy { item ->
                when {
                    item.title.startsWith(phrase) -> 0
                    phrase in item.title -> 1
                    words.all { it in item.title } -> 2
                    else -> 3
                }
            }
            .map { it.source }
    }

    private companion object {
        fun <T> indexed(source: T, type: ItemType?, title: String, words: String) =
            Indexed(source, type, ArabicText.searchKey(title), ArabicText.searchKey(words))

        /** The library may have a text under this id that has since been changed to other ayat: never replaced. */
        fun StepSource.Text.withFreeId(library: Library): StepSource.Text {
            if (library.entry(entry.id) == null) return this
            val id = generateSequence(2) { it + 1 }.map { "${entry.id}_$it" }.first { library.entry(it) == null }
            return copy(entry = entry.copy(id = id))
        }
    }
}
