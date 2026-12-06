package io.github.arcm111.dhikra.data

/**
 * The misbaha's string round every counter in the app (the counter screen, the reader, the home
 * card's dial, the floating counter): at most [MAX] places — a step of fewer repetitions has one
 * each — the gold head bead at the top and the beads after it. Counts light the beads one by one;
 * the last of the round reaches back to the head bead and closes the circle (33: the head bead and
 * 32 beads). The next count starts the next round at the first bead after the head bead, and so on
 * until the count is done.
 */
object Beads {
    const val MAX = 33

    /** The places round the string (the head bead with them) for a count heading for [target] (null: the daily counter's open count). */
    fun of(target: Int?): Int = if (target == null || target <= 0) MAX else minOf(target, MAX)

    /** How far the round is at [count] with [beads] places: 1 to [beads] (the circle closed at the head bead), then 1 again (none before the first count). */
    fun lit(count: Int, beads: Int = MAX): Int = if (count <= 0 || beads <= 0) 0 else (count - 1) % beads + 1

    /** How far round the string the round is: from the head bead (0) all the way back to it (1). */
    fun progress(count: Int, beads: Int = MAX): Float = if (beads <= 0) 0f else lit(count, beads) / beads.toFloat()
}
