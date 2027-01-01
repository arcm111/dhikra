package io.github.arcm111.dhikra.data

/** How a text or group of a file stands against the library on the phone. */
enum class ImportStatus {
    /** Not in the library: it is added. */
    NEW,

    /** Already in the library, the same: nothing to do. */
    SAME,

    /** In the library under the same id, but different: the user keeps theirs, or takes the file's. */
    CONFLICT,

    /** Not in the library by id, but the library has the same text: the library's is used. */
    SIMILAR,
}

/**
 * A text or group of a file to import: its reference ("entry:<id>" or "group:<id>"), what it is,
 * how it stands against the library ([status]), and for a [ImportStatus.CONFLICT] or
 * [ImportStatus.SIMILAR], the library's own (its reference and title).
 */
data class ImportItem(
    val ref: String,
    val type: ItemType,
    val title: String,
    val status: ImportStatus,
    val existingRef: String? = null,
    val existingTitle: String? = null,
    /** For a group: how many texts it reads. */
    val texts: Int = 0,
) {
    val isGroup: Boolean get() = ref.startsWith("group:")
}

/**
 * A file read and checked against the phone's library, waiting for the user's word: what it brings
 * ([items], each text and group with how it stands) and, for a program, the program itself.
 */
data class ImportReview(val content: DhikraContent, val items: List<ImportItem>) {
    val kind: DhikraKind get() = content.kind
    val conflicts: List<ImportItem> get() = items.filter { it.status == ImportStatus.CONFLICT }
    fun count(status: ImportStatus): Int = items.count { it.status == status }

    companion object {
        /**
         * Checks [content] (its Quran passages' text already filled in) against [library]: each text and
         * group is new, the same as the library's, in conflict with it (same id, different content), or
         * similar to one of the library's under another id (the same words, or the same texts in a group).
         */
        fun of(content: DhikraContent, library: Library): ImportReview {
            val incoming = content.library
            val entries = incoming.entries.map { entry ->
                val existing = library.entry(entry.id)
                val similar = if (existing == null) library.ofType(entry.type).firstOrNull { it.sameWordsAs(entry) } else null
                ImportItem(
                    ref = Favourites.entry(entry.id),
                    type = entry.type,
                    title = entry.title.ifBlank { entry.text.take(40) },
                    status = when {
                        existing == null && similar != null -> ImportStatus.SIMILAR
                        existing == null -> ImportStatus.NEW
                        existing.sameAs(entry) -> ImportStatus.SAME
                        else -> ImportStatus.CONFLICT
                    },
                    existingRef = (existing ?: similar)?.let { Favourites.entry(it.id) },
                    existingTitle = (existing ?: similar)?.title,
                )
            }
            // A group's texts as the library would have them once the similar ones are taken as its own.
            val entryIdOf = entries.filter { it.status == ImportStatus.SIMILAR }
                .associate { it.ref.substringAfter(':') to it.existingRef!!.substringAfter(':') }
            val groups = incoming.groups.map { group ->
                val mapped = group.copy(items = group.items.map { it.copy(entryId = entryIdOf[it.entryId] ?: it.entryId) })
                val existing = library.group(group.id)
                val similar = if (existing == null) library.groupsOfType(group.type).firstOrNull { it.items == mapped.items } else null
                ImportItem(
                    ref = Favourites.group(group.id),
                    type = group.type,
                    title = group.title,
                    status = when {
                        existing == null && similar != null -> ImportStatus.SIMILAR
                        existing == null -> ImportStatus.NEW
                        existing.copy(id = mapped.id) == mapped -> ImportStatus.SAME
                        else -> ImportStatus.CONFLICT
                    },
                    existingRef = (existing ?: similar)?.let { Favourites.group(it.id) },
                    existingTitle = (existing ?: similar)?.title,
                    texts = group.items.size,
                )
            }
            return ImportReview(content, entries + groups)
        }
    }

    /**
     * What importing adds to [library] and how the file's references read once imported: new texts
     * and groups added; conflicts kept as the library has them, unless their reference is in
     * [takeTheirs]; similar ones read as the library's own. [Applied.content] is the file with its
     * references (in groups, program steps and lists) moved to the ones kept.
     */
    fun apply(library: Library, takeTheirs: Set<String>): Applied {
        val incoming = content.library
        val remap = items.filter { it.status == ImportStatus.SIMILAR }.associate { it.ref to it.existingRef!! }
        fun entryId(id: String) = remap[Favourites.entry(id)]?.substringAfter(':') ?: id
        fun groupId(id: String) = remap[Favourites.group(id)]?.substringAfter(':') ?: id
        val statusOf = items.associate { it.ref to it.status }
        fun brought(ref: String): Boolean = when (statusOf[ref]) {
            ImportStatus.NEW -> true
            ImportStatus.CONFLICT -> ref in takeTheirs
            else -> false
        }
        val entries = incoming.entries.filter { brought(Favourites.entry(it.id)) }
        val groups = incoming.groups
            .filter { brought(Favourites.group(it.id)) }
            .map { g -> g.copy(items = g.items.map { it.copy(entryId = entryId(it.entryId)) }) }
        val blocks = incoming.blocks.map { block -> block.copy(items = block.items.map { it.remapped(::entryId, ::groupId) }) }
        val program = content.bundle.program.let { p ->
            p.copy(
                sections = p.sections.map { s -> s.copy(items = s.items.map { it.remapped(::entryId, ::groupId) }) },
                templates = p.templates.map { t -> t.copy(section = t.section.copy(items = t.section.items.map { it.remapped(::entryId, ::groupId) })) },
            )
        }
        val refs = content.refs.map { remap[it] ?: it }.distinct()
        val added = Library(entries, groups, blocks)
        return Applied(
            library = library.merge(added),
            content = content.copy(bundle = ProgramBundle(program, library.merge(added)), refs = refs),
        )
    }

    /** The library once imported into, and the file's content reading what was kept. */
    data class Applied(val library: Library, val content: DhikraContent)
}

private fun ProgramItem.remapped(entryId: (String) -> String, groupId: (String) -> String): ProgramItem = copy(
    entryId = if (this.entryId.isNotEmpty()) entryId(this.entryId) else this.entryId,
    groupId = if (this.groupId.isNotEmpty()) groupId(this.groupId) else this.groupId,
)

/** The same text: all its fields but its id. */
// (Filed under another category, or none, it is the same text: the library's category stays.)
private fun LibraryEntry.sameAs(other: LibraryEntry): Boolean = copy(id = other.id, category = other.category) == other

/** The same words read (a Quran passage: the same ayat), whatever its title. */
private fun LibraryEntry.sameWordsAs(other: LibraryEntry): Boolean = when {
    quran != null || other.quran != null -> quran != null && quran == other.quran
    else -> ArabicText.searchKey(text) == ArabicText.searchKey(other.text) && text.isNotBlank()
}
