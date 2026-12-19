package io.github.arcm111.dhikra.recitation

import io.github.arcm111.dhikra.data.ArabicText

/** A place in a recitation: the [word]th word (from 1, signs aside) of [ayah] in [sura]; ayah 0 is the basmala before it. */
data class RecitedPlace(val sura: Int, val ayah: Int, val word: Int)

/** An ayah's text as the index takes it: without the basmala the bundled text writes before a surah's first. */
data class IndexedAyah(val sura: Int, val ayah: Int, val text: String)

/** The letters recognised, and when each was said (seconds), if known. */
class Heard(val letters: ByteArray, val times: FloatArray?)

/** A word (its number in the whole Quran) heard, beginning at [at] (seconds). */
data class HeardWord(val word: Int, val at: Float)

/**
 * The whole Quran as one run of bare letters — those the recognition model writes, without the
 * spaces between words, which it often misplaces — with the word each letter belongs to, and where
 * every four letters in a row are found. After it, the phrases said around a recitation ([AROUND]),
 * to tell them from the ayat they are like.
 */
class QuranIndex(ayat: List<IndexedAyah>) {

    /** The letters, 1 to [LETTERS]. */
    val letters: ByteArray
    /** Each letter's word, in [places]. */
    private val wordOf: IntArray
    /** Each word's place: surah, ayah and word, packed. */
    private val places: IntArray
    /** Where each word's letters start, and (last) where they all end. */
    private val wordStarts: IntArray
    /** How long each word takes to recite, next to the others. */
    private val lengths: FloatArray
    /** Where each run of four letters is: its positions are `positions[starts[g] until starts[g + 1]]`. */
    private val starts: IntArray
    private val positions: IntArray

    val size: Int get() = letters.size

    /** Where the Quran ends, and [AROUND] begins. */
    val quranSize: Int

    init {
        var text = ByteArray(400_000)
        var words = IntArray(400_000)
        val packed = ArrayList<Int>(85_000)
        val firsts = ArrayList<Int>(85_000)
        val long = ArrayList<Float>(85_000)
        var n = 0
        var quran = 0
        (ayat + AROUND.map { IndexedAyah(0, 0, it) }).forEach { ayah ->
            if (ayah.sura > 0) quran = -1 else if (quran < 0) quran = n
            spokenWords(ayah.text).forEachIndexed { i, word ->
                var any = false
                val first = n
                word.forEach { c ->
                    val letter = letterOf(c)
                    if (letter > 0) {
                        if (n == text.size) { text = text.copyOf(n * 2); words = words.copyOf(n * 2) }
                        text[n] = letter.toByte()
                        words[n++] = packed.size
                        any = true
                    }
                }
                if (any) {
                    packed += (ayah.sura shl 20) or (ayah.ayah shl 10) or (i + 1)
                    firsts += first
                    long += lengthOf(word)
                }
            }
        }
        quranSize = quran
        letters = text.copyOf(n)
        wordOf = words.copyOf(n)
        places = packed.toIntArray()
        wordStarts = (firsts + n).toIntArray()
        lengths = long.toFloatArray()
        starts = IntArray(GRAMS + 1)
        for (i in 0..n - GRAM) starts[gram(letters, i) + 1]++
        for (g in 0 until GRAMS) starts[g + 1] += starts[g]
        positions = IntArray(starts[GRAMS])
        val next = starts.copyOf()
        for (i in 0..n - GRAM) positions[next[gram(letters, i)]++] = i
    }

    /** The place of the letter at [position]. */
    fun place(position: Int): RecitedPlace = placeOfWord(wordAt(position))

    /** The word (its number in the whole Quran) of the letter at [position]. */
    fun wordAt(position: Int): Int = wordOf[position.coerceIn(0, quranSize - 1)]

    /** The position of the first letter of [word]. */
    fun wordStart(word: Int): Int = wordStarts[word]

    /** How long [word] takes to recite, next to the others. */
    fun length(word: Int): Float = lengths[word]

    /** Whether [word] is the last of its ayah. */
    fun endsAyah(word: Int): Boolean = word + 1 >= places.size || places[word] shr 10 != places[word + 1] shr 10

    /** Whether [word] is the last of its surah. */
    fun endsSura(word: Int): Boolean = word + 1 >= places.size || places[word] shr 20 != places[word + 1] shr 20

    fun placeOfWord(word: Int): RecitedPlace {
        val p = places[word]
        return RecitedPlace(p shr 20, (p shr 10) and 0x3FF, p and 0x3FF)
    }

    /** Where the four letters of [heard] from [at] are found. */
    inline fun forEachMatch(heard: ByteArray, at: Int, action: (Int) -> Unit) {
        val g = gram(heard, at)
        for (i in first(g) until first(g + 1)) action(position(i))
    }

    @PublishedApi internal fun first(gram: Int) = starts[gram]
    @PublishedApi internal fun position(i: Int) = positions[i]
    @PublishedApi internal fun gram(text: ByteArray, at: Int): Int {
        var g = 0
        for (i in at until at + GRAM) g = g * (LETTERS + 1) + text[i]
        return g
    }

    companion object {
        const val GRAM = 4
        const val LETTERS = 29

        /**
         * Said around a recitation, or in the prayer, and not the Quran: seeking refuge is nearly
         * 16:98, which it would otherwise be taken for at the start of most recitations.
         */
        private val AROUND = listOf(
            "أعوذ بالله من الشيطان الرجيم بسم الله الرحمن الرحيم",
            "أعوذ بالله السميع العليم من الشيطان الرجيم بسم الله الرحمن الرحيم",
            "أعوذ بالله من الشيطن الرجيم",
            "صدق الله العظيم",
            "الله أكبر الله أكبر",
            "سمع الله لمن حمده ربنا ولك الحمد",
            "السلام عليكم ورحمة الله وبركاته",
            "أشهد أن لا إله إلا الله أشهد أن محمدا رسول الله",
        )
        private const val GRAMS = (LETTERS + 1) * (LETTERS + 1) * (LETTERS + 1) * (LETTERS + 1)

        /** The letters the model writes, in its order. */
        private const val ALPHABET = "ءابتثجحخدذرزسشصضطظعغفقكلمنهوي"

        /** The words of an ayah read aloud: the signs written as words of their own (ۖ ۞ ۩…) left out. */
        fun spokenWords(text: String): List<String> =
            text.split(' ').filter { it.isNotEmpty() && !ArabicText.isQuranicSign(it) }

        private const val MADD = '\u0653'
        private const val SHADDA = '\u0651'

        /**
         * How long a [word] takes to recite, in letters: more for a madd, a doubled letter (the more
         * for a nun or a mim: its ghunnah), a small letter read long, a tanween. Measured from the
         * words' times in eight reciters' recordings.
         */
        private fun lengthOf(word: String): Float {
            var length = 0.2f
            var letter = ' '
            word.forEach { c ->
                length += when {
                    c == 'آ' -> 5f
                    c == MADD -> 4f
                    c == SHADDA -> if (letter == 'ن' || letter == 'م') 2.6f else 0.6f
                    c in "\u0670\u06E5\u06E6" -> 0.85f
                    c in "\u064B\u064C\u064D" -> 1.75f
                    letterOf(c) > 0 -> 1f
                    else -> 0f
                }
                if (letterOf(c) > 0) letter = c
            }
            return length
        }

        /** [c] as a letter (1 to [LETTERS]), its written forms as one; 0 when it is none. */
        private fun letterOf(c: Char): Int = when (c) {
            'أ', 'إ', 'آ', 'ٱ' -> 2
            'ة' -> 27
            'ى', 'ئ' -> 29
            'ؤ' -> 28
            else -> ALPHABET.indexOf(c) + 1
        }

        /** The letters of a text recognised, as the index writes them. */
        fun lettersOf(text: String): ByteArray = heard(text).letters

        /** [text] as recognised, with when each of its characters was said ([times], seconds), if known. */
        fun heard(text: String, times: FloatArray? = null): Heard {
            val letters = ByteArray(text.length)
            val at = if (times != null && times.size == text.length) FloatArray(text.length) else null
            var n = 0
            text.forEachIndexed { i, c ->
                val letter = letterOf(c)
                if (letter > 0) {
                    at?.set(n, times!![i])
                    letters[n++] = letter.toByte()
                }
            }
            return Heard(letters.copyOf(n), at?.copyOf(n))
        }
    }
}
