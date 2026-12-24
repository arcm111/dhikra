package io.github.arcm111.dhikra.data

/** One thing picked to be added: what it is, and how many times it is said (a single text only). */
data class BasketItem(val source: StepSource, val count: Int) {
    /** A group's texts and a subsection's steps keep their own counts. */
    val hasCount: Boolean get() = source is StepSource.Text
}

/** Steps ready to be put in a section, and the texts, group and subsection they read that are new to the library. */
data class NewSteps(
    val items: List<ProgramItem>,
    val entries: List<LibraryEntry> = emptyList(),
    val groups: List<LibraryGroup> = emptyList(),
    val blocks: List<LibraryBlock> = emptyList(),
) {
    /** The ids of what adding these brings to the library. */
    val madeIds: Set<String> get() = (entries.map { it.id } + groups.map { it.id } + blocks.map { it.id }).toSet()
}

/**
 * What is picked in the section editor's panel before it is added together: each with its count, or
 * one count for all — as steps of their own or, when [grouped], as one: a group when they are all
 * texts of one collection, else a subsection, under one title.
 */
data class SectionBasket(val items: List<BasketItem> = emptyList(), val grouped: Boolean = false) {

    val isEmpty: Boolean get() = items.isEmpty()

    operator fun contains(key: String): Boolean = items.any { it.source.key == key }

    fun toggle(source: StepSource): SectionBasket =
        if (source.key in this) without(source.key)
        else copy(items = items + BasketItem(source, (source as? StepSource.Text)?.count ?: 1))

    fun without(key: String): SectionBasket = copy(items = items.filterNot { it.source.key == key }).tidied()

    fun withCount(key: String, count: Int): SectionBasket =
        copy(items = items.map { if (it.source.key == key && it.hasCount) it.copy(count = count.clamped()) else it })

    fun withCountForAll(count: Int): SectionBasket =
        copy(items = items.map { if (it.hasCount) it.copy(count = count.clamped()) else it })

    /** The count they all have; null when they differ, or none has one. */
    val sharedCount: Int? get() = items.filter { it.hasCount }.map { it.count }.distinct().singleOrNull()

    val hasCounts: Boolean get() = items.any { it.hasCount }

    /** A subsection can't be placed inside another. */
    val hasSubsection: Boolean get() = items.any { it.source is StepSource.Block }

    val canGroup: Boolean get() = items.size >= 2 && !hasSubsection

    /** Whether grouping makes a subsection: more than one collection, or a group among them. */
    val groupsAsSubsection: Boolean
        get() = items.any { it.source !is StepSource.Text } ||
            items.map { (it.source as StepSource.Text).entry.type }.distinct().size > 1

    private fun tidied(): SectionBasket = if (grouped && !canGroup) copy(grouped = false) else this

    /** The steps to add; a group or subsection made of them is titled [title]. */
    fun steps(title: String): NewSteps {
        val single = items.map { it.step() }
        val entries = items.mapNotNull { (it.source as? StepSource.Text)?.takeIf { text -> text.outside }?.entry }
        if (!grouped || !canGroup) return NewSteps(single, entries)
        if (groupsAsSubsection) {
            val block = LibraryBlock(title = title.trim(), items = single)
            return NewSteps(listOf(ProgramItem(type = ItemType.HEADING, blockId = block.id)), entries, blocks = listOf(block))
        }
        val group = LibraryGroup(
            type = (items.first().source as StepSource.Text).entry.type,
            title = title.trim(),
            items = items.map { GroupItem((it.source as StepSource.Text).entry.id, it.count) },
        )
        return NewSteps(listOf(ProgramItem(type = group.type, groupId = group.id)), entries, groups = listOf(group))
    }

    companion object {
        /** [source] alone, as its step. */
        fun single(source: StepSource): NewSteps = SectionBasket().toggle(source).steps(title = "")

        private fun Int.clamped(): Int = coerceIn(1, ProgramJson.MAX_COUNT)

        private fun BasketItem.step(): ProgramItem = when (source) {
            is StepSource.Text -> ProgramItem(type = source.entry.type, entryId = source.entry.id, count = count)
            is StepSource.Group -> ProgramItem(type = source.group.type, groupId = source.group.id)
            is StepSource.Block -> ProgramItem(type = ItemType.HEADING, blockId = source.block.id)
            is StepSource.Task -> source.item.copy(id = newId())
        }
    }
}

/** These steps with [added] put right above the step [before], or last when it is null or gone. */
fun List<ProgramItem>.insertSteps(added: List<ProgramItem>, before: String?): List<ProgramItem> {
    val at = before?.let { id -> indexOfFirst { it.id == id } }?.takeIf { it >= 0 } ?: size
    return subList(0, at) + added + subList(at, size)
}

/**
 * This edit without the texts, groups and subsections of [madeIds] (brought in with steps added from
 * the panel) that nothing in it reads any more, their steps taken out again since.
 */
fun SectionEdit.withoutUnused(madeIds: Set<String>): SectionEdit {
    if (madeIds.isEmpty()) return this
    val blocksById = blocks.associateBy { it.id }
    val read = section.items.mapTo(mutableSetOf()) { it.blockId }
    val keptBlocks = blocks.filter { it.id !in madeIds || it.id in read }
    val steps = section.items + section.items.mapNotNull { blocksById[it.blockId] }.flatMap { it.items } + keptBlocks.flatMap { it.items }
    val groupIds = steps.mapTo(mutableSetOf()) { it.groupId }
    val keptGroups = groups.filter { it.id !in madeIds || it.id in groupIds }
    val entryIds = steps.mapTo(mutableSetOf()) { it.entryId } + keptGroups.flatMap { group -> group.items.map { it.entryId } }
    return copy(entries = entries.filter { it.id !in madeIds || it.id in entryIds }, groups = keptGroups, blocks = keptBlocks)
}
