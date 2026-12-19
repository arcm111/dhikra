package io.github.arcm111.dhikra.recitation

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Real recitations, as recognised moment by moment, against the time each word is said
 * (quran-align, CC BY 4.0): the word lit is the one said, or next to it.
 */
class WordTimingTest {

    private class Score(var exact: Int = 0, var near: Int = 0, var count: Int = 0) {
        val exactShare get() = exact.toFloat() / count
        val nearShare get() = near.toFloat() / count
        override fun toString() = "exact %.1f%%, or next to it %.1f%%".format(100 * exactShare, 100 * nearShare)
    }

    /** Follows [scene] as the app does: more or less of the sound, oftener or not, as it is followed. */
    private fun follow(scene: JSONObject): Score {
        val truth = scene.getJSONArray("truth").map { getJSONArray(it) }
            .map { it.getDouble(0) to number.getValue(RecitedPlace(it.getInt(2), it.getInt(3), it.getInt(4))) }
        val levels = scene.getJSONArray("loud").map { getDouble(it).toFloat() }
        val windows = scene.getJSONArray("wins").map { getJSONObject(it) }
        val matcher = RecitationMatcher(index)
        val clock = WordClock(index)
        val loudness = Loudness()
        val score = Score()
        var next = 2.0
        var heard: JSONObject? = null
        var key = ""
        for (tick in 0 until levels.size) {
            val time = (tick + 1) / 10.0
            val quiet = loudness.quiet(levels[tick])
            heard?.takeIf { time >= it.getDouble("t") + 0.15 }?.let {
                val (text, times) = it.getJSONArray(key).let { w -> w.getString(0) to w.getJSONArray(1) }
                matcher.hear(text, FloatArray(times.length()) { i -> times.getDouble(i).toFloat() })
                clock.hear(matcher.words, it.getDouble("t").toFloat())
                next = it.getDouble("t") + if (matcher.followed) 0.5 else 1.5
                heard = null
            }
            if (heard == null && time >= next - 0.01) {
                heard = windows.firstOrNull { it.getDouble("t") >= time - 0.01 }
                key = when {
                    matcher.followed || heard?.has("10") != true -> "6p"
                    matcher.place != null || heard?.has("16") != true -> "10"
                    else -> "16"
                }
                next = Double.MAX_VALUE
            }
            val word = clock.wordAt(time.toFloat(), quiet) ?: continue
            val said = truth.lastOrNull { it.first <= time }?.second ?: continue
            score.count++
            if (word == said) score.exact++
            if (word - said in -1..1) score.near++
        }
        return score
    }

    @Test
    fun theWordLit_isTheOneSaid_orNextToIt() {
        javaClass.getResourceAsStream("/recitation/words.jsonl")!!.bufferedReader().forEachLine { line ->
            val scene = JSONObject(line)
            val score = follow(scene)
            val told = "${scene.getString("name")} ${scene.getJSONArray("start")}: $score"
            println(told)
            assertTrue(told, score.count > 250 && score.exactShare > 0.6f && score.nearShare > 0.9f)
        }
    }

    private inline fun <T> JSONArray.map(one: JSONArray.(Int) -> T): List<T> = List(length()) { one(it) }

    private companion object {
        val index by lazy { QuranIndex(RecitationMatcherTest.ayat) }
        /** Each word's number in the Quran. */
        val number by lazy { (0 until index.quranSize).map(index::wordAt).distinct().associateBy(index::placeOfWord) }
    }
}
