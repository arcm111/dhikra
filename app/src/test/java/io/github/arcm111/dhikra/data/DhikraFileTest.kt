package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DhikraFileTest {

    private val subhan = LibraryEntry(id = "subhan", type = ItemType.DHIKR, title = "سبحان الله", text = "سبحان الله")
    private val hamd = LibraryEntry(id = "hamd", type = ItemType.DHIKR, title = "الحمد لله", text = "الحمد لله")
    private val akbar = LibraryEntry(id = "akbar", type = ItemType.DHIKR, title = "الله أكبر", text = "الله أكبر")
    private val tasbih = LibraryGroup(
        id = "tasbih",
        type = ItemType.DHIKR,
        title = "التسبيح",
        items = listOf(GroupItem("subhan", 33), GroupItem("hamd", 33)),
    )
    private val library = Library(entries = listOf(subhan, hamd, akbar), groups = listOf(tasbih))

    // ---- The file

    @Test
    fun aProgram_roundTrips_withOnlyTheTextsItReads() {
        val program = Program(
            name = "برنامجي",
            sections = listOf(
                ProgramSection(id = "s1", title = "بعد الصلاة", items = listOf(ProgramItem(id = "i1", type = ItemType.DHIKR, groupId = "tasbih"))),
            ),
        )
        val bytes = DhikraFile.encode(DhikraFile.program(program, library))
        assertTrue(DhikraFile.isDhikraFile(bytes))
        val read = DhikraFile.decode(bytes)
        assertEquals(DhikraKind.PROGRAM, read.kind)
        assertEquals("برنامجي", read.bundle.program.name)
        assertEquals(listOf("i1"), read.bundle.program.sections.single().items.map { it.id })
        // The group and its two texts; «الله أكبر», read by nothing, stays behind.
        assertEquals(setOf("subhan", "hamd"), read.library.entries.map { it.id }.toSet())
        assertEquals(listOf(tasbih), read.library.groups)
    }

    @Test
    fun favourites_roundTrip_withTheirRefsInOrder_andTheGroupsTexts() {
        val refs = listOf(Favourites.entry("akbar"), Favourites.group("tasbih"), Favourites.entry("gone"))
        val read = DhikraFile.decode(DhikraFile.encode(DhikraFile.items(DhikraKind.FAVOURITES, refs, library)))
        assertEquals(DhikraKind.FAVOURITES, read.kind)
        // What the library no longer holds is left out.
        assertEquals(listOf(Favourites.entry("akbar"), Favourites.group("tasbih")), read.refs)
        assertEquals(setOf("akbar", "subhan", "hamd"), read.library.entries.map { it.id }.toSet())
    }

    @Test
    fun theFileIsNotPlainText() {
        val bytes = DhikraFile.encode(DhikraFile.items(DhikraKind.ITEMS, listOf(Favourites.entry("subhan")), library))
        assertFalse(bytes.decodeToString().contains("subhan"))
    }

    @Test
    fun anEarlierVersionsProgramFile_isStillRead() {
        val bundle = DefaultProgram.bundle()
        val read = DhikraFile.decode(ProgramJson.encode(bundle).encodeToByteArray())
        assertEquals(DhikraKind.PROGRAM, read.kind)
        assertEquals(bundle.program.sections.size, read.bundle.program.sections.size)
    }

    @Test(expected = ProgramFormatException::class)
    fun somethingElse_isRefused() {
        DhikraFile.decode("hello".encodeToByteArray())
    }

    @Test(expected = ProgramFormatException::class)
    fun aDamagedFile_isRefused() {
        val bytes = DhikraFile.encode(DhikraFile.items(DhikraKind.ITEMS, listOf(Favourites.entry("subhan")), library))
        DhikraFile.decode(bytes.copyOf(bytes.size - 12))
    }

    @Test(expected = ProgramFormatException::class)
    fun aFileOfANewerVersion_isRefused() {
        val bytes = DhikraFile.encode(DhikraFile.items(DhikraKind.ITEMS, listOf(Favourites.entry("subhan")), library))
        bytes[4] = (DhikraFile.VERSION + 1).toByte()
        DhikraFile.decode(bytes)
    }

    // ---- The review

    private fun review(incoming: Library, kind: DhikraKind = DhikraKind.ITEMS, refs: List<String> = emptyList()) =
        ImportReview.of(DhikraContent(kind, ProgramBundle(Program(name = ""), incoming), refs), library)

    @Test
    fun eachTextStandsAgainstTheLibrary() {
        val changed = subhan.copy(text = "سبحان الله وبحمده")
        val renamed = hamd.copy(id = "hamd2", title = "حمد") // the same words under another id
        val fresh = LibraryEntry(id = "new", type = ItemType.DHIKR, title = "لا إله إلا الله", text = "لا إله إلا الله")
        val items = review(Library(entries = listOf(akbar, changed, renamed, fresh))).items.associateBy { it.ref }
        assertEquals(ImportStatus.SAME, items.getValue("entry:akbar").status)
        assertEquals(ImportStatus.CONFLICT, items.getValue("entry:subhan").status)
        assertEquals(ImportStatus.SIMILAR, items.getValue("entry:hamd2").status)
        assertEquals("entry:hamd", items.getValue("entry:hamd2").existingRef)
        assertEquals(ImportStatus.NEW, items.getValue("entry:new").status)
    }

    @Test
    fun applying_keepsMineByDefault_andTakesTheFilesWhenChosen() {
        val changed = subhan.copy(text = "سبحان الله وبحمده")
        val review = review(Library(entries = listOf(changed)))
        assertEquals(subhan, review.apply(library, takeTheirs = emptySet()).library.entry("subhan"))
        assertEquals(changed, review.apply(library, takeTheirs = setOf("entry:subhan")).library.entry("subhan"))
    }

    @Test
    fun applying_readsSimilarTextsAsTheLibrarysOwn() {
        val renamed = hamd.copy(id = "hamd2")
        val group = tasbih.copy(id = "mine2", items = listOf(GroupItem("hamd2", 10)))
        val review = review(Library(entries = listOf(renamed), groups = listOf(group)), DhikraKind.FAVOURITES, listOf("entry:hamd2", "group:mine2"))
        val applied = review.apply(library, emptySet())
        // No second copy of «الحمد لله»: the new group reads the library's.
        assertNull(applied.library.entry("hamd2"))
        assertEquals(listOf(GroupItem("hamd", 10)), applied.library.group("mine2")?.items)
        assertEquals(listOf("entry:hamd", "group:mine2"), applied.content.refs)
    }

    @Test
    fun aGroupWithTheSameTexts_isSimilar() {
        val copy = tasbih.copy(id = "other", title = "تسبيح")
        val item = review(Library(entries = listOf(subhan, hamd), groups = listOf(copy))).items.single { it.isGroup }
        assertEquals(ImportStatus.SIMILAR, item.status)
        assertEquals("group:tasbih", item.existingRef)
    }

    // ---- The day's record

    @Test
    fun aDaysSummary_countsTheStepsDone() {
        val group = ProgramItem(id = "g", type = ItemType.DHIKR, groupId = "tasbih")
        val single = ProgramItem(id = "a", type = ItemType.DHIKR, entryId = "akbar", count = 3)
        val program = Program(name = "p", sections = listOf(ProgramSection(id = "s", title = "s", reminderMinutes = 300, items = listOf(group, single))))
        val schedule = program.resolvedWith(library)
        val summary = ProgramSummary.of("p1", schedule, mapOf("g/subhan" to 33, "g/hamd" to 33, "a" to 2))
        assertEquals(1, summary.done) // the group done, «الله أكبر» 2 of 3
        assertEquals(2, summary.total)
        val decoded = DaySummary.decode(DaySummary("2026-11-21", listOf(summary), mapOf("akbar" to 100)).encode())
        assertEquals(listOf(summary), decoded.programs)
        assertEquals(mapOf("akbar" to 100), decoded.counters)
    }

    @Test
    fun thePrayerTimesEnd_asTheDayCountsThem() {
        // Makkah: Fajr 05:12, sunrise 06:30, Dhuhr 12:10, Asr 15:16, Maghrib 17:44, Isha 19:14.
        val makkah = MockPrayerTimes.timetable("makkah", "2026-11-06")!!
        assertEquals(6 * 60 + 30, makkah.endOf(Prayer.FAJR))
        assertEquals(15 * 60 + 16, makkah.endOf(Prayer.DHUHR))
        assertEquals(5 * 60 + 12 + 24 * 60, makkah.endOf(Prayer.ISHA)) // the next Fajr
        assertNull(makkah.endOf(Prayer.SUNRISE))
    }
}
