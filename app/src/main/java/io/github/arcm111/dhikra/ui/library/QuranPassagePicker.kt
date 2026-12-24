package io.github.arcm111.dhikra.ui.library

import androidx.compose.ui.unit.isSpecified
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import io.github.arcm111.dhikra.ui.components.AyahRosette
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.FlowRow
import io.github.arcm111.dhikra.ui.components.CompactTextField
import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.Quran
import io.github.arcm111.dhikra.data.QuranLookup
import io.github.arcm111.dhikra.data.QuranPassage
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.ui.components.ReaderText
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.theme.ReadingStyles
import io.github.arcm111.dhikra.ui.uiDigits

/** The bundled Quran text, for the screens that pick passages; null where it can't be read (previews). */
val LocalQuranLookup = staticCompositionLocalOf<QuranLookup?> { null }

/** The most ayat a reminder reads: a few, to be read at a glance. */
const val MAX_REMINDER_AYAT = 8

/** Ayat shown in the preview of a passage: longer passages are cut, the reader shows them in full. */
private const val PREVIEW_AYAT = 20

/** The passage the picker's fields name, or null while they don't name a valid one. */
fun quranRefOf(sura: Int, from: String, to: String): QuranRef? {
    val first = ArabicText.toLatinDigits(from).trim().toIntOrNull() ?: return null
    val last = ArabicText.toLatinDigits(to).trim().toIntOrNull() ?: return null
    return QuranRef(sura, first, last).takeIf { it.isValid }
}

/** The default title of a passage of [surah]: «سورة الكهف». */
fun quranTitle(resources: Resources, surah: Surah): String =
    resources.getString(R.string.quran_surah_title, surah.name)

/** The default description of [ref]: the whole surah, «الآية ٢٥٥» or «الآيات ١٩٠ - ٢٠٠». */
fun quranRangeDescription(resources: Resources, ref: QuranRef): String = when {
    ref.from == 1 && ref.to == Quran.ayahCount(ref.sura) -> resources.getString(R.string.quran_whole_surah)
    ref.from == ref.to -> resources.getString(R.string.quran_ayah, uiDigits(ref.from))
    else -> resources.getString(
        R.string.quran_ayat, uiDigits(ref.from), uiDigits(ref.to),
    )
}

/**
 * Picks the ayat a Quran entry reads: a surah (searched by name or number), then a range of its
 * ayat, with a preview of their text. [onPick] receives the surah and the two ayah fields as typed;
 * [passage] is the text read for the passage they name, null while [loading] or when unreadable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranPassagePicker(
    surahs: List<Surah>,
    sura: Int,
    from: String,
    to: String,
    onPick: (sura: Int, from: String, to: String) -> Unit,
    passage: QuranPassage?,
    loading: Boolean,
    showErrors: Boolean,
    modifier: Modifier = Modifier,
    /** Drawn in the place of the passage's preview (a reminder's: its start word picked in it). */
    preview: (@Composable (QuranPassage) -> Unit)? = null,
    /**
     * A reminder's: at most so many ayat, picked as its first ayah and how many from it (two lists),
     * without «the whole surah»; null for the two ayah fields.
     */
    maxAyat: Int? = null,
) {
    val selected = surahs.firstOrNull { it.number == sura }
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val key = ArabicText.searchKey(query)
    val matches = remember(surahs, key) {
        if (key.isEmpty()) surahs
        else surahs.filter { ArabicText.searchKey(it.name).contains(key) || it.number.toString().startsWith(key) }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { open ->
                expanded = open
                if (!open) query = ""
            },
        ) {
            CompactTextField(
                value = if (expanded) query else selected?.let { surahLabel(it) }.orEmpty(),
                onValueChange = {
                    query = it
                    expanded = true
                },
                label = { Text(stringResource(R.string.quran_surah)) },
                placeholder = { Text(stringResource(R.string.quran_surah_hint)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                isError = showErrors && selected == null,
                supportingText = when {
                    selected != null -> {
                        { Text(ayahCount(selected.ayahCount)) }
                    }
                    showErrors -> {
                        { Text(stringResource(R.string.quran_surah_error)) }
                    }
                    else -> null
                },
                singleLine = true,
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded && matches.isNotEmpty(),
                onDismissRequest = {
                    expanded = false
                    query = ""
                },
            ) {
                matches.forEach { surah ->
                    DropdownMenuItem(
                        text = { Text(surahLabel(surah)) },
                        trailingIcon = {
                            Text(
                                text = ayahCount(surah.ayahCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {
                            expanded = false
                            query = ""
                            // A new surah is read whole until a range is chosen; a reminder, its first ayah.
                            onPick(surah.number, uiDigits(1), uiDigits(if (maxAyat != null) 1 else surah.ayahCount))
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }

        if (selected != null) {
            val count = selected.ayahCount
            val first = ArabicText.toLatinDigits(from).trim().toIntOrNull()
            val last = ArabicText.toLatinDigits(to).trim().toIntOrNull()
            val rangeError = stringResource(R.string.quran_range_error, uiDigits(count))
            val fromError = if (first == null || first !in 1..count) rangeError else null
            val toError = when {
                last == null || last !in 1..count -> rangeError
                first != null && last < first -> stringResource(R.string.quran_to_error)
                else -> null
            }
            if (maxAyat != null) {
                // Its first ayah, then how many from it (no more than [maxAyat], nor past the surah's end).
                val start = first?.coerceIn(1, count) ?: 1
                val size = if (first != null && last != null && last >= first) last - first + 1 else 1
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberList(R.string.quran_first_ayah, start, 1..count, Modifier.weight(1f)) { picked ->
                        val kept = size.coerceAtMost(minOf(maxAyat, count - picked + 1))
                        onPick(sura, uiDigits(picked), uiDigits(picked + kept - 1))
                    }
                    NumberList(
                        R.string.quran_ayat_number, size, 1..minOf(maxAyat, count - start + 1), Modifier.weight(1f),
                        error = if (size > maxAyat) stringResource(R.string.reminder_max_ayat, uiDigits(maxAyat)) else null,
                    ) { picked ->
                        onPick(sura, uiDigits(start), uiDigits(start + picked - 1))
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AyahField(R.string.quran_from, from, fromError.takeIf { showErrors || from.isNotBlank() }, Modifier.weight(1f)) {
                        onPick(sura, it, to)
                    }
                    AyahField(R.string.quran_to, to, toError.takeIf { showErrors || to.isNotBlank() }, Modifier.weight(1f)) {
                        onPick(sura, from, it)
                    }
                }
                FilterChip(
                    selected = first == 1 && last == count,
                    onClick = { onPick(sura, uiDigits(1), uiDigits(count)) },
                    label = { Text(stringResource(R.string.quran_whole_surah)) },
                )
            }
            when {
                fromError != null || toError != null -> Unit
                loading -> Text(
                    text = stringResource(R.string.quran_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                passage == null -> Text(
                    text = stringResource(R.string.quran_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                else -> preview?.invoke(passage) ?: PassagePreview(passage)
            }
        }
    }
}

/** Where the Quran texts come from, as Tanzil's terms ask: their name, and a link to their site. */
@Composable
fun QuranSourceNote(modifier: Modifier = Modifier) {
    val url = stringResource(R.string.quran_source_url)
    val linkStyle = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val source = stringResource(R.string.quran_source)
    Text(
        text = buildAnnotatedString {
            append(source)
            append(" • ")
            withLink(LinkAnnotation.Url(url, linkStyle)) { append(url.substringAfter("://")) }
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun surahLabel(surah: Surah): String =
    stringResource(R.string.quran_surah_item, uiDigits(surah.number), surah.name)

@Composable
private fun ayahCount(count: Int): String =
    pluralStringResource(R.plurals.quran_ayah_count, count, uiDigits(count))

/** A number picked from a list ([options]): a reminder's first ayah, or how many ayat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumberList(label: Int, value: Int, options: IntRange, modifier: Modifier, error: String? = null, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }, modifier = modifier) {
        CompactTextField(
            value = uiDigits(value),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { number ->
                DropdownMenuItem(
                    text = { Text(uiDigits(number), fontWeight = if (number == value) FontWeight.SemiBold else null) },
                    onClick = { open = false; onPick(number) },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun AyahField(label: Int, value: String, error: String?, modifier: Modifier, onValueChange: (String) -> Unit) {
    CompactTextField(
        value = value,
        onValueChange = { typed -> onValueChange(typed.filter { it.isDigit() }.take(3)) },
        label = { Text(stringResource(label)) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

/**
 * A reminder's passage ([passage], whole) on the Quran's card, its start and end picked in the text
 * itself: the words of its first ayah each tappable, the start ([word]) marked by a gold pointer
 * above it and lit; the ayat between; the words of its last ayah each tappable too, the end ([end],
 * 0: the whole ayah) marked the same way. The words left out are faded. Two taps: the first picks
 * the word it starts at, the second the word it ends at — the first word of the first ayah, or the
 * last of the last: all of it; a third starts again. The hint says which the next tap picks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartWordPassage(passage: QuranPassage, word: Int, end: Int, onStart: (Int) -> Unit, onEnd: (Int) -> Unit) {
    val colors = ItemType.QURAN.colors()
    val first = passage.ayat.firstOrNull() ?: return
    val last = passage.ayat.last()
    val single = passage.ayat.size == 1
    val firstWords = remember(first) { Quran.words(first.text) }
    val lastWords = remember(last) { Quran.words(last.text) }
    // Between the two: the ayat in the middle (the first ones only, when they are many).
    val middle = passage.ayat.drop(1).dropLast(1)
    val shownMiddle = middle.take(PREVIEW_AYAT - 2)
    val middleText = remember(passage) {
        if (shownMiddle.isEmpty()) "" else ArabicText.withAyahMarkers(QuranPassage(passage.ref, shownMiddle).text) +
            if (shownMiddle.size < middle.size) " …" else ""
    }
    val readingStyle = ReadingStyles.quran(0.85f)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val lineHeight = with(density) { (if (readingStyle.lineHeight.isSpecified) readingStyle.lineHeight else readingStyle.fontSize * 1.5f).toDp() }
    val rosetteDrop = with(density) { (readingStyle.fontSize * 0.14f).toDp() }
    // Whether the next tap picks the end (after the start was picked).
    var pickingEnd by rememberSaveable { mutableStateOf(false) }
    val endAt = if (end in 1 until lastWords.size) end else lastWords.size

    @Composable
    fun Hint(text: Int, active: Boolean = true) = Text(
        stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        color = if (active) colors.accent else colors.ink.copy(alpha = 0.5f),
    )

    @Composable
    fun Words(ayah: io.github.arcm111.dhikra.data.Ayah, words: List<String>, isFirst: Boolean, isLast: Boolean) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            words.forEachIndexed { index, text ->
                val number = index + 1
                val from = if (isFirst) word else 1
                val to = if (isLast) endAt else words.size
                val marked = (isFirst && number == word) || (isLast && end > 0 && number == endAt)
                val kept = number in from..to
                // What a tap picks: in one ayah, the start then the end (a word before the start: a
                // new start); else the first ayah's words the start, the last's the end.
                val movesEnd = if (single) pickingEnd && number >= word else isLast
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(if (marked) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable(onClickLabel = text) {
                            if (movesEnd) {
                                onEnd(if (number >= words.size) 0 else number)
                                pickingEnd = false
                            } else {
                                onStart(number)
                                // One ayah: its end picked next, from the ayah's own end till then.
                                if (single) onEnd(0)
                                pickingEnd = true
                            }
                        }
                        .padding(horizontal = 3.dp),
                ) {
                    // The pointer; the others keep its room, so the line stays even.
                    Icon(
                        Icons.Filled.ArrowDropDown,
                        null,
                        tint = if (marked) MustardDeep else Color.Transparent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(text, style = readingStyle, color = if (kept) colors.ink else colors.ink.copy(alpha = 0.28f))
                }
            }
            // The ayah's number in its rosette, as the ayat between show theirs: under the pointers'
            // room, centred on the line and lowered as they are.
            Column(Modifier.padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(18.dp))
                Box(Modifier.height(lineHeight), contentAlignment = Alignment.Center) {
                    AyahRosette(ayah.number, readingStyle, colors, Modifier.offset(y = rosetteDrop))
                }
            }
        }
    }

    Surface(shape = MaterialTheme.shapes.large, color = colors.container, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (single) {
                Hint(if (pickingEnd) R.string.reminder_end_word_hint else R.string.reminder_start_word_hint)
                Words(first, firstWords, isFirst = true, isLast = true)
            } else {
                Hint(R.string.reminder_start_word_hint, active = !pickingEnd)
                Words(first, firstWords, isFirst = true, isLast = false)
                if (middleText.isNotEmpty()) {
                    ReaderText(
                        text = middleText,
                        style = readingStyle,
                        colors = colors,
                        ornamentalAyahMarkers = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Hint(R.string.reminder_end_word_hint, active = pickingEnd)
                Words(last, lastWords, isFirst = false, isLast = true)
            }
        }
    }
}

/** A deep gold, for a pointer on the Quran's pale card. */
private val MustardDeep = Color(0xFFA9862C)

/** The passage as the reader will show it (its first ayat only when it is long), on the Quran's card. */
@Composable
private fun PassagePreview(passage: QuranPassage) {
    val colors = ItemType.QURAN.colors()
    val shown = passage.ayat.take(PREVIEW_AYAT)
    val text = remember(passage) { ArabicText.withAyahMarkers(QuranPassage(passage.ref, shown).text) }
    Surface(shape = MaterialTheme.shapes.large, color = colors.container, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (passage.ref.opensWithBasmala) {
                Text(
                    text = Quran.BASMALA,
                    style = ReadingStyles.quranOpening(0.85f),
                    color = colors.accent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Laid out like in the reader: pause marks on their words, ayah numbers in rosettes.
            ReaderText(
                text = text,
                style = ReadingStyles.quran(0.85f),
                colors = colors,
                ornamentalAyahMarkers = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (shown.size < passage.ayat.size) {
                Text(
                    text = stringResource(R.string.quran_preview_more, uiDigits(passage.ref.to)),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.ink.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
