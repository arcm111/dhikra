package io.github.arcm111.dhikra.data

/**
 * Which library texts and groups are the app's own originals, read-only in the library hub: those
 * of the built-in library ([DefaultProgram.library]) and the texts of Hisn al-Muslim kept in the
 * library ([HisnDatabase.entryId], "hisn_…"). They are not edited: copied ([copyOf]), the copy is
 * the user's own, to edit as they like.
 */
object LibraryLocks {
    private const val HISN_PREFIX = "hisn_"

    fun isLockedEntry(id: String, builtIn: Library = DefaultProgram.library()): Boolean =
        id.startsWith(HISN_PREFIX) || builtIn.entry(id) != null

    fun isLockedGroup(id: String, builtIn: Library = DefaultProgram.library()): Boolean = builtIn.group(id) != null

    /** A library reference ("entry:…" / "group:…") locked. */
    fun isLocked(ref: String, builtIn: Library = DefaultProgram.library()): Boolean {
        val id = ref.substringAfter(':')
        return if (ref.startsWith("group:")) isLockedGroup(id, builtIn) else isLockedEntry(id, builtIn)
    }

    /** [entry] as a new text of the user's own: a new id, its title marked a copy by [title], about the same thing. */
    fun copyOf(entry: LibraryEntry, title: (String) -> String): LibraryEntry =
        entry.copy(id = newId(), title = title(entry.title), category = entry.shownCategory?.key.orEmpty())

    /** [group] as a new group of the user's own (reading the same texts). */
    fun copyOf(group: LibraryGroup, title: (String) -> String): LibraryGroup = group.copy(id = newId(), title = title(group.title))
}
