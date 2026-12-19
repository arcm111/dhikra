package io.github.arcm111.dhikra.recitation

import kotlin.math.abs

/**
 * The word being recited at any moment. A word is recognised a little after it is said, and only
 * now and then: from the last one heard, the words after it are taken to follow at the pace of
 * those before. All times are in seconds, on one clock. Thread-safe.
 */
class WordClock(private val index: QuranIndex) {

    private var anchor: HeardWord? = null
    /** The end of the sound last recognised: what was not heard in it had not begun (but for its last moment). */
    private var heardTo = 0f
    /** Seconds for each unit of a word's length ([QuranIndex.length]): the last ones, and their middle half's mean. */
    private val paces = ArrayDeque<Float>()
    private var pace = FIRST_PACE
    private var shown = -1
    private var behindSince = Float.NaN
    /** The quiet since the last word heard: nothing is said in it. */
    private var quiet = 0f
    private var lastTime = Float.NaN
    /** The quiet now, how long it has lasted; and when the voice last came back after a pause. */
    private var pause = 0f
    private var resumed = Float.NaN
    /** Of [quiet], what was before that. */
    private var quietBefore = 0f


    @Synchronized
    fun reset() {
        anchor = null
        paces.clear()
        pace = FIRST_PACE
        shown = -1
        behindSince = Float.NaN
        quiet = 0f
        lastTime = Float.NaN
        pause = 0f
        resumed = Float.NaN
    }

    /** The [words] recognised in the sound up to [to]. */
    @Synchronized
    fun hear(words: List<HeardWord>, to: Float) {
        heardTo = to
        val last = words.lastOrNull() ?: return
        val before = anchor
        for (i in 1 until words.size) {
            val a = words[i - 1]
            val b = words[i]
            // Each pair once, when its second word is new; not over a pause, at an ayah's end.
            if (b.word != a.word + 1 || index.endsAyah(a.word) || (before != null && b.word <= before.word && before.word - b.word < 20)) continue
            val one = (b.at - a.at) / index.length(a.word)
            if (one in MIN_PACE..MAX_PACE) {
                paces.addLast(one)
                if (paces.size > PACES) paces.removeFirst()
            }
        }
        if (paces.isNotEmpty()) pace = paces.sorted().run { subList(size / 4, size - size / 4).average().toFloat() }
        if (before == null || last.word != before.word || abs(last.at - before.at) > 0.5f) {
            anchor = last
            quiet = 0f
            quietBefore = 0f
        }
    }

    /** The word (its number in the Quran) being said at [time], a [silent] moment or not; null: none heard yet. */
    @Synchronized
    fun wordAt(time: Float, silent: Boolean): Int? {
        val from = anchor ?: return null
        val passed = if (lastTime.isNaN()) 0f else (time - lastTime).coerceIn(0f, 1f)
        if (silent) {
            quiet += passed
            pause += passed
        } else {
            if (pause >= PAUSE) {
                resumed = time
                quietBefore = quiet
            }
            pause = 0f
        }
        lastTime = time
        var word = from.word
        var start = from.at - ONSET
        // Counted once, whichever the word it came in.
        var still = quiet
        repeat(MAX_AHEAD) {
            if (index.endsAyah(word)) {
                // An ayah's end is paused at: the next begins when the voice comes back.
                if (index.endsSura(word) || resumed.isNaN() || resumed < start + index.length(word) * pace * LEAST) return@repeat
                word++
                start = resumed
                still = quiet - quietBefore
                return@repeat
            }
            // The next begins after this one's length; and not in what was heard without it.
            val next = maxOf(start + index.length(word) * pace + still, heardTo - EDGE)
            if (next > time) return@repeat
            word++
            start = next
            still = 0f
        }
        // One ahead: the voice is waited for, rather than going back and forth.
        if (word == shown - 1) {
            if (behindSince.isNaN()) behindSince = time
            if (time - behindSince < PATIENCE) return shown
        }
        behindSince = Float.NaN
        shown = word
        return word
    }

    companion object {
        private const val FIRST_PACE = 0.14f
        private const val MIN_PACE = 0.03f
        private const val MAX_PACE = 1.2f
        private const val PACES = 11
        /** The words the voice is followed ahead of the last one heard, at most. */
        private const val MAX_AHEAD = 3
        /** A letter is recognised this long after it begins. */
        private const val ONSET = 0.1f
        /** The last moment of a sound, in which a word begun is not recognised yet. */
        private const val EDGE = 0.3f
        /** How long one word too far is kept, for the voice to come to it. */
        private const val PATIENCE = 2f
        /** A quiet this long is a pause. */
        private const val PAUSE = 0.2f
        /** The least of an ayah's last word said before its pause. */
        private const val LEAST = 0.4f
    }
}
