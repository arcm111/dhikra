package io.github.arcm111.dhikra.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.drawText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.BaselineShift
import android.icu.text.MessageFormat
import android.icu.util.ULocale
import android.os.SystemClock
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.ui.theme.ElementColors

/**
 * A word (or whitespace / ayah marker / Quranic sign) of a text that can be read progressively.
 * Signs (pause marks, ۩, ۞) weigh nothing: the highlight never stops on them.
 */
private class Token(val text: String, val isMarker: Boolean, val isSign: Boolean, val endWeight: Float) {
    /** The rub el hizb sign, which belongs to the word after it rather than the one before. */
    val opensAyah: Boolean get() = isSign && text[0] == ArabicText.RUB_EL_HIZB

    /** A sign made of combining marks: the pause marks, as against ۞ and ۩. */
    val isCombining: Boolean get() = text.all { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
}

/** A pause sign's size (of the text's) and how far it is lowered (a share of its size), see [buildReaderText]. */
private const val SIGN_SIZE = 0.85f
private const val SIGN_SHIFT = -0.45f

/**
 * The text cut into runs of whitespace and of everything else, in one pass. (Not
 * `Regex.findAll`: it makes a new matcher for each match, and on Android each one copies the whole
 * text — a long surah's 13,000 tokens took most of a second.)
 */
private fun tokenize(text: String): List<Token> {
    // The regex `\s` (ASCII whitespace), as before.
    fun space(c: Char) = c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\u000C' || c == '\r'
    val tokens = ArrayList<Token>()
    var cumulative = 0f
    var start = 0
    while (start < text.length) {
        val blank = space(text[start])
        var end = start + 1
        while (end < text.length && space(text[end]) == blank) end++
        val value = text.substring(start, end)
        val isMarker = ArabicText.isAyahMarker(value)
        val isSign = !isMarker && ArabicText.isQuranicSign(value)
        cumulative += when {
            value.isBlank() || isSign -> 0f
            isMarker -> MARKER_PAUSE_WEIGHT
            else -> ArabicText.letterWeight(value).coerceAtLeast(1).toFloat()
        }
        tokens += Token(value, isMarker, isSign, cumulative)
        start = end
    }
    return tokens
}

private const val MARKER_PAUSE_WEIGHT = 2f
private const val AYAH_ID_PREFIX = "ayah:"
private const val NO_BREAK_SPACE = " "

/** One pixel of safety per line so a justified line never wraps differently than measured. */
private const val JUSTIFY_SAFETY_PX = 1f

/**
 * Displays [text] with an optional "reader" effect: while [playing], words are highlighted one
 * after another at [lettersPerSecond], like a teleprompter guiding the recitation. Changing
 * [cycle] restarts the effect from the first word (one cycle == one repetition).
 *
 * @param ornamentalAyahMarkers draws ayah numbers as gold rosettes (mushaf style) instead of
 * relying on the font's ۝ sign. Each marker is kept on the same line as the word it closes.
 * @param onCycleStart receives the uptime (ms) at which the current cycle started.
 * @param onReachedEnd called with true when the highlight reached the last word of the cycle.
 * @param onProgress called on every frame of a cycle with how far the highlight is through the
 * text (0 to 1), so a scrolling container can follow it.
 * @param onTextLayout receives the text's layout, so its lines can be cut into pages.
 */
@Composable
fun ReaderText(
    text: String,
    style: TextStyle,
    colors: ElementColors,
    modifier: Modifier = Modifier,
    playing: Boolean = false,
    cycle: Int = 0,
    lettersPerSecond: Float = 7f,
    ornamentalAyahMarkers: Boolean = false,
    onCycleStart: (Long) -> Unit = {},
    onReachedEnd: (Boolean) -> Unit = {},
    onProgress: (Float) -> Unit = {},
    onTextLayout: (TextLayoutResult) -> Unit = {},
    /** Receives where the ayat and their words lie, once laid out (a whole surah's text). */
    onAyatLayout: ((AyatLayout) -> Unit)? = null,
) {
    val tokens = remember(text) { tokenize(text) }
    var current by remember(text) { mutableIntStateOf(-1) }
    val speed by rememberUpdatedState(lettersPerSecond)
    val cycleStart by rememberUpdatedState(onCycleStart)
    val reachedEnd by rememberUpdatedState(onReachedEnd)
    val progress by rememberUpdatedState(onProgress)

    LaunchedEffect(playing, cycle, tokens) {
        reachedEnd(false)
        if (!playing) {
            current = -1
            return@LaunchedEffect
        }
        val start = SystemClock.uptimeMillis()
        val totalWeight = tokens.lastOrNull()?.endWeight ?: 0f
        cycleStart(start)
        current = 0
        progress(0f)
        while (current < tokens.size) {
            withFrameMillis { }
            val readWeight = (SystemClock.uptimeMillis() - start) / 1000f * speed
            val index = tokens.indexOfFirst { it.endWeight > readWeight }
                .let { if (it < 0) tokens.size else it }
            if (index != current) current = index
            if (totalWeight > 0f) progress((readWeight / totalWeight).coerceIn(0f, 1f))
        }
        // Highlight reached the end: wait for the user's tap (which starts the next cycle).
        reachedEnd(true)
    }

    // Ayah numbers present in the text, with their spoken form (for screen readers).
    val markers = remember(tokens, ornamentalAyahMarkers) {
        if (!ornamentalAyahMarkers) emptyMap()
        else tokens.filter { it.isMarker }.map { it.text.drop(1) }.distinct()
            .associateWith(::spokenAyahNumber)
    }
    // One entry per ayah number: the number travels in the id, not in the alternate text.
    val inlineContent = remember(markers, colors, style.fontSize) {
        markers.keys.associate { number ->
            val long = number.length > 2
            AYAH_ID_PREFIX + number to ayahMarker(
                number = number,
                widthEm = if (long) 1.62f else 1.26f,
                colors = colors,
                numberSize = style.fontSize * (if (long) 0.40f else 0.45f),
                fontSize = style.fontSize,
            )
        }
    }
    val textStyle = style.copy(color = colors.ink)

    // The rosettes, drawn over the text where their placeholders lie (in the text's order), lowered
    // onto the middle of the letters (the font's metrics reach far above them).
    var laid by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val laidOut: (TextLayoutResult) -> Unit = { laid = it; onTextLayout(it) }
    val numbers = remember(tokens, ornamentalAyahMarkers) {
        if (!ornamentalAyahMarkers) emptyList() else tokens.filter { it.isMarker }.map { it.text.drop(1) }
    }
    val numberMeasurer = rememberTextMeasurer(cacheSize = 32)
    val rosettes = if (numbers.isEmpty()) Modifier else Modifier.drawWithContent {
        drawContent()
        val layout = laid ?: return@drawWithContent
        val drop = (style.fontSize * MARKER_DROP).toPx()
        layout.placeholderRects.forEachIndexed { i, placed ->
            val number = numbers.getOrNull(i) ?: return@forEachIndexed
            val rect = placed?.translate(0f, drop) ?: return@forEachIndexed
            drawAyahRosette(rect, colors.accent)
            val numberSize = style.fontSize * (if (number.length > 2) 0.40f else 0.45f)
            val label = numberMeasurer.measure(number, ayahNumberStyle(numberSize, colors.ink), maxLines = 1, softWrap = false)
            drawText(label, topLeft = Offset(rect.center.x - label.size.width / 2f, rect.center.y - label.size.height / 2f))
        }
    }
    // The platform's justification ignores inline content (the rosettes would drift away from
    // their slots), so a justified text with rosettes is justified here, by widening its spaces.
    if (markers.isEmpty() || style.textAlign != TextAlign.Justify) {
        val annotated = remember(tokens, current, colors, markers) {
            buildReaderText(tokens, current, colors, markers, inlineContent, justification = null)
        }
        Text(
            text = annotated.text,
            style = textStyle,
            inlineContent = inlineContent,
            modifier = modifier.then(rosettes),
            onTextLayout = { layout ->
                laidOut(layout)
                onAyatLayout?.invoke(ayatLayout(layout, tokens, annotated.tokenStarts))
            },
        )
        return
    }

    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val startAligned = textStyle.copy(textAlign = TextAlign.Start)
        val justification = remember(tokens, markers, inlineContent, startAligned, width, density) {
            if (width == Constraints.Infinity) {
                null
            } else {
                fun measure(text: ReaderString) = measurer.measure(
                    text = text.text,
                    style = startAligned,
                    placeholders = text.placeholders,
                    constraints = Constraints(maxWidth = width),
                    density = density,
                )
                val natural = buildReaderText(tokens, -1, colors, markers, inlineContent, justification = null)
                justify(tokens, natural, measure(natural), width, density)
            }
        }
        val annotated = remember(tokens, current, colors, markers, justification) {
            buildReaderText(tokens, current, colors, markers, inlineContent, justification)
        }
        Text(
            text = annotated.text,
            style = startAligned,
            inlineContent = inlineContent,
            modifier = rosettes,
            onTextLayout = { layout ->
                laidOut(layout)
                onAyatLayout?.invoke(ayatLayout(layout, tokens, annotated.tokenStarts))
            },
        )
    }
}

/**
 * Where the ayat of a text laid out lie, and their words (the signs written as words of their own
 * not counted). The text's ayat follow each other from [firstAyah], each closed by its marker.
 */
class AyatLayout internal constructor(
    private val layout: TextLayoutResult,
    private val firstAyah: Int,
    /** Where each word starts in the text. */
    private val words: IntArray,
    /** Each ayah's first word, in [words] (and, last, the number of words). */
    private val ayat: IntArray,
    /** Where each ayah's marker is in the text. */
    private val markers: IntArray,
) {
    /** The top of the line of the [word]th word (from 1) of [ayah], or of the [ahead]th after it; null: not here. */
    fun lineTop(ayah: Int, word: Int, ahead: Int = 0): Float? {
        val i = ayah - firstAyah
        if (i !in markers.indices || words.isEmpty()) return null
        val at = (ayat[i] + word - 1).coerceIn(ayat[i], maxOf(ayat[i], ayat[i + 1] - 1)) + ahead
        return layout.getLineTop(layout.getLineForOffset(words[at.coerceAtMost(words.lastIndex)]))
    }

    /** The ayat that end on the lines from [top] to [bottom]; null: none does. */
    fun endingBetween(top: Int, bottom: Int): IntRange? {
        val ends = markers.indices.filter { i -> layout.getLineTop(layout.getLineForOffset(markers[i])).let { it >= top - 1 && it < bottom - 1 } }
        return if (ends.isEmpty()) null else firstAyah + ends.first()..firstAyah + ends.last()
    }

    /** The part of each line [ayah] is on, to be lit (not the line's margins); null: not here. */
    fun shape(ayah: Int): List<Rect>? {
        val i = ayah - firstAyah
        if (i !in markers.indices || ayat[i] > words.lastIndex) return null
        return shape(words[ayat[i]], markers[i] + 1)
    }

    /** The same of the [word]th word (from 1) of [ayah] alone, without the signs after it. */
    fun wordShape(ayah: Int, word: Int): List<Rect>? {
        val i = ayah - firstAyah
        if (i !in markers.indices || word < 1) return null
        val at = ayat[i] + word - 1
        if (at >= ayat[i + 1] || at > words.lastIndex) return null
        val text = layout.layoutInput.text
        val from = words[at]
        var to = from
        while (to < markers[i] && !text[to].isWhitespace() && text[to] != '\uFFFD') to++
        return if (to > from) shape(from, to) else null
    }

    private fun shape(from: Int, to: Int): List<Rect> =
        (layout.getLineForOffset(from)..layout.getLineForOffset(to - 1)).mapNotNull { line ->
            val start = maxOf(from, layout.getLineStart(line))
            val end = minOf(to, layout.getLineEnd(line, visibleEnd = true))
            if (start >= end) return@mapNotNull null
            val on = layout.getPathForRange(start, end).getBounds()
            Rect(
                left = maxOf(on.left, layout.getLineLeft(line)),
                top = on.top,
                right = minOf(on.right, layout.getLineRight(line)),
                bottom = on.bottom,
            ).takeIf { it.width > 0f }
        }
}

private fun ayatLayout(layout: TextLayoutResult, tokens: List<Token>, starts: IntArray): AyatLayout {
    val words = ArrayList<Int>(tokens.size / 2)
    val ayat = arrayListOf(0)
    val markers = ArrayList<Int>()
    var first = 1
    tokens.forEachIndexed { i, token ->
        when {
            token.isMarker -> {
                if (markers.isEmpty()) first = ArabicText.toLatinDigits(token.text.drop(1)).toIntOrNull() ?: 1
                markers += starts[i]
                ayat += words.size
            }
            !token.isSign && token.text.isNotBlank() -> words += starts[i]
        }
    }
    return AyatLayout(layout, first, words.toIntArray(), ayat.toIntArray(), markers.toIntArray())
}

/** The text with its reading-progress colors, rosette placeholders and optional justification. */
private class ReaderString(
    val text: AnnotatedString,
    /** Offset of each token in [text]. */
    val tokenStarts: IntArray,
    val placeholders: List<AnnotatedString.Range<Placeholder>>,
)

/** Line ends turned into hard breaks, and the extra spacing given to each stretchable space. */
private class Justification(val breaks: Set<Int>, val stretch: Map<Int, TextUnit>)

private fun buildReaderText(
    tokens: List<Token>,
    current: Int,
    colors: ElementColors,
    markers: Map<String, String>,
    inlineContent: Map<String, InlineTextContent>,
    justification: Justification?,
): ReaderString {
    val starts = IntArray(tokens.size)
    val placeholders = mutableListOf<AnnotatedString.Range<Placeholder>>()
    val markerStyle = SpanStyle(color = colors.accent)
    val signStyle = SpanStyle(color = colors.accent, fontSize = SIGN_SIZE.em, baselineShift = BaselineShift(SIGN_SHIFT))
    val readStyle = SpanStyle(color = colors.ink)
    val currentStyle = SpanStyle(color = colors.accent, background = colors.highlight)
    val upcomingStyle = SpanStyle(color = colors.ink.copy(alpha = 0.38f))
    val text = buildAnnotatedString {
        tokens.forEachIndexed { index, token ->
            starts[index] = length
            val number = if (token.isMarker) token.text.drop(1) else null
            val spoken = number?.let(markers::get)
            if (number != null && spoken != null) {
                val id = AYAH_ID_PREFIX + number
                val start = length
                appendInlineContent(id, spoken)
                inlineContent[id]?.let { placeholders += AnnotatedString.Range(it.placeholder, start, length) }
                return@forEachIndexed
            }
            val value = when {
                justification?.breaks?.contains(index) == true -> "\n"
                // A no-break space glues every ayah marker and pause sign to the word it closes
                // (a line never starts with one), and ۞ to the word it opens.
                isGlue(tokens, index) -> NO_BREAK_SPACE
                else -> token.text
            }
            val colorStyle = when {
                // A pause sign (ۖ ۗ ۚ ج صلى…) sits over the space after the word it closes, as in the
                // mushaf: the font draws it so high that, with the reading line height, it floated
                // between the lines, apart from its word. Lowered, a little smaller, in gold.
                token.isSign && token.isCombining -> signStyle
                token.isMarker || token.isSign -> markerStyle
                current < 0 -> null
                token.text.isBlank() -> null
                index < current -> readStyle
                index == current -> currentStyle
                else -> upcomingStyle
            }
            val stretch = justification?.stretch?.get(index)
            val spanStyle = if (stretch != null) (colorStyle ?: SpanStyle()).copy(letterSpacing = stretch) else colorStyle
            if (spanStyle == null) append(value) else withStyle(spanStyle) { append(value) }
        }
    }
    return ReaderString(text, starts, placeholders)
}

/**
 * Whether the space [index] is drawn as a no-break space, so a line never starts with an ayah
 * marker or a pause sign (they stay with the word they close) nor ends with ۞ (it stays with the
 * word it opens).
 */
private fun isGlue(tokens: List<Token>, index: Int): Boolean {
    val token = tokens[index]
    if (token.text.isNotBlank() || '\n' in token.text) return false
    val next = tokens.getOrNull(index + 1)
    val previous = tokens.getOrNull(index - 1)
    return (next != null && (next.isMarker || (next.isSign && !next.opensAyah))) ||
        previous?.opensAyah == true
}

/**
 * Computes a full justification from the natural (start-aligned) layout: every line but the last
 * of a paragraph ends with a hard break at its natural break point, and its plain spaces share
 * the remaining width. Glue spaces before ayah markers keep their natural width.
 */
private fun justify(
    tokens: List<Token>,
    natural: ReaderString,
    layout: TextLayoutResult,
    width: Int,
    density: Density,
): Justification {
    val lastLine = layout.lineCount - 1
    if (lastLine <= 0) return Justification(emptySet(), emptyMap())
    val breaks = mutableSetOf<Int>()
    val spacesByLine = HashMap<Int, MutableList<Int>>()
    tokens.forEachIndexed { index, token ->
        if (!token.text.isBlank() || '\n' in token.text || isGlue(tokens, index)) return@forEachIndexed
        val start = natural.tokenStarts[index]
        val line = layout.getLineForOffset(start)
        if (line >= lastLine) return@forEachIndexed
        if (start + token.text.length >= layout.getLineEnd(line)) breaks += index
        else spacesByLine.getOrPut(line) { mutableListOf() } += index
    }
    val stretch = HashMap<Int, TextUnit>()
    spacesByLine.forEach { (line, spaces) ->
        // Lines closing a paragraph stay natural, like in any justified text.
        val endsParagraph = natural.text.text.getOrNull(layout.getLineEnd(line) - 1) == '\n'
        val slack = width - (layout.getLineRight(line) - layout.getLineLeft(line)) - JUSTIFY_SAFETY_PX
        if (endsParagraph || slack <= 0f) return@forEach
        val extra = with(density) { (slack / spaces.size).toSp() }
        spaces.forEach { stretch[it] = extra }
    }
    return Justification(breaks, stretch)
}

/**
 * Accessible text of an ayah marker: the number spelled out in Arabic ("تسعة"), falling back to
 * "آية". Letters rather than digits keep the marker inside the surrounding right-to-left run.
 */
private fun spokenAyahNumber(number: String): String = synchronized(spokenNumbers) {
    spokenNumbers.getOrPut(number) {
        runCatching { spellout.format(arrayOf<Any>(ArabicText.toLatinDigits(number).toLong())) }
            .getOrNull()?.takeIf { text -> text.isNotBlank() && text.none { it.isDigit() } } ?: "آية"
    }
}

/**
 * The ICU spell-out, made once, and the numbers already spelled out: making the formatter (its rules
 * read anew) for each of a long surah's ayat took half a second opening it.
 */
private val spellout by lazy { MessageFormat("{0,spellout}", ULocale("ar")) }
private val spokenNumbers = HashMap<String, String>()

private fun ayahMarker(number: String, widthEm: Float, colors: ElementColors, numberSize: TextUnit, fontSize: TextUnit) =
    InlineTextContent(
        placeholder = Placeholder(
            width = widthEm.em,
            height = 1.26.em,
            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
        ),
    ) {
        // Nothing here: the rosettes are drawn over the text in one go ([rosettes]) — a composable
        // (and a text layout) for each of a long surah's ayat made opening it slow. The placeholder
        // keeps its room in the line.
    }

/** How far the ayah rosettes are lowered from the text's centre, a share of the font size. */
private const val MARKER_DROP = 0.14f

/**
 * An ayah's [number] in its rosette, as [ReaderText] draws them among the words, on its own: for a
 * passage laid out word by word (a reminder's start and end picked in it), so its numbers match.
 */
@Composable
fun AyahRosette(number: Int, style: TextStyle, colors: ElementColors, modifier: Modifier = Modifier) {
    val label = io.github.arcm111.dhikra.ui.uiDigits(number)
    val long = label.length > 2
    val density = androidx.compose.ui.platform.LocalDensity.current
    val width = with(density) { (style.fontSize * (if (long) 1.62f else 1.26f)).toDp() }
    val height = with(density) { (style.fontSize * 1.26f).toDp() }
    val measurer = rememberTextMeasurer()
    androidx.compose.foundation.Canvas(modifier.size(width, height)) {
        drawAyahRosette(androidx.compose.ui.geometry.Rect(Offset.Zero, size), colors.accent)
        val numberSize = style.fontSize * (if (long) 0.40f else 0.45f)
        val text = measurer.measure(label, ayahNumberStyle(numberSize, colors.ink), maxLines = 1, softWrap = false)
        drawText(text, topLeft = Offset(center.x - text.size.width / 2f, center.y - text.size.height / 2f))
    }
}
