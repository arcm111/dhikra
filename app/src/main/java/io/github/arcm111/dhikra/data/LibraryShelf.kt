package io.github.arcm111.dhikra.data

/** Which of a library tab's items show: single texts or groups (among the templates: section templates or subsections). */
enum class ShelfKind { ALL, SINGLES, GROUPS }

/** Whose items show: the user's own, or those that come with the app (see [LibraryLocks]). */
enum class ShelfSource { ALL, MINE, DEFAULT }

/** Of the texts' tabs: all of them, those about one thing, or those that do not say what they are about. */
sealed interface ShelfCategory {
    data object All : ShelfCategory
    data class Of(val category: LibraryCategory?) : ShelfCategory
}

data class ShelfFilter(val kind: ShelfKind = ShelfKind.ALL, val source: ShelfSource = ShelfSource.ALL) {
    val isActive: Boolean get() = this != ShelfFilter()
}

/** What a library tab lists, apart: the user's own items, and those that come with the app. */
data class Shelf<T>(val mine: List<T>, val defaults: List<T>) {
    val isEmpty: Boolean get() = mine.isEmpty() && defaults.isEmpty()
    val all: List<T> get() = mine + defaults
}

/** One of the program's templates: a section's ([Section]) or a subsection ([Block]). */
sealed interface TemplateItem {
    val id: String
    val title: String

    data class Section(val template: SectionTemplate) : TemplateItem {
        override val id get() = template.id
        override val title get() = template.section.title
    }

    data class Block(val block: LibraryBlock) : TemplateItem {
        override val id get() = block.id
        override val title get() = block.title
    }
}

private fun <T> List<T>.shelved(source: ShelfSource, isDefault: (T) -> Boolean): Shelf<T> {
    val (defaults, mine) = partition(isDefault)
    return Shelf(
        mine = if (source == ShelfSource.DEFAULT) emptyList() else mine,
        defaults = if (source == ShelfSource.MINE) emptyList() else defaults,
    )
}

/** Whether a text's title, description or words hold [key] (a search key). */
private fun LibraryEntry.holds(key: String) = ArabicText.searchKey("$title $description $text").contains(key)

/**
 * The collection [type] as the library tab lists it, as references ([Favourites]): its groups, then
 * its single texts — of the Quran whole ayat only (the reminders and the passages of a part of an
 * ayah left out) — those [filter] lets through and, with a search [key], those that hold it (a
 * group also by its texts), about [category]. Those that come with the app are in the order of what
 * they are about ([LibraryCategory]).
 */
fun Library.shelf(
    type: ItemType,
    filter: ShelfFilter = ShelfFilter(),
    key: String = "",
    builtIn: Library = DefaultProgram.library(),
    category: ShelfCategory = ShelfCategory.All,
): Shelf<String> {
    val groups = if (filter.kind == ShelfKind.SINGLES) emptyList() else groupsOfType(type).filter { group ->
        key.isEmpty() || ArabicText.searchKey("${group.title} ${group.description}").contains(key) ||
            group.items.any { entry(it.entryId)?.holds(key) == true }
    }
    val entries = if (filter.kind == ShelfKind.GROUPS) emptyList() else ofType(type).filter { entry ->
        (entry.quran == null || entry.quran == entry.quran.whole) && (key.isEmpty() || entry.holds(key))
    }
    return (groups.map { Favourites.group(it.id) } + entries.map { Favourites.entry(it.id) })
        .filter { category !is ShelfCategory.Of || categoryOf(it) == category.category }
        .shelved(filter.source) { LibraryLocks.isLocked(it, builtIn) }
        .let { shelf -> shelf.copy(defaults = shelf.defaults.byCategory(::categoryOf).flatMap { it.items }) }
}

/** The program's templates as the library tab lists them: the sections' first, then the subsections; found by title. */
fun ProgramBundle.templateShelf(filter: ShelfFilter = ShelfFilter(), key: String = "", builtIn: ProgramStore = DefaultProgram.store()): Shelf<TemplateItem> {
    val sections = if (filter.kind == ShelfKind.GROUPS) emptyList() else program.templates.map(TemplateItem::Section)
    val blocks = if (filter.kind == ShelfKind.SINGLES) emptyList() else library.blocks.map(TemplateItem::Block)
    return (sections + blocks)
        .filter { key.isEmpty() || ArabicText.searchKey(it.title).contains(key) }
        .shelved(filter.source) { item ->
            when (item) {
                is TemplateItem.Section -> builtIn.programs.any { it.template(item.id) != null }
                is TemplateItem.Block -> builtIn.library.block(item.id) != null
            }
        }
}
