package io.github.arcm111.dhikra.data

/** Helpers for Arabic text: digits, recitation weight, ayah markers and count parsing. */
object ArabicText {

    /** Arabic "end of ayah" sign. Fonts such as Amiri Quran draw it around the following digits. */
    const val END_OF_AYAH = '۝'

    fun toArabicDigits(value: String): String = buildString(value.length) {
        value.forEach { c -> append(if (c in '0'..'9') ('٠' + (c - '0')) else c) }
    }

    fun toArabicDigits(value: Int): String = toArabicDigits(value.toString())

    fun toLatinDigits(value: String): String = buildString(value.length) {
        value.forEach { c ->
            append(
                when (c) {
                    in '٠'..'٩' -> '0' + (c - '٠')
                    in '۰'..'۹' -> '0' + (c - '۰')
                    else -> c
                }
            )
        }
    }

    /**
     * The number of "spoken" letters in [word], ignoring diacritics (tashkeel), Quranic marks and
     * tatweel. Used to pace the reader highlight proportionally to the length of each word.
     */
    fun letterWeight(word: String): Int =
        word.count { c -> Character.isLetterOrDigit(c) && c != 'ـ' }

    fun totalLetters(text: String): Int = letterWeight(text)

    /** [searchKey], without a first «سورة» or «ال»: what a title is put in order by. */
    fun sortKey(title: String): String = searchKey(title).trim().removePrefix("سوره ").removePrefix("ال")

    /**
     * Titles in alphabetical order, as a list of adhkar is read: the Arabic ones first, without their
     * tashkeel, a first «ال» or a first «سورة» (so «الاستغفار» is with «استغفار»), then the others.
     */
    val titleOrder: Comparator<String> = compareBy<String> { title ->
        sortKey(title).firstOrNull()?.let { it !in '\u0600'..'\u06FF' } ?: true
    }.thenBy { sortKey(it) }

    /**
     * Normalized form of [text] for searching: diacritics, Quranic marks and tatweel removed,
     * alef / hamza / ta marbuta / alef maqsura variants unified, digits made Latin.
     */
    fun searchKey(text: String): String = buildString(text.length) {
        toLatinDigits(text).lowercase().forEach { c ->
            when {
                c == 'ـ' -> Unit
                Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> Unit
                c in "أإآٱ" -> append('ا')
                c == 'ة' -> append('ه')
                c == 'ى' -> append('ي')
                c == 'ؤ' -> append('و')
                c == 'ئ' -> append('ي')
                else -> append(c)
            }
        }
    }.replace(Regex("""\s+"""), " ").trim()

    /** One character of [matchKey]: letter variants unified, marks dropped (null), the rest a space. */
    private fun matchChar(c: Char): Char? = when {
        c == 'ـ' -> null
        Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> null
        Character.getType(c) == Character.FORMAT.toInt() -> null
        c in "أإآٱ" -> 'ا'
        c == 'ة' -> 'ه'
        c == 'ى' -> 'ي'
        c == 'ؤ' -> 'و'
        c == 'ئ' -> 'ي'
        Character.isLetterOrDigit(c) -> c
        else -> ' '
    }

    /**
     * Text for matching a quoted phrase to its source: like [searchKey], and punctuation as spaces
     * too. (The same as `match_key` in tools/guide, which checks every excerpt at build time.)
     */
    fun matchKey(text: String): String = buildString(text.length) {
        text.forEach { c -> matchChar(c)?.let { if (it != ' ' || (isNotEmpty() && last() != ' ')) append(it) } }
    }.trim()

    /**
     * Where [excerpt] is in [text], as a range of [text] (with its tashkeel), compared by [matchKey];
     * null when it is not there.
     */
    fun locate(text: String, excerpt: String): IntRange? {
        val needle = matchKey(excerpt)
        if (needle.isEmpty()) return null
        val key = StringBuilder(text.length)
        val origin = ArrayList<Int>(text.length)
        text.forEachIndexed { i, c ->
            val m = matchChar(c) ?: return@forEachIndexed
            if (m == ' ' && (key.isEmpty() || key.last() == ' ')) return@forEachIndexed
            key.append(m)
            origin.add(i)
        }
        val at = key.indexOf(needle)
        if (at < 0) return null
        var end = origin[at + needle.length - 1]
        // Keep the marks on the last letter.
        while (end + 1 < text.length && matchChar(text[end + 1]) == null) end++
        return origin[at]..end
    }

    private val ayahNumber = Regex("""[(﴿]\s*([0-9٠-٩۰-۹]+)\s*[)﴾]""")

    /** Converts "(12)" / "(١٢)" ayah numbers into the ornamental end-of-ayah sign. */
    fun withAyahMarkers(text: String): String = ayahNumber.replace(text) { m ->
        " $END_OF_AYAH${toArabicDigits(toLatinDigits(m.groupValues[1]))} "
    }.replace(Regex("""[ \t]{2,}"""), " ").trim()

    fun isAyahMarker(token: String): Boolean = token.firstOrNull() == END_OF_AYAH

    /** Sign written before the first word of each quarter of hizb. */
    const val RUB_EL_HIZB = '۞'

    /**
     * Whether [token] is a Quranic sign the mushaf text writes as a word of its own: a pause mark
     * (ۖ ۗ ۚ ۛ...), the sajdah sign ۩ or the rub el hizb ۞. Signs are not read aloud.
     */
    fun isQuranicSign(token: String): Boolean =
        token.isNotEmpty() && token[0] != END_OF_AYAH && token.all { it in 'ۖ'..'ۭ' }

    private val trailingCount =
        Regex("""\(\s*(?:([0-9٠-٩۰-۹]+)\s*(?:مرة|مره|مرات|مرّات)?|(مرة واحدة|مره واحده))\s*\)\s*[.،]?\s*$""")

    /**
     * Detects a trailing repeat count such as "(٣ مرات)", "(100 مرة)" or "(مرة واحدة)" at the end of
     * [text]. Returns the text without it and the parsed count, or null when none is present.
     */
    fun extractTrailingCount(text: String): Pair<String, Int>? {
        val match = trailingCount.find(text) ?: return null
        val count = match.groupValues[1].takeIf { it.isNotEmpty() }
            ?.let { toLatinDigits(it).toIntOrNull() } ?: 1
        return text.substring(0, match.range.first).trimEnd() to count.coerceAtLeast(1)
    }
}
