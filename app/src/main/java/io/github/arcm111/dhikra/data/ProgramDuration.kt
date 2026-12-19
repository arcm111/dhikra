package io.github.arcm111.dhikra.data

import kotlin.math.roundToInt

/**
 * About how long a day of a program takes: its texts read at the pace the app starts from (not the
 * user's learned one, so a program's time stays the same), and [TASK_MINUTES] for each task.
 */
object ProgramDuration {

    /** A task's share (a prayer of two rak'ahs or more, the Quran's wird): nothing in it tells its length. */
    const val TASK_MINUTES = 5

    /** The minutes a day of [program] takes, its texts read from [library] (the Quran's text filled in). */
    fun minutes(program: Program, library: Library): Int {
        val seconds = program.resolvedWith(library).sections.sumOf { section -> section.items.sumOf(::seconds) }
        return (seconds / 60).roundToInt()
    }

    /** [minutes] as told to the user: to the nearest five, but for a short program. */
    fun aboutMinutes(program: Program, library: Library): Int =
        minutes(program, library).let { if (it < 15) it else (it / 5.0).roundToInt() * 5 }

    private fun seconds(step: ProgramItem): Double = when {
        step.type == ItemType.TASK -> TASK_MINUTES * 60.0
        !step.type.isTrackable -> 0.0
        // Of a choice, the share of its texts needed.
        step.isGroup -> step.members.sumOf(::seconds) * step.target / step.members.size
        else -> ArabicText.totalLetters(step.text) * step.count.coerceAtLeast(1) /
            ProgramRepository.DEFAULT_LETTERS_PER_SECOND.toDouble()
    }
}
