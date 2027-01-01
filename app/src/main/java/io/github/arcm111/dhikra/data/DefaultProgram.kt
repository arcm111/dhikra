package io.github.arcm111.dhikra.data

/**
 * The app's built-in programs, three levels by how long a day takes (see [ProgramDuration]), each
 * adding to the one before: the beginner's ([BEGINNER_ID], followed on first launch) after the five
 * prayers; the intermediate ([STARTER_ID]) the morning, evening and sleep adhkar too; the advanced
 * ([ADVANCED_ID]) Duha, thanks, a Quran wird and the night prayer too. Beside them, the day's adhkar of
 * Hisn al-Muslim ([HISN_ID]), as the book has them. With their library: the morning and evening adhkar (from the open dataset
 * Morning-And-Evening-Adhkar-DB, MIT), the adhkar after each prayer and before sleep, as single texts
 * and as groups of texts read one after the other. The programs only reference their texts, and the
 * Quran passages are themselves references to their ayat: their text comes from the bundled Quran
 * text.
 *
 * The content is the program store file `default_program.json` (the app's own store format, see
 * [ProgramJson.encodeStore]), bundled as a Java resource so the tests and the previews read it too.
 * It is made by `scripts/starter/build_starter.py`; after changing it, bump [VERSION] — unless the
 * change is made to the stored programs themselves, as the prayers' tasks are ([withPrayerTasks]),
 * or a program is only added ([ProgramStore.withAdded]): a new version puts the built-in programs back as they come, and starts the day over.
 */
object DefaultProgram {

    /**
     * Version of this default content. On the next launch after data seeded from an older version,
     * the built-in programs are replaced by these (and added if missing), see [ProgramRepository.load].
     */
    const val VERSION = 10

    /**
     * Id of the program of older versions: «برنامج المرحلة الثانية», built in up to version 8 (now
     * kept in `backup/second-stage-program/`), and the single program of the oldest storage. It is
     * no longer built in: where it was seeded, it stays as one of the user's own programs.
     */
    const val PROGRAM_ID = "default"

    /** Id of the beginner's program: the one a first launch follows. */
    const val BEGINNER_ID = "beginner"

    /** Id of the intermediate program: «الأذكار اليومية», the only one built in up to version 9. */
    const val STARTER_ID = "starter"

    /** Id of the advanced program. */
    const val ADVANCED_ID = "advanced"

    /** Id of the program of Hisn al-Muslim's daily adhkar. */
    const val HISN_ID = "hisn"

    private const val RESOURCE = "/default_program.json"

    private val json: String by lazy {
        DefaultProgram::class.java.getResourceAsStream(RESOURCE)
            ?.use { it.readBytes().decodeToString() }
            ?: error("Missing $RESOURCE")
    }

    private val builtIn: ProgramStore by lazy { ProgramJson.decodeStore(json) }

    /**
     * The library texts the random reminders pick from until the user picks their own (with the bell
     * in the library): Quran passages, listed under "reminders" in the resource.
     */
    val reminderIds: List<String> by lazy { builtIn.library.reminders.map { it.id } }

    /** The built-in programs with their library, the beginner's followed: what a first launch starts with. */
    fun store(): ProgramStore = builtIn

    /** The built-in programs: the levels, the shortest first, then Hisn al-Muslim's. */
    fun programs(): List<Program> = builtIn.programs

    /** The built-in program [id], if there is one. */
    fun program(id: String): Program? = builtIn.programs.firstOrNull { it.id == id }

    /** The program a first launch follows (the beginner's) with the library. */
    fun bundle(): ProgramBundle = builtIn.bundle

    fun library(): Library = builtIn.library

    /** The program put in place of one of the user's own when the default is restored: the intermediate. */
    fun create(): Program = checkNotNull(program(STARTER_ID))
}
