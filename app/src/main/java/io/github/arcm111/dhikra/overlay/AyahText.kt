package io.github.arcm111.dhikra.overlay

import io.github.arcm111.dhikra.data.ArabicText

/**
 * An ayah's text as the floating card writes it: where its [words] are (the signs aside, as a
 * recitation's places count them), and its pause [signs], kept on the line of the word they close.
 */
class AyahText private constructor(val text: String, val words: List<IntRange>, val signs: List<IntRange>) {
    companion object {
        private const val NO_BREAK_SPACE = '\u00A0'
        private val TOKEN = Regex("\\S+")

        fun of(text: String): AyahText {
            val words = mutableListOf<IntRange>()
            val signs = mutableListOf<IntRange>()
            val written = StringBuilder(text)
            TOKEN.findAll(text).forEach { token ->
                if (!ArabicText.isQuranicSign(token.value)) {
                    words += token.range
                    return@forEach
                }
                signs += token.range
                // The space to the word it belongs with: before it, but for ۞, which opens the next.
                val space = if (token.value[0] == ArabicText.RUB_EL_HIZB) token.range.last + 1 else token.range.first - 1
                if (space in written.indices) written[space] = NO_BREAK_SPACE
            }
            return AyahText(written.toString(), words, signs)
        }
    }
}
