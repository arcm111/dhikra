package io.github.arcm111.dhikra.data

import io.github.arcm111.dhikra.ui.components.DropRow
import io.github.arcm111.dhikra.ui.components.dropGap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionBasketTest {
    private fun text(id: String, type: ItemType = ItemType.DHIKR, count: Int = 1, outside: Boolean = false) =
        StepSource.Text(LibraryEntry(id = id, type = type, title = id, text = "نص $id"), count, outside)

    private fun basket(vararg sources: StepSource) = sources.fold(SectionBasket()) { b, s -> b.toggle(s) }

    private val group = StepSource.Group(LibraryGroup(id = "g", type = ItemType.DUA, title = "g", items = listOf(GroupItem("x", 3))))
    private val block = StepSource.Block(LibraryBlock(id = "b", title = "b"))

    @Test fun `picking again lets go`() {
        val one = basket(text("a"), text("b"), text("a"))
        assertEquals(listOf("entry:b"), one.items.map { it.source.key })
    }

    @Test fun `each starts with its own count and one is given to all`() {
        val b = basket(text("a", count = 3), text("c"), group)
        assertEquals(listOf(3, 1, 1), b.items.map { it.count })
        assertNull(b.sharedCount)
        val all = b.withCountForAll(33)
        assertEquals(33, all.sharedCount)
        val steps = all.withCount("entry:c", 100).steps("").items
        assertEquals(listOf(33, 100, 1), steps.map { it.count })
        assertEquals("g", steps[2].groupId)
    }

    @Test fun `counts stay within what a program holds`() {
        assertEquals(1, basket(text("a")).withCountForAll(0).sharedCount)
        assertEquals(ProgramJson.MAX_COUNT, basket(text("a")).withCountForAll(Int.MAX_VALUE).sharedCount)
    }

    @Test fun `one collection becomes a group`() {
        val made = basket(text("a"), text("c", count = 3)).copy(grouped = true).steps(" أذكار ")
        val made1 = made.groups.single()
        assertEquals("أذكار", made1.title)
        assertEquals(listOf(GroupItem("a", 1), GroupItem("c", 3)), made1.items)
        assertEquals(made1.id, made.items.single().groupId)
        assertEquals(ItemType.DHIKR, made.items.single().type)
        assertTrue(made.blocks.isEmpty())
    }

    @Test fun `mixed kinds or a group among them become a subsection`() {
        for (b in listOf(basket(text("a"), text("q", ItemType.QURAN)), basket(text("a", ItemType.DUA), group))) {
            assertTrue(b.groupsAsSubsection)
            val made = b.copy(grouped = true).steps("عنوان")
            assertEquals(2, made.blocks.single().items.size)
            assertEquals(made.blocks.single().id, made.items.single().blockId)
            assertTrue(made.groups.isEmpty())
        }
    }

    @Test fun `a subsection is never put in another, nor one thing grouped`() {
        assertFalse(basket(text("a"), block).canGroup)
        assertEquals(2, basket(text("a"), block).copy(grouped = true).steps("x").items.size)
        assertFalse(basket(text("a"), text("c")).copy(grouped = true).without("entry:a").grouped)
        assertFalse(basket(text("a"), text("c")).copy(grouped = true).toggle(block).canGroup)
    }

    @Test fun `only texts from outside are brought to the library`() {
        assertEquals(listOf("h"), basket(text("a"), text("h", outside = true)).steps("").entries.map { it.id })
    }

    @Test fun `steps go where they are dropped`() {
        val steps = listOf("1", "2").map { ProgramItem(id = it, type = ItemType.TASK) }
        val new = listOf("x", "y").map { ProgramItem(id = it, type = ItemType.TASK) }
        fun at(before: String?) = steps.insertSteps(new, before).joinToString("") { it.id }
        assertEquals("xy12", at("1"))
        assertEquals("1xy2", at("2"))
        assertEquals("12xy", at(null))
        assertEquals("12xy", at("gone"))
    }

    @Test fun `what was added then removed is not saved, what the user changed is`() {
        val made = basket(text("a", outside = true), text("h", outside = true)).copy(grouped = true).steps("م")
        val lone = basket(text("z", outside = true)).steps("")
        val section = ProgramSection(title = "s", icon = "", items = made.items)
        val full = SectionEdit(section, made.entries + lone.entries + text("mine").entry, made.groups)
        val ids = made.madeIds + lone.madeIds
        assertEquals(listOf("a", "h", "mine"), full.withoutUnused(ids).entries.map { it.id })
        val empty = full.copy(section = section.copy(items = emptyList())).withoutUnused(ids)
        assertEquals(listOf("mine"), empty.entries.map { it.id })
        assertTrue(empty.groups.isEmpty())
    }

    @Test fun `what a subsection still reads is saved`() {
        val made = basket(text("a", outside = true), text("q", ItemType.QURAN, outside = true)).copy(grouped = true).steps("م")
        val edit = SectionEdit(ProgramSection(title = "s", icon = "", items = made.items), made.entries, blocks = made.blocks)
        assertEquals(edit, edit.withoutUnused(made.madeIds))
    }

    @Test fun `the gap under the finger`() {
        val rows = listOf(DropRow(0, 0f, 100f), DropRow(1, 110f, 210f), DropRow(2, 220f, 320f))
        assertEquals(0, dropGap(20f, rows, 3))
        assertEquals(1, dropGap(80f, rows, 3))
        assertEquals(1, dropGap(105f, rows, 3))
        assertEquals(2, dropGap(200f, rows, 3))
        assertEquals(3, dropGap(500f, rows, 3))
        assertEquals(0, dropGap(500f, emptyList(), 0))
    }
}
