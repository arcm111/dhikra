package io.github.arcm111.dhikra.data

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The built-in programs: the beginner's a first launch follows, the intermediate (the starter) and the advanced, with only the texts they read. */
class DefaultProgramTest {

    private val store = DefaultProgram.store()
    private val library = store.library
    private val beginner = store.programs.first { it.id == DefaultProgram.BEGINNER_ID }
    private val starter = store.programs.first { it.id == DefaultProgram.STARTER_ID }
    private val advanced = store.programs.first { it.id == DefaultProgram.ADVANCED_ID }
    private val hisn = store.programs.first { it.id == DefaultProgram.HISN_ID }
    private val levels = listOf(DefaultProgram.BEGINNER_ID, DefaultProgram.STARTER_ID, DefaultProgram.ADVANCED_ID)
    private val builtIn = levels + DefaultProgram.HISN_ID

    /** The morning & evening adhkar dataset the starter is built from (scripts/starter). */
    private val dataset: List<DatasetText> by lazy {
        val file = listOf("../scripts/starter/adhkar-db/ar.json", "scripts/starter/adhkar-db/ar.json")
            .map(::File).first { it.exists() }
        val array = JSONArray(file.readText())
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            DatasetText(item.getInt("order"), item.getInt("type"), item.getInt("count"), item.getString("content"))
        }.sortedBy { it.order }
    }

    private data class DatasetText(val order: Int, val type: Int, val count: Int, val content: String)

    @Test
    fun firstLaunch_followsTheBeginnersProgram_ofThoseBuiltIn() {
        assertEquals(builtIn, store.programs.map { it.id })
        assertEquals(DefaultProgram.BEGINNER_ID, store.active.id)
        assertEquals(starter, DefaultProgram.create())
        assertEquals(ProgramBundle(beginner, library), DefaultProgram.bundle())
        assertEquals(listOf("برنامج المبتدئ", "البرنامج المتوسط", "البرنامج المتقدم", "برنامج حصن المسلم"), store.programs.map { it.name })
        assertEquals(store.programs, DefaultProgram.programs())
        assertEquals(starter, DefaultProgram.program(DefaultProgram.STARTER_ID))
        // «برنامج المرحلة الثانية» is no longer built in.
        assertEquals(null, DefaultProgram.program(DefaultProgram.PROGRAM_ID))
        assertEquals(null, DefaultProgram.program("mine"))
    }

    @Test
    fun eachLevel_addsToTheOneBefore_andTakesLonger() {
        assertTrue(beginner.sections.all { it.title.startsWith("بعد صلاة") })
        assertEquals(5, beginner.sections.size)
        val titles = listOf(beginner, starter, advanced).map { program -> program.sections.map { it.title }.toSet() }
        assertTrue(titles[1].containsAll(titles[0]))
        assertTrue(titles[2].containsAll(titles[1]))
        assertEquals(setOf("صلاة الضحى", "صلاة الشكر والدعاء", "ورد القرآن", "قيام الليل والوتر"), titles[2] - titles[1])
        // The Quran's passages as long as they are in the bundled text (a database: not read here).
        val withText = library.copy(entries = library.entries.map { entry ->
            if (entry.quran == null || entry.reminder) entry else entry.copy(text = "ا".repeat(QURAN_LETTERS.getValue(entry.quran.toString())))
        })
        val minutes = listOf(beginner, starter, advanced).map { ProgramDuration.minutes(it, withText) }
        // Told to the nearest five.
        assertEquals(listOf(45, 95), listOf(beginner, starter).map { ProgramDuration.aboutMinutes(it, withText) })
        assertTrue("$minutes", minutes[0] in 40..50 && minutes[1] in 85..105 && minutes[2] in 130..155)
    }

    @Test
    fun theIntermediate_keepsTheStepsOfTheStarterOfVersion9() {
        // Their ids carry the day's progress and the reading speeds learned.
        val ids = starter.sections.flatMap { section -> listOf(section.id) + section.items.map { it.id } }.filterNot { it.endsWith("_salat") }
        assertEquals(STARTER_V9_IDS.split(" "), ids)
    }

    @Test
    fun everyStepOfEveryLevel_findsItsText_underItsOwnId() {
        store.programs.forEach { program ->
            program.resolvedWith(library).sections.zip(program.sections).forEach { (shown, section) ->
                assertEquals("${program.id} ${section.title}", section.shownCount(library), shown.items.size)
                shown.items.filter { it.type.isContent && !it.isGroup && library.entry(it.entryId)?.quran == null }
                    .forEach { assertTrue(it.id, it.text.isNotBlank() && it.source.isNotBlank() || !it.entryId.startsWith("hisn_")) }
            }
        }
        val ids = store.programs.flatMap { program -> program.sections.flatMap { s -> listOf(s.id) + s.items.map { it.id } } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun everyProgram_hasThePrayersAsTheFirstTaskAfterEach_andNotTheNightPrayerForFajr() {
        assertEquals(SectionAnchor(Prayer.FAJR, -60), advanced.sections.last().anchor)
        store.programs.forEach { program ->
            val sections = program.resolvedWith(library).sections
            Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
                val task = prayerTasks(sections, prayer).single()
                assertEquals(task.section.title, "بعد " + task.step.title)
                assertEquals(task.section.items.first(), task.step)
            }
        }
    }

    @Test
    fun theStoredBuiltInPrograms_getThePrayersTheWayTheyComeNow() {
        val before = store.copy(programs = store.programs.map { program ->
            program.copy(sections = program.sections.map { s -> s.copy(items = s.items.filterNot { it.id.endsWith("_salat") && it.title.startsWith("صلاة ") && s.title == "بعد " + it.title }) })
        })
        assertTrue(before.programs.first().sections.all { it.items.size == 1 })
        assertEquals(store, before.withPrayerTasks())
        assertEquals(store, store.withPrayerTasks())
    }

    @Test
    fun starter_hasMorningEveningAfterEachPrayerAndSleep() {
        assertEquals(
            listOf(
                "بعد صلاة الفجر", "أذكار الصباح", "بعد صلاة الظهر", "بعد صلاة العصر", "أذكار المساء",
                "بعد صلاة المغرب", "بعد صلاة العشاء", "أذكار النوم",
            ),
            starter.sections.map { it.title },
        )
        val anchors = starter.sections.map { it.anchor }
        assertEquals(
            listOf(
                SectionAnchor(Prayer.FAJR), SectionAnchor(Prayer.FAJR, 15), SectionAnchor(Prayer.DHUHR),
                SectionAnchor(Prayer.ASR), SectionAnchor(Prayer.ASR, 15), SectionAnchor(Prayer.MAGHRIB),
                SectionAnchor(Prayer.ISHA), null,
            ),
            anchors,
        )
        assertEquals(22 * 60 + 30, starter.sections.last().reminderMinutes)
        // The five prayers read one subsection.
        val afterPrayer = starter.sections.filter { it.title.startsWith("بعد صلاة") }
        assertEquals(5, afterPrayer.size)
        val blockIds = afterPrayer.map { section -> section.items.last().blockId }.toSet()
        assertEquals(1, blockIds.size)
        val block = library.blocks.single { it.id == blockIds.single() }
        assertEquals("أذكار بعد الصلاة", block.title)
        // Every step finds its text, its group or its subsection.
        val resolved = starter.resolvedWith(library)
        starter.sections.zip(resolved.sections).forEach { (section, withTexts) ->
            assertTrue(section.title, withTexts.items.isNotEmpty())
            assertEquals(section.title, section.shownCount(library), withTexts.items.size)
        }
    }

    @Test
    fun starter_readsTheQuranFromItsAyat() {
        val steps = starter.sections.flatMap { it.items } + library.blocks.flatMap { it.items }
        val quranEntries = steps.filter { it.type == ItemType.QURAN }.flatMap { step ->
            if (step.isGroup) library.group(step.groupId)!!.items.map { it.entryId } else listOf(step.entryId)
        }
        assertTrue(quranEntries.isNotEmpty())
        quranEntries.forEach { id ->
            val entry = library.entry(id)
            assertNotNull(id, entry)
            assertTrue(id, entry!!.quran?.isValid == true && entry.text.isEmpty())
        }
        // No dataset text the starter added is Quran.
        assertTrue(library.entries.filter { it.id.startsWith("me_") }.none { it.type == ItemType.QURAN })
    }

    @Test
    fun morningAndEveningAdhkar_followTheDataset() {
        // The Quran texts the dataset writes out are read from their ayat: Ayat al-Kursi, the end of
        // al-Baqara, and al-Ikhlas, al-Falaq and an-Nas as one step (the bundled group).
        val quran = mapOf(2 to "ayat_al_kursi", 3 to "2da8f77b3cc3", 4 to "group_muawwidhat")
        listOf("أذكار الصباح" to 1, "أذكار المساء" to 2).forEach { (title, type) ->
            val section = starter.sections.single { it.title == title }
            val expected = dataset.filter { it.type == 0 || it.type == type }.filterNot { it.order == 5 || it.order == 6 }
            assertEquals(title, expected.size, section.items.size)
            expected.zip(section.items).forEach { (text, step) ->
                val ref = quran[text.order]
                when {
                    ref?.startsWith("group_") == true -> {
                        assertEquals(ref, step.groupId)
                        assertTrue(library.group(ref)!!.items.all { it.count == text.count })
                    }
                    ref != null -> {
                        assertEquals(ref, step.entryId)
                        assertEquals(text.count, step.count)
                    }
                    else -> {
                        assertEquals("${text.order}", text.count, step.count)
                        val entry = library.entry(step.entryId)
                        assertNotNull("${text.order}", entry)
                        assertEquals("${text.order}", normalised(text.content), normalised(entry!!.text))
                    }
                }
            }
        }
        // The texts the library didn't have keep the dataset's wording and their takhreej.
        val added = library.entries.filter { it.id.startsWith("me_") }
        assertTrue(added.isNotEmpty())
        added.forEach { entry ->
            val text = dataset.single { "me_${it.order}" == entry.id }
            assertEquals(text.content, entry.text)
            assertTrue(entry.id, entry.description.isNotBlank())
        }
    }

    @Test
    fun theReminders_areQuranPassagesOfTheLibrary() {
        val ids = DefaultProgram.reminderIds
        assertTrue(ids.size >= 60)
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { id ->
            val entry = library.entry(id)!!
            assertEquals(ItemType.QURAN, entry.type)
            assertTrue(id, entry.quran?.isValid == true && entry.title.isNotBlank())
        }
    }

    @Test
    fun theReminders_areApartFromTheCollections_andNoneIsReadByThePrograms() {
        val ids = DefaultProgram.reminderIds
        assertTrue(ids.all { library.entry(it)!!.reminder })
        assertTrue(ids.none { id -> store.programs.any { it.reads(id, library) } })
        assertTrue(library.ofType(ItemType.QURAN).none { it.reminder })
    }

    @Test
    fun library_holdsOnlyWhatTheProgramsAndTheRemindersRead() {
        val entries = mutableSetOf<String>()
        val groups = mutableSetOf<String>()
        val blocks = mutableSetOf<String>()
        fun read(steps: List<ProgramItem>) {
            steps.forEach { step ->
                if (step.entryId.isNotEmpty()) entries += step.entryId
                if (step.isGroup) {
                    groups += step.groupId
                    entries += library.group(step.groupId)!!.items.map { it.entryId }
                }
                if (step.isBlock && blocks.add(step.blockId)) read(library.block(step.blockId)!!.items)
            }
        }
        store.programs.forEach { program -> program.sections.forEach { read(it.items) } }
        assertEquals(entries + DefaultProgram.reminderIds, library.entries.map { it.id }.toSet())
        assertEquals(groups, library.groups.map { it.id }.toSet())
        assertEquals(blocks, library.blocks.map { it.id }.toSet())
    }

    @Test
    fun aNewVersion_replacesTheStarter_andKeepsTheUsersOwnPrograms() {
        // The program of older versions (now the user's own), followed; an older, edited starter;
        // and another program of the user's.
        val secondStage = Program(
            id = DefaultProgram.PROGRAM_ID,
            name = "برنامج المرحلة الثانية",
            sections = listOf(
                ProgramSection(
                    id = "qiyam",
                    title = "قيام الليل",
                    items = listOf(ProgramItem(id = "qiyam_dua", type = ItemType.DUA, entryId = "dua_qiyam")),
                ),
            ),
        )
        val olderStarter = starter.copy(sections = starter.sections.drop(2))
        val mine = Program(
            id = "mine",
            name = "برنامجي",
            sections = listOf(
                ProgramSection(id = "my_section", title = "وردي", items = listOf(ProgramItem(id = "my_step", type = ItemType.TASK, text = "ورد"))),
            ),
        )
        val myText = LibraryEntry(id = "dua_qiyam", type = ItemType.DUA, title = "دعاء", text = "اللهم لك الحمد")
        val mineLibrary = Library(listOf(myText))
        val stored = ProgramStore(
            listOf(secondStage, olderStarter, mine),
            DefaultProgram.PROGRAM_ID,
            mineLibrary,
            mapOf("mine" to mineLibrary, DefaultProgram.STARTER_ID to Library(listOf(myText.copy(text = "معدَّل")))),
        )

        val updated = stored.withDefaults(store)
        // The new levels join the starter, where it was.
        assertEquals(listOf(DefaultProgram.PROGRAM_ID) + builtIn + "mine", updated.programs.map { it.id })
        assertEquals(secondStage, updated.programs[0])
        assertEquals(store.programs, updated.programs.subList(1, 5))
        assertEquals(mine, updated.programs[5])
        // Still following the same program.
        assertEquals(DefaultProgram.PROGRAM_ID, updated.activeId)
        assertEquals(DefaultProgram.STARTER_ID, stored.select(DefaultProgram.STARTER_ID).withDefaults(store).active.id)
        assertEquals("mine", stored.copy(activeId = "mine").withDefaults(store).active.id)
        // The user's programs keep their own libraries, untouched; the starter has the built-in one.
        assertEquals(Library(listOf(myText)), updated.library)
        assertEquals(Library(listOf(myText)), updated.libraryOf("mine"))
        assertEquals(store.libraryOf(DefaultProgram.STARTER_ID), updated.libraryOf(DefaultProgram.STARTER_ID))
        // Once more (the next version): nothing is added twice.
        assertEquals(updated, updated.withDefaults(store))
    }

    @Test
    fun aNewVersion_givesTheAddedProgramIdsOutsideTheUsersOwn() {
        val section = ProgramSection(
            id = "st_sabah",
            title = "صباحي",
            items = listOf(ProgramItem(id = "st_sabah_1", type = ItemType.TASK, text = "ورد")),
        )
        val mine = Program(id = "mine", name = "برنامجي", sections = listOf(section))
        val updated = ProgramStore(listOf(mine), "mine", Library()).withDefaults(store)
        assertEquals("mine", updated.activeId)
        assertEquals(mine, updated.programs.first { it.id == "mine" })
        val ids = updated.programs.flatMap { it.ids }
        assertEquals(ids.size, ids.toSet().size)
        val added = updated.programs.first { it.id == DefaultProgram.STARTER_ID }
        assertEquals(starter.sections.map { it.title }, added.sections.map { it.title })
    }

    @Test
    fun hisnsProgram_hasTheBooksDay_withItsCounts() {
        assertEquals(
            listOf(
                "بعد صلاة الفجر", "أذكار الصباح", "بعد صلاة الظهر", "بعد صلاة العصر",
                "أذكار المساء", "بعد صلاة المغرب", "بعد صلاة العشاء", "صلاة الوتر", "أذكار النوم",
            ),
            hisn.sections.map { it.title },
        )
        // As many as the book's chapters have.
        assertEquals(24, hisn.sections.single { it.title == "أذكار الصباح" }.items.size)
        assertEquals(22, hisn.sections.single { it.title == "أذكار المساء" }.items.size)
        fun steps(title: String) = hisn.resolvedWith(library).sections.single { it.title == title }.items.flatMap { listOf(it) + it.members }
        assertEquals(listOf(10), steps("بعد صلاة المغرب").filter { it.entryId == "tahlil_yuhyi" }.map { it.count })
        assertEquals(1, steps("بعد صلاة الفجر").count { it.entryId == "dua_ilm_nafi" })
        assertTrue(steps("بعد صلاة الظهر").none { it.entryId == "tahlil_yuhyi" || it.entryId == "dua_ilm_nafi" })
        // Directions for the reader are notes, not words to say.
        assertTrue(normalised(library.entry("tahlil_yuhyi")!!.text).endsWith("قدير"))
        // Each at a time of the day.
        assertTrue(hisn.sections.all { it.anchor != null || it.reminderMinutes != null })
    }

    @Test
    fun hisnsSteps_areAllInTheLibrarysTabs_asDefaults() {
        val shelves = listOf(ItemType.DHIKR, ItemType.DUA, ItemType.QURAN).map { library.shelf(it) }
        val steps = hisn.sections.flatMap { it.items } + hisn.sections.flatMap { it.items }.filter { it.isBlock }.flatMap { library.block(it.blockId)!!.items }
        val texts = steps.filter { it.type.isContent }
        assertTrue(texts.size > 60)
        texts.forEach { step ->
            val ref = if (step.groupId.isNullOrEmpty()) Favourites.entry(step.entryId!!) else Favourites.group(step.groupId!!)
            assertTrue(ref, shelves.any { ref in it.defaults })
        }
        shelves.forEach { assertEquals(emptyList<String>(), it.mine) }
    }

    @Test
    fun everyTextAndGroup_hasACategoryOfItsCollection() {
        listOf(ItemType.DHIKR, ItemType.DUA, ItemType.QURAN).forEach { type ->
            library.ofType(type).forEach { assertEquals(it.id, type, it.shownCategory?.type) }
            library.groupsOfType(type).forEach { assertEquals(it.id, type, library.categoryOf(Favourites.group(it.id))?.type) }
            // None of them empty.
            val used = library.ofType(type).map { it.shownCategory }.toSet()
            assertEquals(LibraryCategory.of(type).toSet(), used)
        }
        assertEquals(LibraryCategory.TASBIH, library.categoryOf(Favourites.group("group_tasbih_salat")))
        assertEquals(LibraryCategory.QURAN_PROTECTION, library.categoryOf(Favourites.group("group_muawwidhat")))
    }

    @Test
    fun hisnsProgram_joinsTheStoredOnes_whichStayAsTheyAre() {
        val mine = Program(id = "mine", name = "برنامجي", sections = listOf(ProgramSection(id = "hm_witr", title = "وتري")))
        val edited = starter.copy(name = "معدَّل", sections = starter.sections.drop(3))
        val own = Library(listOf(LibraryEntry(id = "x", type = ItemType.DUA, title = "x", text = "x")))
        val stored = ProgramStore(listOf(beginner, edited, mine), "mine", own, mapOf(DefaultProgram.STARTER_ID to own, DefaultProgram.BEGINNER_ID to library))
        val added = stored.withAdded(DefaultProgram.HISN_ID, store)
        assertEquals(listOf(DefaultProgram.BEGINNER_ID, DefaultProgram.STARTER_ID, DefaultProgram.HISN_ID, "mine"), added.programs.map { it.id })
        assertEquals(stored.programs, added.programs.filterNot { it.id == DefaultProgram.HISN_ID })
        assertEquals("mine", added.active.id)
        listOf("mine", DefaultProgram.STARTER_ID, DefaultProgram.BEGINNER_ID).forEach { id ->
            // What they had, then the texts Hisn's program reads which they lacked.
            val (had, has) = stored.libraryOf(id) to added.libraryOf(id)
            assertEquals(had.entries, has.entries.take(had.entries.size))
            assertEquals(had.blocks, has.blocks)
            assertEquals(has.entries.size, has.entries.map { it.id }.toSet().size)
            assertTrue(store.library.entries.filter { hisn.reads(it.id, store.library) }.all { has.entry(it.id) != null })
            assertTrue(store.library.groups.filter { hisn.readsGroup(it.id, store.library) }.all { has.group(it.id) != null })
        }
        assertEquals(null, added.libraryOf("mine").entry("hisn_49"))
        assertEquals(store.libraryOf(DefaultProgram.HISN_ID), added.libraryOf(DefaultProgram.HISN_ID))
        val ids = added.programs.flatMap { it.ids }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(added, added.withAdded(DefaultProgram.HISN_ID, store))
    }

    @Test
    fun aStoreWhoseProgramIsGone_followsTheBeginners() {
        val mine = Program(id = "mine", name = "برنامجي", sections = emptyList())
        val updated = ProgramStore(listOf(mine), "gone", Library()).withDefaults(store)
        assertEquals(DefaultProgram.BEGINNER_ID, updated.activeId)
    }

    private fun normalised(text: String): String = text
        .replace(Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]"), "")
        .replace("صلى الله عليه وسلم", "ﷺ")
        .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replace(Regex("[^\\u0621-\\u064A\\s]"), " ")
        .split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    @Test
    fun aSharedLibraryEditedThroughTheUsersProgram_isUndoneForTheStarterOnly() {
        val store = DefaultProgram.store()
        val original = store.library.entries.first { it.type == ItemType.DUA }
        val edited = original.copy(text = original.text + " (معدَّل)")
        val removed = store.library.entries.first { it.id in DefaultProgram.reminderIds }
        // One library shared by the starter and the user's program, edited and cut through it.
        val shared = store.library.upsert(edited).remove(removed.id)
        val mine = Program(id = "mine", name = "برنامجي")
        val old = ProgramStore(store.programs + mine, "mine", shared, mapOf(DefaultProgram.STARTER_ID to shared))

        val fixed = old.withBuiltInTexts(store)
        assertEquals(original, fixed.libraryOf(DefaultProgram.STARTER_ID).entry(original.id))
        assertEquals(removed, fixed.libraryOf(DefaultProgram.STARTER_ID).entry(removed.id))
        assertEquals(edited, fixed.libraryOf("mine").entry(original.id))
        assertEquals(null, fixed.libraryOf("mine").entry(removed.id))
    }

    private companion object {
        /** The letters of the Quran passages the programs read. */
        val QURAN_LETTERS = mapOf("2:255" to 190, "112:1-4" to 67, "113:1-5" to 90, "114:1-6" to 99, "2:285-286" to 321, "3:190-200" to 840, "46:15@22" to 93, "32:1-30" to 1497, "67:1-30" to 1287)

        /** The ids of the starter's sections and steps, in order, when it was the only built-in program. */
        const val STARTER_V9_IDS =
            "st_fajr st_fajr_adhkar st_sabah st_sabah_1 st_sabah_2 st_sabah_4 st_sabah_7 st_sabah_9 " +
                "st_sabah_11 st_sabah_12 st_sabah_14 st_sabah_16 st_sabah_17 st_sabah_18 st_sabah_19 st_sabah_20 " +
                "st_sabah_21 st_sabah_22 st_sabah_23 st_sabah_25 st_sabah_27 st_sabah_28 st_sabah_29 st_sabah_31 " +
                "st_sabah_32 st_sabah_33 st_sabah_34 st_dhuhr st_dhuhr_adhkar st_asr st_asr_adhkar st_masaa " +
                "st_masaa_1 st_masaa_2 st_masaa_3 st_masaa_4 st_masaa_8 st_masaa_10 st_masaa_11 st_masaa_13 " +
                "st_masaa_15 st_masaa_16 st_masaa_17 st_masaa_18 st_masaa_19 st_masaa_20 st_masaa_21 st_masaa_22 " +
                "st_masaa_24 st_masaa_26 st_masaa_28 st_masaa_29 st_masaa_30 st_masaa_34 st_maghrib " +
                "st_maghrib_adhkar st_isha st_isha_adhkar st_nawm st_nawm_kursi st_nawm_baqara " +
                "st_nawm_muawwidhat st_nawm_tasbih st_nawm_amutu st_nawm_qini st_nawm_janbi"
    }
}
