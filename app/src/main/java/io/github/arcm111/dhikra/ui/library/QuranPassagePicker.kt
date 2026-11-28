package io.github.arcm111.dhikra.ui.library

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
                            // A new surah is read whole until a range is chosen.
                            onPick(surah.number, uiDigits(1), uiDigits(surah.ayahCount))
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
 * A reminder's passage ([passage], whole) on the Quran's card, its start picked in the text itself:
 * the words of its first ayah each tappable, the start ([word]) marked by a gold pointer above it
 * and lit, the words before it faded; then its number and the next ayat. A tap on a word starts
 * the reminder there (the first word: the whole ayah).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartWordPassage(passage: QuranPassage, word: Int, onWord: (Int) -> Unit) {
    val colors = ItemType.QURAN.colors()
    val first = passage.ayat.firstOrNull() ?: return
    val words = remember(first) { Quran.words(first.text) }
    val rest = passage.ayat.drop(1).take(PREVIEW_AYAT - 1)
    val restText = remember(passage) { if (rest.isEmpty()) "" else ArabicText.withAyahMarkers(QuranPassage(passage.ref, rest).text) }
    val readingStyle = ReadingStyles.quran(0.85f)
    Surface(shape = MaterialTheme.shapes.large, color = colors.container, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.reminder_start_word_hint),
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink.copy(alpha = 0.7f),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                words.forEachIndexed { index, text ->
                    val number = index + 1
                    val start = number == word
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .background(if (start) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable(onClickLabel = text) { onWord(number) }
                            .padding(horizontal = 3.dp),
                    ) {
                        // The start's pointer; the others keep its room, so the line stays even.
                        Icon(
                            Icons.Filled.ArrowDropDown,
                            null,
                            tint = if (start) MustardDeep else Color.Transparent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text,
                            style = readingStyle,
                            color = if (number < word) colors.ink.copy(alpha = 0.28f) else colors.ink,
                        )
                    }
                }
                // The first ayah's number, in its rosette's colour.
                Text(
                    "﴿${uiDigits(first.number)}﴾",
                    style = readingStyle,
                    color = colors.accent,
                    modifier = Modifier.align(Alignment.Bottom).padding(horizontal = 3.dp),
                )
            }
            if (restText.isNotEmpty()) {
                ReaderText(
                    text = restText,
                    style = readingStyle,
                    colors = colors,
                    ornamentalAyahMarkers = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
