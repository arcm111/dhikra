package io.github.arcm111.dhikra.data

import java.util.UUID
import java.util.TimeZone

/** The kind of element inside a program section. Each kind has its own visual style. */
enum class ItemType(val key: String) {
    /** A simple instruction to perform (e.g. "pray Duha"), checked off when done. */
    TASK("task"),

    /** A sub heading that groups the following items (e.g. "أذكار الصباح"). Not counted. */
    HEADING("heading"),
    DUA("dua"),
    DHIKR("dhikr"),
    QURAN("quran"),

    /**
     * A message among the steps (something to know, a warning, something important), only read:
     * not counted, never opened in the reader. Its kind is the step's [ProgramItem.kind].
     */
    NOTICE("notice");

    val isTrackable: Boolean get() = this != HEADING && this != NOTICE

    /** Texts that live in the library and are only referenced by the program. */
    val isContent: Boolean get() = this in CONTENT

    companion object {
        /** Library collections, in the order they are presented. */
        val CONTENT = listOf(QURAN, DUA, DHIKR)

        fun fromKey(key: String?): ItemType = entries.firstOrNull { it.key == key } ?: DUA
    }
}

/** A text of the user's library: a Quran passage, a dua or a dhikr. */
data class LibraryEntry(
    val id: String = newId(),
    val type: ItemType,
    val title: String,
    /** For a Quran passage ([quran]), its ayat filled in from the bundled Quran text. */
    val text: String,
    val description: String = "",
    /** Optional opening line shown above the text (Basmala, Isti'adha...). */
    val opening: String = "",
    /**
     * The ayat a Quran entry reads. Only this reference is stored: the [text] comes from the bundled
     * Quran text (see [withQuranText]) and is never edited. Null for the other collections, and for
     * Quran texts typed in before the Quran text was bundled.
     */
    val quran: QuranRef? = null,
    /**
     * A text of the random reminders: kept apart from the collections (and so from the program's
     * steps and groups), in the library's reminders.
     */
    val reminder: Boolean = false,
    /** What the text is about, a [LibraryCategory]'s key, as the user chose; empty when not said (see [shownCategory]). */
    val category: String = "",
) {
    /** The line shown above the text: the [opening] chosen, else the basmala of a passage opening its surah. */
    val displayOpening: String
        get() = opening.ifEmpty { if (quran?.opensWithBasmala == true) Quran.BASMALA else "" }
}

/** One text of a [LibraryGroup]: the library entry [entryId], read [count] times. */
data class GroupItem(val entryId: String, val count: Int = 1)

/**
 * Several texts of one collection read one after the other, e.g. «أدعية الحمد والشكر». The texts
 * stay single library entries (of the group's [type]); the group lists them in order, each with
 * its own repeat count.
 */
data class LibraryGroup(
    val id: String = newId(),
    val type: ItemType,
    val title: String,
    val description: String = "",
    val items: List<GroupItem> = emptyList(),
    /**
     * How many of the texts must be read for the group to be done, the reader choosing which (e.g.
     * any 2 of 5); 0 when all of them are required.
     */
    val required: Int = 0,
) {
    fun contains(entryId: String): Boolean = items.any { it.entryId == entryId }

    /** Whether only some of the texts are required: [required] of them, at the reader's choice. */
    val isChoice: Boolean get() = required in 1 until items.size

    /** The number of texts needed: [required], or all of them. */
    val needed: Int get() = if (isChoice) required else items.size
}

/**
 * A subsection kept in the library to be read by several sections, e.g. «أوراد بعد الصلاة» after
 * every prayer: its [title] — shown as a heading — then its [items], steps like a section's
 * (texts, groups, tasks, messages). A section reads it with one step ([ProgramItem.blockId]).
 */
data class LibraryBlock(
    val id: String = newId(),
    val title: String,
    val items: List<ProgramItem> = emptyList(),
)

/**
 * A section to start new ones from: its title, icon, description and steps, kept as a [section]
 * with no time (a section made from it takes the time of the place it is added to). A prayer
 * template ([forPrayer]), the after-prayer adhkar for one, begins with the prayer itself, a task that
 * stays first (see [withPrayerFirst]); a section made from it under a prayer gets that prayer's.
 * Any other («أذكار الصباح») is the steps alone.
 */
data class SectionTemplate(val section: ProgramSection, val forPrayer: Boolean) {
    val id: String get() = section.id
}

/**
 * The four collections (Quran, hadith, dua, dhikr) the daily program picks its texts from: single
 * texts ([entries]) and [groups] of them.
 */
data class Library(
    val entries: List<LibraryEntry> = emptyList(),
    val groups: List<LibraryGroup> = emptyList(),
    /** Subsections: a title and its steps, read by the sections of the programs that use them. */
    val blocks: List<LibraryBlock> = emptyList(),
) {
    private val byId: Map<String, LibraryEntry> by lazy { entries.associateBy { it.id } }
    private val groupsById: Map<String, LibraryGroup> by lazy { groups.associateBy { it.id } }
    private val blocksById: Map<String, LibraryBlock> by lazy { blocks.associateBy { it.id } }

    fun block(id: String): LibraryBlock? = blocksById[id]

    /** Adds or replaces [block]. */
    fun upsertBlock(block: LibraryBlock): Library {
        val index = blocks.indexOfFirst { it.id == block.id }
        return copy(blocks = if (index < 0) blocks + block else blocks.toMutableList().also { it[index] = block })
    }

    /** Removes a subsection; the steps that read it then read nothing. */
    fun removeBlock(blockId: String): Library = copy(blocks = blocks.filterNot { it.id == blockId })

    fun entry(id: String): LibraryEntry? = byId[id]

    fun group(id: String): LibraryGroup? = groupsById[id]

    /**
     * The texts of the collection [type] (not the reminders', kept apart: see [reminders]), by
     * title (alphabetical, whatever the marks and hamza forms).
     */
    fun ofType(type: ItemType): List<LibraryEntry> =
        entries.filter { it.type == type && !it.reminder }.sortedBy { ArabicText.searchKey(it.title) }

    /**
     * The texts of the random reminders, of any collection: the Quran's in the mushaf's order (they
     * are titled by surah and ayat), then the others by title.
     */
    val reminders: List<LibraryEntry>
        // The Quran's ayat only: texts of the other collections marked before are left out.
        get() = entries.filter { it.reminder && it.type == ItemType.QURAN }.sortedWith(
            compareBy<LibraryEntry>({ it.quran == null }, { it.quran?.sura }, { it.quran?.from }, { it.quran?.word })
                .thenBy { ArabicText.searchKey(it.title) }
        )

    /** The groups of the collection [type], by title. */
    fun groupsOfType(type: ItemType): List<LibraryGroup> =
        groups.filter { it.type == type }.sortedBy { ArabicText.searchKey(it.title) }

    /** The groups that read the entry [entryId]. */
    fun groupsWith(entryId: String): List<LibraryGroup> = groups.filter { it.contains(entryId) }

    fun upsert(entry: LibraryEntry): Library {
        val index = entries.indexOfFirst { it.id == entry.id }
        return copy(
            entries = if (index < 0) entries + entry
            else entries.toMutableList().also { it[index] = entry }
        )
    }

    /** Removes an entry, and takes it out of the groups that read it and the subsections' steps. */
    fun remove(entryId: String): Library = copy(
        entries = entries.filterNot { it.id == entryId },
        groups = groups.map { group ->
            if (group.contains(entryId)) group.copy(items = group.items.filterNot { it.entryId == entryId })
            else group
        },
        blocks = blocks.withoutSteps { it.type.isContent && it.entryId == entryId },
    )

    /** The subsections with the steps [gone] accepts taken out. */
    private fun List<LibraryBlock>.withoutSteps(gone: (ProgramItem) -> Boolean): List<LibraryBlock> =
        map { block -> if (block.items.any(gone)) block.copy(items = block.items.filterNot(gone)) else block }

    /** Adds or replaces [group]; a new one goes right after the group [after] when given, else last. */
    fun upsertGroup(group: LibraryGroup, after: String? = null): Library {
        val index = groups.indexOfFirst { it.id == group.id }
        if (index >= 0) return copy(groups = groups.toMutableList().also { it[index] = group })
        val anchor = after?.let { id -> groups.indexOfFirst { it.id == id } } ?: -1
        return copy(groups = if (anchor < 0) groups + group else groups.toMutableList().also { it.add(anchor + 1, group) })
    }

    /**
     * A copy of the group [groupId] under a fresh id and the [title] given, placed right after it;
     * null when there is no such group.
     */
    fun duplicateGroup(groupId: String, title: (String) -> String): Pair<Library, LibraryGroup>? {
        val group = group(groupId) ?: return null
        val copy = group.copy(id = newId(), title = title(group.title))
        return upsertGroup(copy, after = groupId) to copy
    }

    /** Removes a group, and the subsections' steps that read it; its texts stay in the library. */
    fun removeGroup(groupId: String): Library = copy(
        groups = groups.filterNot { it.id == groupId },
        blocks = blocks.withoutSteps { it.type.isContent && it.groupId == groupId },
    )

    /** Adds [other]'s entries and groups, replacing the ones that share an id. */
    fun merge(other: Library): Library {
        val withEntries = other.entries.fold(this) { library, entry -> library.upsert(entry) }
        val withGroups = other.groups.fold(withEntries) { library, group -> library.upsertGroup(group) }
        return other.blocks.fold(withGroups) { library, block -> library.upsertBlock(block) }
    }
}

/**
 * A step of the program. Quran / hadith / dua / dhikr steps only reference a [LibraryEntry]
 * ([entryId]) and add how many times to read it, or a [LibraryGroup] ([groupId]); tasks and
 * headings carry their own text.
 */
data class ProgramItem(
    val id: String = newId(),
    val type: ItemType,
    val title: String = "",
    val text: String = "",
    /** Filled in from the library entry when the program is resolved for display. */
    val opening: String = "",
    /** How many times the item should be read. */
    val count: Int = 1,
    /** Filled in from the library entry's description when resolved for display. */
    val source: String = "",
    /** Free note: virtue, instructions... */
    val note: String = "",
    /** The referenced library entry, for content steps reading a single text. */
    val entryId: String = "",
    /** The referenced library group, for content steps reading a group of texts. */
    val groupId: String = "",
    /**
     * Filled in from the library group when resolved for display: one item per text of the group,
     * each tracked on its own (its id is this step's id, a slash and the entry id).
     */
    val members: List<ProgramItem> = emptyList(),
    /**
     * Filled in from the library group when resolved: how many of its texts must be read for the
     * step to be done, the reader choosing which (e.g. 2 of 5); 0 for all of them.
     */
    val choose: Int = 0,
    /** For a [ItemType.NOTICE] step: how its message reads (information, warning, important). */
    val kind: NoticeKind = NoticeKind.INFO,
    /** For a [ItemType.TASK] step: how to do it, one instruction a line, in order. */
    val instructions: List<String> = emptyList(),
    /**
     * The library subsection ([LibraryBlock]) this step reads: a [ItemType.HEADING] step that stands
     * for the subsection's title and all its steps.
     */
    val blockId: String = "",
) {
    /** A [ItemType.NOTICE] step as the message it shows. */
    val asNotice: SectionNotice get() = SectionNotice(kind, text)

    val isGroup: Boolean get() = groupId.isNotEmpty()

    /** A step reading a library subsection ([blockId]). */
    val isBlock: Boolean get() = blockId.isNotEmpty()

    /**
     * This step as shown: resolved ([resolvedWith]); a subsection's step unfolds into its title (a
     * heading, the step's own id) and its steps — each tracked on its own in this section, its id
     * this step's id, a slash and the subsection step's id. A subsection gone reads nothing.
     */
    fun expandedWith(library: Library): List<ProgramItem> {
        if (!isBlock) return listOfNotNull(resolvedWith(library))
        val block = library.block(blockId) ?: return emptyList()
        return listOf(copy(type = ItemType.HEADING, title = block.title, text = "")) +
            block.items.mapNotNull { step -> step.copy(id = "$id/${step.id}").resolvedWith(library) }
    }

    /** A group step whose texts are a choice: only [choose] of them are needed. */
    val isChoice: Boolean get() = isGroup && choose in 1 until members.size

    /**
     * Number of completions needed for this item to be considered done; for a group, the number of
     * its texts (each one is done on its own).
     */
    val target: Int
        get() = when {
            type == ItemType.TASK -> 1
            type == ItemType.HEADING || type == ItemType.NOTICE -> 0
            isChoice -> choose
            isGroup -> members.size
            else -> count.coerceAtLeast(1)
        }

    val isRepeatable: Boolean get() = !isGroup && type != ItemType.TASK && type.isTrackable && count > 1

    /**
     * This step with its library text (or its group's texts) filled in, or null when what it reads
     * no longer exists.
     */
    fun resolvedWith(library: Library): ProgramItem? {
        if (!type.isContent) return this
        if (isGroup) {
            val group = library.group(groupId) ?: return null
            val members = group.items.mapNotNull { member ->
                library.entry(member.entryId)?.let { entry ->
                    ProgramItem(
                        id = "$id/${entry.id}",
                        type = entry.type,
                        title = entry.title,
                        text = entry.text,
                        opening = entry.displayOpening,
                        count = member.count,
                        source = entry.description,
                        entryId = entry.id,
                    )
                }
            }
            if (members.isEmpty()) return null
            return copy(
                type = group.type,
                title = group.title,
                source = group.description,
                members = members,
                choose = group.required,
            )
        }
        val entry = library.entry(entryId) ?: return null
        return copy(
            type = entry.type,
            title = entry.title,
            text = entry.text,
            opening = entry.displayOpening,
            source = entry.description,
        )
    }
}

/** A section's time tied to a prayer: [offsetMinutes] after (or, negative, before) [prayer]'s time. */
data class SectionAnchor(val prayer: Prayer, val offsetMinutes: Int = 0)

/** How a section's message reads: something to know, a warning, or something important. */
enum class NoticeKind(val key: String) {
    INFO("info"),
    WARNING("warning"),
    IMPORTANT("important");

    companion object {
        fun fromKey(key: String?): NoticeKind = entries.firstOrNull { it.key == key } ?: INFO
    }
}

/** A message at the top of a section: information, a warning or something important. */
data class SectionNotice(val kind: NoticeKind, val text: String)

data class ProgramSection(
    val id: String = newId(),
    val title: String,
    val icon: String = "🕌",
    /**
     * Daily reminder time as minutes from midnight, or null for no reminder. For a section tied to
     * a prayer ([anchor]) it is that time on the day the times were last known, and today's is set
     * from the day's prayer times ([withPrayerTimes]).
     */
    val reminderMinutes: Int? = null,
    val note: String = "",
    val items: List<ProgramItem> = emptyList(),
    /** The prayer the section's time follows, day by day; null for a fixed time. */
    val anchor: SectionAnchor? = null,
    /**
     * The clock a fixed [reminderMinutes] is read on: local, or Madinah's (then converted for the
     * day's schedule and reminders, see [inLocalClock]). Ignored for a section tied to a prayer.
     */
    val zone: SectionZone = SectionZone.LOCAL,
    /**
     * Messages of older files, shown above the steps. They are read into [ItemType.NOTICE] steps at
     * the top of [items] (see [ProgramJson]), so this stays empty once loaded.
     */
    val notices: List<SectionNotice> = emptyList(),
) {
    val trackableItems: List<ProgramItem> get() = items.filter { it.type.isTrackable }

    /** This section at its time on the day of [timetable]: a section tied to a prayer moves with it. */
    fun withPrayerTimes(timetable: PrayerTimetable?): ProgramSection {
        val anchor = anchor ?: return this
        val prayerTime = timetable?.at(anchor.prayer) ?: return this
        return copy(reminderMinutes = Math.floorMod(prayerTime + anchor.offsetMinutes, 24 * 60))
    }

    /** True when this section's time is a fixed time on Madinah's clock. */
    val onMadinahClock: Boolean get() = zone == SectionZone.MADINAH && anchor == null && reminderMinutes != null

    /** This section with a Madinah-clock time read on [local]'s clock at [now], for the day's schedule. */
    fun inLocalClock(local: TimeZone, now: Long = System.currentTimeMillis()): ProgramSection =
        if (!onMadinahClock) this else copy(reminderMinutes = SectionClock.madinahToLocal(reminderMinutes!!, local, now))
}

data class Program(
    val name: String,
    val sections: List<ProgramSection> = emptyList(),
    /** Tells the user's programs apart; not part of exported files. */
    val id: String = newId(),
    /** The sections new ones can start from (not sections of the day themselves). */
    val templates: List<SectionTemplate> = emptyList(),
) {
    val itemCount: Int get() = sections.sumOf { it.trackableItems.size }

    /** The ids of every section and step: today's progress and the reminders are keyed by them. */
    val ids: Set<String>
        get() = sections.flatMapTo(mutableSetOf()) { section -> section.items.map { it.id } + section.id }

    /**
     * This program with a fresh id for each section and step whose id is in [taken] (or repeated
     * within the program), so it can sit next to other programs without sharing their progress.
     */
    fun withIdsOutside(taken: Set<String>): Program {
        val used = taken.toMutableSet()
        fun fresh(id: String): String = (if (id in used) newId() else id).also { used += it }
        return copy(
            sections = sections.map { section ->
                section.copy(id = fresh(section.id), items = section.items.map { it.copy(id = fresh(it.id)) })
            },
            templates = templates.map { it.copy(section = it.section.copy(id = fresh(it.section.id), items = it.section.items.map { item -> item.copy(id = fresh(item.id)) })) },
        )
    }

    /** A copy named [name], its templates too, with fresh ids throughout: its progress is its own. */
    fun duplicate(name: String): Program =
        copy(id = newId(), name = name).withIdsOutside(ids + templates.flatMap { t -> t.section.items.map { it.id } + t.id })

    fun template(id: String?): SectionTemplate? = templates.firstOrNull { it.id == id }

    /** Adds the template, or replaces the one of its id. */
    fun upsertTemplate(template: SectionTemplate): Program {
        val index = templates.indexOfFirst { it.id == template.id }
        return copy(templates = if (index < 0) templates + template else templates.toMutableList().also { it[index] = template })
    }

    fun removeTemplate(id: String): Program = copy(templates = templates.filterNot { it.id == id })

    /** The steps of the sections and of the templates: what reads the library. */
    private val allSteps: List<ProgramItem> get() = sections.flatMap { it.items } + templates.flatMap { it.section.items }

    fun section(id: String?): ProgramSection? = sections.firstOrNull { it.id == id }

    /** The sections tied to a prayer at their times on the day of [timetable]. */
    /**
     * The program as the day's schedule: sections tied to a prayer at [timetable]'s times, and
     * Madinah-clock times read on the local clock ([local], else the timetable city's, else the
     * device's).
     */
    fun withPrayerTimes(timetable: PrayerTimetable?, local: TimeZone? = null, now: Long = System.currentTimeMillis()): Program {
        val anchored = timetable != null && sections.any { it.anchor != null }
        val madinah = sections.any { it.onMadinahClock }
        if (!anchored && !madinah) return this
        val zone = local ?: timetable?.city?.timeZone?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        return copy(sections = sections.map { it.withPrayerTimes(timetable).inLocalClock(zone, now) })
    }

    /** The program as displayed: library texts filled in, dangling references dropped. */
    fun resolvedWith(library: Library): Program = copy(
        sections = sections.map { section ->
            section.copy(items = section.items.flatMap { it.expandedWith(library) })
        }
    )

    /** How many steps read the library entry [entryId] on its own (not through a group). */
    fun usages(entryId: String): Int = allSteps.count { it.type.isContent && it.entryId == entryId }

    /** How many steps read the library group [groupId]. */
    fun groupUsages(groupId: String): Int = allSteps.count { it.type.isContent && it.groupId == groupId }

    /**
     * Whether [entryId] is read by a step, on its own or through one of [library]'s groups — in a
     * section or in a subsection a section reads.
     */
    fun reads(entryId: String, library: Library): Boolean =
        usages(entryId) > 0 || library.groupsWith(entryId).any { readsGroup(it.id, library) } ||
            blocksRead(library).any { block -> block.items.any { it.type.isContent && it.entryId == entryId } }

    /** Whether the group [groupId] is read by a step, in a section or in a subsection a section reads. */
    fun readsGroup(groupId: String, library: Library): Boolean =
        groupUsages(groupId) > 0 || blocksRead(library).any { block -> block.items.any { it.groupId == groupId } }

    /** The sections, then the templates, that read the library subsection [blockId]. */
    fun blockPlaces(blockId: String): List<ProgramSection> =
        (sections + templates.map { it.section }).filter { place -> place.items.any { it.isBlock && it.blockId == blockId } }

    /** How many sections and templates read the library subsection [blockId]. */
    fun blockUsages(blockId: String): Int = blockPlaces(blockId).size

    /** The library subsections the sections and the templates read. */
    private fun blocksRead(library: Library): List<LibraryBlock> =
        allSteps.filter { it.isBlock }.map { it.blockId }.distinct().mapNotNull(library::block)

    /** Removes every step that references the library entry [entryId]. */
    fun withoutEntry(entryId: String): Program = withoutSteps { it.type.isContent && it.entryId == entryId }

    /** Removes every step that references the library group [groupId]. */
    fun withoutGroup(groupId: String): Program = withoutSteps { it.type.isContent && it.groupId == groupId }

    /** The steps [gone] accepts taken out of every section and template. */
    private fun withoutSteps(gone: (ProgramItem) -> Boolean): Program = copy(
        sections = sections.map { section -> section.copy(items = section.items.filterNot(gone)) },
        templates = templates.map { it.copy(section = it.section.copy(items = it.section.items.filterNot(gone))) },
    )

    fun upsertSection(section: ProgramSection): Program {
        val index = sections.indexOfFirst { it.id == section.id }
        return copy(
            sections = if (index < 0) sections + section
            else sections.toMutableList().also { it[index] = section }
        )
    }

    /**
     * A copy of the section [sectionId] — its steps included, each with a fresh id so its progress
     * and reminder are its own — right after it, titled by [title] (the original's when null).
     */
    fun duplicateSection(sectionId: String, title: ((String) -> String)? = null): Program {
        val index = sections.indexOfFirst { it.id == sectionId }
        if (index < 0) return this
        val original = sections[index]
        val copy = original.copy(
            id = newId(),
            title = title?.invoke(original.title) ?: original.title,
            items = original.items.map { it.copy(id = newId()) },
        )
        return copy(sections = sections.toMutableList().also { it.add(index + 1, copy) })
    }

    fun removeSection(sectionId: String): Program =
        copy(sections = sections.filterNot { it.id == sectionId })

    /**
     * The sections [before] (in the order shown: by time) put in the order [after] (the same ids): each
     * takes the time of the place it moved to (its prayer and offset, or fixed time and clock), so the
     * order shown is the new one; the program's own order follows (for sections of the same minute).
     */
    fun reorderSections(before: List<String>, after: List<String>): Program {
        if (before.size != after.size || before.toSet() != after.toSet()) return this
        val byId = sections.associateBy { it.id }
        val slots = before.map { byId[it] ?: return this }
        val moved = after.mapIndexed { i, id ->
            byId.getValue(id).copy(anchor = slots[i].anchor, reminderMinutes = slots[i].reminderMinutes, zone = slots[i].zone)
        }
        val ids = before.toSet()
        val positions = sections.indices.filter { sections[it].id in ids }
        val out = sections.toMutableList()
        positions.forEachIndexed { k, position -> out[position] = moved[k] }
        return copy(sections = out)
    }

    fun moveSection(sectionId: String, delta: Int): Program =
        copy(sections = sections.move(sections.indexOfFirst { it.id == sectionId }, delta))

    fun updateSection(sectionId: String, transform: (ProgramSection) -> ProgramSection): Program =
        copy(sections = sections.map { if (it.id == sectionId) transform(it) else it })

    fun upsertItem(sectionId: String, item: ProgramItem): Program = updateSection(sectionId) { s ->
        val index = s.items.indexOfFirst { it.id == item.id }
        s.copy(
            items = if (index < 0) s.items + item
            else s.items.toMutableList().also { it[index] = item }
        )
    }

    fun removeItem(sectionId: String, itemId: String): Program = updateSection(sectionId) { s ->
        s.copy(items = s.items.filterNot { it.id == itemId })
    }

    fun moveItem(sectionId: String, itemId: String, delta: Int): Program =
        updateSection(sectionId) { s ->
            s.copy(items = s.items.move(s.items.indexOfFirst { it.id == itemId }, delta))
        }

    /**
     * Moves the step [itemId] from the section [fromSectionId] to the end of [toSectionId]; the same
     * step (and id), so today's progress on it goes along.
     */
    fun moveItemToSection(fromSectionId: String, itemId: String, toSectionId: String): Program {
        if (fromSectionId == toSectionId) return this
        val item = section(fromSectionId)?.items?.firstOrNull { it.id == itemId } ?: return this
        if (section(toSectionId) == null) return this
        return removeItem(fromSectionId, itemId).updateSection(toSectionId) { it.copy(items = it.items + item) }
    }

    /** The step [itemId] of [sectionId] changed by [transform] (e.g. to read another library text). */
    fun updateItem(sectionId: String, itemId: String, transform: (ProgramItem) -> ProgramItem): Program =
        updateSection(sectionId) { s -> s.copy(items = s.items.map { if (it.id == itemId) transform(it) else it }) }

    fun duplicateItem(sectionId: String, itemId: String): Program = updateSection(sectionId) { s ->
        val index = s.items.indexOfFirst { it.id == itemId }
        if (index < 0) s
        else s.copy(items = s.items.toMutableList().also { it.add(index + 1, it[index].copy(id = newId())) })
    }
}

/** A program together with the library it references: what is stored, exported and shared. */
data class ProgramBundle(val program: Program, val library: Library) {
    /**
     * Deletes the subsection [blockId] from the library: the sections and templates that read it keep
     * its title and steps as their own, with the ids they were shown with ([ProgramItem.expandedWith]),
     * so today's progress on them stays.
     */
    fun withoutBlock(blockId: String): ProgramBundle {
        val block = library.block(blockId) ?: return this
        fun ProgramSection.unlinked() = copy(items = items.flatMap { item ->
            if (item.blockId != blockId) listOf(item)
            else listOf(item.copy(title = block.title, blockId = "")) + block.items.map { it.copy(id = "${item.id}/${it.id}") }
        })
        return ProgramBundle(
            program = program.copy(
                sections = program.sections.map { it.unlinked() },
                templates = program.templates.map { it.copy(section = it.section.unlinked()) },
            ),
            library = library.removeBlock(blockId),
        )
    }
}

/**
 * Everything the app stores: the user's [programs] and the one being followed ([activeId]). Each
 * program has its own library: editing one program's texts never changes another's (the built-in
 * program's stay as they came). [library] is the followed program's, [libraries] the others', by
 * program id. There is always at least one program.
 */
data class ProgramStore(
    val programs: List<Program>,
    val activeId: String,
    /** The followed program's own library. */
    val library: Library,
    /** The other programs' own libraries, by program id. */
    val libraries: Map<String, Library> = emptyMap(),
) {
    init {
        require(programs.isNotEmpty()) { "A store holds at least one program" }
    }

    /** The program being followed (the first one if [activeId] is unknown). */
    val active: Program get() = programs.firstOrNull { it.id == activeId } ?: programs.first()

    /** The active program with its library: what the screens and exports work on. */
    val bundle: ProgramBundle get() = ProgramBundle(active, library)

    /** The ids of every section and step of every program. */
    val ids: Set<String> get() = programs.flatMapTo(mutableSetOf()) { it.ids }

    /** The library of the program [programId]. */
    fun libraryOf(programId: String): Library =
        if (programId == active.id) library else libraries[programId] ?: Library()

    /** Every program's library, by program id. */
    val allLibraries: Map<String, Library>
        get() = programs.associate { it.id to libraryOf(it.id) }

    /** Each program's library changed by [transform] (with its program's id). */
    fun mapLibraries(transform: (String, Library) -> Library): ProgramStore = copy(
        library = transform(active.id, library),
        libraries = programs.filter { it.id != active.id }.associate { it.id to transform(it.id, libraryOf(it.id)) },
    )

    /** Replaces the active program and its library with [bundle]'s. */
    fun withBundle(bundle: ProgramBundle): ProgramStore = copy(
        programs = programs.map { if (it.id == active.id) bundle.program.copy(id = it.id) else it },
        library = bundle.library,
    )

    /** Adds [program] with its own [library] (or replaces the one with its id) and makes it the active one. */
    fun add(program: Program, library: Library): ProgramStore {
        val index = programs.indexOfFirst { it.id == program.id }
        return copy(
            programs = if (index < 0) programs + program
            else programs.toMutableList().also { it[index] = program },
            activeId = program.id,
            library = library,
            libraries = allLibraries - program.id,
        )
    }

    fun select(programId: String): ProgramStore =
        if (programs.any { it.id == programId }) {
            copy(activeId = programId, library = libraryOf(programId), libraries = allLibraries - programId)
        } else {
            this
        }

    /** Deletes a program (and its library), unless it is the last one; the first remaining one becomes active if needed. */
    fun remove(programId: String): ProgramStore {
        val remaining = programs.filterNot { it.id == programId }
        if (remaining.isEmpty() || remaining.size == programs.size) return this
        val others = allLibraries - programId
        val active = if (activeId == programId) remaining.first().id else active.id
        return ProgramStore(remaining, active, others[active] ?: Library(), others - active)
    }

    /**
     * This store with the app's built-in programs ([defaults], a newer version of them): a built-in
     * program already here is replaced by its new version, with its library; one not here yet is
     * added (the built-in ones stay together, in their order, where the first of them was). The user's own programs and their libraries, and the program being followed, stay as
     * they are. Section and step ids that would clash with another program's get fresh ones.
     */
    fun withDefaults(defaults: ProgramStore): ProgramStore {
        val builtIn = defaults.programs.mapTo(mutableSetOf()) { it.id }
        val taken = programs.filterNot { it.id in builtIn }.flatMapTo(mutableSetOf()) { it.ids }
        val fresh = defaults.programs.map { program -> program.withIdsOutside(taken).also { taken += it.ids } }
        val own = programs.filterNot { it.id in builtIn }
        // The user's programs before the first built-in one (all of them, when there is none yet).
        val before = programs.takeWhile { it.id !in builtIn }.size
        val merged = own.take(before) + fresh + own.drop(before)
        val libraries = allLibraries + defaults.programs.associate { it.id to defaults.libraryOf(it.id) }
        val active = if (merged.any { it.id == activeId }) activeId else defaults.activeId
        return ProgramStore(merged, active, libraries[active] ?: Library(), libraries - active)
    }

    /**
     * The built-in program [id] added from [defaults], after the other built-in ones (at the end,
     * without any), with its library, unless it is there already. The texts and groups it reads join
     * the other programs' libraries too, where they lack them; everything else stays as it is.
     */
    fun withAdded(id: String, defaults: ProgramStore): ProgramStore {
        val added = defaults.programs.firstOrNull { it.id == id } ?: return this
        val from = defaults.libraryOf(id)
        val groups = from.groups.filter { added.readsGroup(it.id, from) }
        val entries = from.entries.filter { added.reads(it.id, from) }
        val joined = mapLibraries { _, library ->
            library.copy(
                entries = library.entries + entries.filter { library.entry(it.id) == null },
                groups = library.groups + groups.filter { library.group(it.id) == null },
            )
        }
        if (programs.any { it.id == id }) return joined
        val builtIn = defaults.programs.mapTo(mutableSetOf()) { it.id }
        val at = programs.indexOfLast { it.id in builtIn }.let { if (it < 0) programs.size else it + 1 }
        val fresh = added.withIdsOutside(programs.flatMapTo(mutableSetOf()) { it.ids })
        return joined.copy(programs = programs.take(at) + fresh + programs.drop(at), libraries = joined.libraries + (id to from))
    }

    /**
     * The built-in programs ([defaults]') libraries with the built-in texts, groups and subsections
     * back as they came (kept, too, what was added to them): for a store whose one shared library
     * was edited through the user's own program.
     */
    fun withBuiltInTexts(defaults: ProgramStore): ProgramStore {
        val builtIn = defaults.programs.associate { it.id to defaults.libraryOf(it.id) }
        return mapLibraries { programId, library -> builtIn[programId]?.let(library::merge) ?: library }
    }

    /**
     * The texts picked for the random reminders before they had their own place ([ids]) made
     * reminders in each program's library: a text the program reads (or a group of it holds)
     * stays where it is and gets a reminder copy (id «…_reminder»); another one becomes a reminder.
     */
    fun withSeparateReminders(ids: Set<String>): ProgramStore = mapLibraries { programId, library ->
        val program = programs.firstOrNull { it.id == programId }
        ids.fold(library) { lib, id ->
            val entry = lib.entry(id)
            when {
                entry == null || entry.reminder -> lib
                program?.reads(id, lib) == true || lib.groupsWith(id).isNotEmpty() -> {
                    val copyId = id + REMINDER_COPY_SUFFIX
                    if (lib.entry(copyId) != null) lib else lib.upsert(entry.copy(id = copyId, reminder = true))
                }
                else -> lib.upsert(entry.copy(reminder = true))
            }
        }
    }

    /** Deletes a library entry of the followed program, with its steps that read it. */
    fun withoutEntry(entryId: String): ProgramStore = copy(
        programs = programs.map { if (it.id == active.id) it.withoutEntry(entryId) else it },
        library = library.remove(entryId),
    )

    /** Deletes a library group of the followed program, with its steps that read it. */
    fun withoutGroup(groupId: String): ProgramStore = copy(
        programs = programs.map { if (it.id == active.id) it.withoutGroup(groupId) else it },
        library = library.removeGroup(groupId),
    )
}

/** How many steps of these programs read the library entry [entryId] on its own. */
fun List<Program>.usages(entryId: String): Int = sumOf { it.usages(entryId) }

/** How many steps of these programs read the library group [groupId]. */
fun List<Program>.groupUsages(groupId: String): Int = sumOf { it.groupUsages(groupId) }

/**
 * How many steps deleting the entry [entryId] takes away: these programs' own, and those of
 * [library]'s subsections in each section or template that reads them (once when none does).
 */
fun List<Program>.stepsReadingEntry(entryId: String, library: Library): Int =
    usages(entryId) + blockSteps(library) { it.entryId == entryId }

/** How many steps deleting the group [groupId] takes away, counted as [stepsReadingEntry] does. */
fun List<Program>.stepsReadingGroup(groupId: String, library: Library): Int =
    groupUsages(groupId) + blockSteps(library) { it.groupId == groupId }

private fun List<Program>.blockSteps(library: Library, reads: (ProgramItem) -> Boolean): Int = library.blocks.sumOf { block ->
    block.items.count { it.type.isContent && reads(it) } * sumOf { it.blockUsages(block.id) }.coerceAtLeast(1)
}

/**
 * In how many places the entry [entryId] is read: steps of these programs, groups and steps of the
 * subsections of [library].
 */
fun List<Program>.entryPlaces(entryId: String, library: Library): Int =
    usages(entryId) + library.groupsWith(entryId).size +
        library.blocks.sumOf { block -> block.items.count { it.type.isContent && it.entryId == entryId } }

/** In how many steps the group [groupId] is read: these programs' and those of [library]'s subsections. */
fun List<Program>.groupPlaces(groupId: String, library: Library): Int =
    groupUsages(groupId) + library.blocks.sumOf { block -> block.items.count { it.groupId == groupId } }

/** Whether one of these programs reads [entryId], on its own or through a group. */
fun List<Program>.reads(entryId: String, library: Library): Boolean = any { it.reads(entryId, library) }

/** Whether one of these programs reads the group [groupId], in a section or a subsection. */
fun List<Program>.readsGroup(groupId: String, library: Library): Boolean = any { it.readsGroup(groupId, library) }

/** The end of a reminder copy's id: see [ProgramStore.withSeparateReminders]. */
const val REMINDER_COPY_SUFFIX = "_reminder"

/**
 * Whether the progress kept under [key] is of one of the steps [stepIds]: the step's own, or that of
 * something it reads («<step id>/…», a group's text or a subsection's step). A step's own id may hold
 * slashes too (see [ProgramBundle.withoutBlock]).
 */
fun isProgressOf(key: String, stepIds: Set<String>): Boolean =
    generateSequence(key) { it.substringBeforeLast('/', "").ifEmpty { null } }.any { it in stepIds }

fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

private fun <T> List<T>.move(index: Int, delta: Int): List<T> {
    val target = index + delta
    if (index !in indices || target !in indices) return this
    return toMutableList().also { list -> list.add(target, list.removeAt(index)) }
}
