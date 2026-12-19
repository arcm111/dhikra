package io.github.arcm111.dhikra.recitation

/**
 * Finds where in the Quran a recitation is, from what is recognised of its last seconds, then
 * follows it. The recognised letters are never exact: places are compared by how many letters
 * would have to change. A place is first taken only when it is clearly the one (a phrase said in
 * several places, or the basmala alone, waits for more); from then on the recitation is looked for
 * around it, and anywhere again whenever it is not there. Not thread-safe.
 */
class RecitationMatcher(private val index: QuranIndex) {

    /** Where the recitation is, or null until found. */
    var place: RecitedPlace? = null
        private set

    /** Recognised texts in a row that were not found anywhere (a pause, or not the Quran). */
    var misses = 0
        private set

    /** Whether the last text was where it was expected, right by the one before. */
    var followed = false
        private set

    /** The last words heard, as they were said: when each began, if that is known. */
    var words: List<HeardWord> = emptyList()
        private set

    private var position = -1
    private var candidate: Match? = null

    private class Match(val end: Int, val cost: Int, val length: Int)

    fun reset() {
        place = null
        position = -1
        candidate = null
        misses = 0
        followed = false
        words = emptyList()
    }

    /** Takes the [text] recognised of the last seconds (overlapping the one before); returns [place]. */
    fun hear(text: String, times: FloatArray? = null): RecitedPlace? {
        val said = QuranIndex.heard(text, times)
        val heard = said.letters
        words = emptyList()
        if (heard.size < MIN_FOLLOW) return place
        if (position >= 0) {
            val next = follow(heard)
            if (next != null) {
                candidate = null
                followed = true
                return moveTo(next, said)
            }
        }
        followed = false
        val found = find(heard)
        if (found != null && found.end >= index.quranSize) {
            // Seeking refuge, the prayer's phrases…: the recitation is about to come.
            candidate = null
            return place
        }
        val before = candidate
        candidate = found
        if (found == null) {
            misses++
            return place
        }
        // Clear by itself; or the text before it already said the same place.
        val agrees = before != null && found.end - before.end in -AGREE_BACK..AGREE_AHEAD
        if (agrees || (found.length >= SURE_LENGTH && found.cost <= found.length * SURE_COST)) {
            candidate = null
            return moveTo(found.end, said)
        }
        return place
    }

    private fun moveTo(end: Int, said: Heard): RecitedPlace? {
        misses = 0
        if (said.times != null) words = wordsOf(said.letters, said.times, end)
        position = end
        return index.place(end).also { place = it }
    }

    /** The end of the last letters [heard], near the place followed; null when they are not there. */
    private fun follow(heard: ByteArray): Int? {
        val tail = if (heard.size > FOLLOW_LETTERS) heard.copyOfRange(heard.size - FOLLOW_LETTERS, heard.size) else heard
        val from = (position - FOLLOW_BACK).coerceAtLeast(0)
        val to = (position + FOLLOW_AHEAD).coerceAtMost(index.quranSize)
        val costs = align(tail, from, to)
        var best = -1
        var bestScore = Float.MAX_VALUE
        for (j in 1 until costs.size) {
            val end = from + j - 1
            val score = costs[j] + kotlin.math.abs(end - position) * DISTANCE_COST
            if (score < bestScore) { bestScore = score; best = j }
        }
        // A few letters look like many things: they must be nearer.
        val most = if (tail.size < SHORT_LETTERS) SHORT_COST else FOLLOW_COST
        if (best < 0 || costs[best] > tail.size * most) return null
        val end = from + best - 1
        // Nor do they tell of another surah: the next one is waited for until more of it is heard.
        if (tail.size < SHORT_LETTERS && index.place(end).sura != index.place(position).sura) return null
        return end
    }

    /**
     * The words the last letters [heard] are, with when each began, once those letters are known to
     * end at [end]: each letter is led back to the one it is in the text.
     */
    private fun wordsOf(heard: ByteArray, times: FloatArray, end: Int): List<HeardWord> {
        val skip = (heard.size - TIMED_LETTERS).coerceAtLeast(0)
        val m = heard.size - skip
        val from = (end + 1 - 2 * m).coerceAtLeast(0)
        val n = end + 1 - from
        val cost = Array(m + 1) { IntArray(n + 1) }
        for (i in 1..m) {
            cost[i][0] = i
            for (j in 1..n) {
                val change = cost[i - 1][j - 1] + if (index.letters[from + j - 1] == heard[skip + i - 1]) 0 else 1
                cost[i][j] = minOf(change, cost[i - 1][j] + 1, cost[i][j - 1] + 1)
            }
        }
        // Back from the end: when each letter of the text was said, where it was heard as it is.
        val said = FloatArray(n) { Float.NaN }
        var i = m
        var j = n
        while (i > 0 && j > 0) {
            val same = index.letters[from + j - 1] == heard[skip + i - 1]
            when {
                cost[i][j] == cost[i - 1][j - 1] + if (same) 0 else 1 -> {
                    if (same) said[j - 1] = times[skip + i - 1]
                    i--; j--
                }
                cost[i][j] == cost[i - 1][j] + 1 -> i--
                else -> j--
            }
        }
        // A word is heard when its first letters are, and more than one (but for the shortest).
        return (index.wordAt(from)..index.wordAt(end)).mapNotNull { word ->
            val first = index.wordStart(word) - from
            val last = index.wordStart(word + 1) - from
            if (first < 0) return@mapNotNull null
            val letters = (first until minOf(last, n)).filter { !said[it].isNaN() }
            val start = letters.firstOrNull() ?: return@mapNotNull null
            if (start - first > 1 || letters.size < minOf(2, last - first)) null else HeardWord(word, said[start])
        }
    }

    /** The one place [heard] is clearly from, or null. */
    private fun find(heard: ByteArray): Match? {
        if (heard.size < MIN_FIND) return null
        // The places sharing the most runs of four letters, in order, with what was heard.
        val votes = IntArray((index.size + heard.size) / BUCKET + 2)
        for (i in 0..heard.size - QuranIndex.GRAM) {
            index.forEachMatch(heard, i) { votes[(it - i + heard.size) / BUCKET]++ }
        }
        val tops = ArrayList<Match>()
        repeat(CANDIDATES) {
            var top = 0
            var most = 1
            for (b in 0 until votes.size - 1) {
                val v = votes[b] + votes[b + 1]
                if (v > most) { most = v; top = b }
            }
            if (most < 3) return@repeat
            votes[top] = 0
            votes[top + 1] = 0
            val start = top * BUCKET - heard.size
            val slack = heard.size / 4 + BUCKET
            val from = (start - slack).coerceAtLeast(0)
            val to = (start + 2 * BUCKET + heard.size + slack).coerceIn(from, index.size)
            if (to - from < MIN_FIND) return@repeat
            val costs = align(heard, from, to)
            var best = 0
            for (j in costs.indices) if (costs[j] < costs[best]) best = j
            if (best > 0) tops += Match(from + best - 1, costs[best], heard.size)
        }
        val best = tops.minByOrNull { it.cost } ?: return null
        if (best.cost > best.length * FIND_COST) return null
        val other = tops.filter { kotlin.math.abs(it.end - best.end) > best.length / 2 }.minOfOrNull { it.cost } ?: Int.MAX_VALUE
        val margin = other - best.cost
        // Heard (almost) to the letter: a short verse, nearer than the next by a few letters, is enough.
        val exact = best.cost <= best.length * EXACT_COST && margin >= EXACT_MARGIN
        return best.takeIf { exact || margin >= maxOf(MIN_MARGIN, (best.length * MARGIN).toInt()) }
    }

    /**
     * How many letters would change to make [heard] the text of the index ending at each position of
     * [from] until [to], starting anywhere: `[j]` for the text ending before `from + j`.
     */
    private fun align(heard: ByteArray, from: Int, to: Int): IntArray {
        val n = to - from
        var previous = IntArray(n + 1)
        var row = IntArray(n + 1)
        for (i in 1..heard.size) {
            row[0] = i
            val c = heard[i - 1]
            for (j in 1..n) {
                val change = previous[j - 1] + if (index.letters[from + j - 1] == c) 0 else 1
                row[j] = minOf(change, previous[j] + 1, row[j - 1] + 1)
            }
            val t = previous; previous = row; row = t
        }
        return previous
    }

    private companion object {
        const val BUCKET = 16
        const val CANDIDATES = 12
        const val MIN_FIND = 14
        /** The share of letters that may be wrong, to find a place. */
        const val FIND_COST = 0.35f
        /** How much better than any other place it must be: letters, and a share of them. */
        const val MIN_MARGIN = 5
        const val MARGIN = 0.15f
        const val EXACT_COST = 0.07f
        const val EXACT_MARGIN = 3
        /** Taken at once, without waiting for the next text to agree. */
        const val SURE_LENGTH = 30
        const val SURE_COST = 0.15f
        const val AGREE_BACK = 40
        const val AGREE_AHEAD = 120

        const val MIN_FOLLOW = 8
        /** The last letters heard, looked for near the place followed (a few seconds). */
        const val FOLLOW_LETTERS = 32
        const val FOLLOW_BACK = 300
        const val FOLLOW_AHEAD = 300
        const val FOLLOW_COST = 0.4f
        const val SHORT_LETTERS = 16
        const val SHORT_COST = 0.25f
        /** The last letters led back to their words. */
        const val TIMED_LETTERS = 48
        /** What each letter away from the place followed costs: near ones first. */
        const val DISTANCE_COST = 0.03f
    }
}
