package io.github.arcm111.dhikra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.DhikraKind
import io.github.arcm111.dhikra.data.ImportItem
import io.github.arcm111.dhikra.data.ImportReview
import io.github.arcm111.dhikra.data.ImportStatus
import io.github.arcm111.dhikra.ui.components.EditorPopup
import io.github.arcm111.dhikra.ui.components.EditorPopupTitle
import io.github.arcm111.dhikra.ui.components.PopupNotice
import io.github.arcm111.dhikra.ui.components.icon
import io.github.arcm111.dhikra.ui.home.colors
import io.github.arcm111.dhikra.ui.home.label

/**
 * A Dhikra file opened, before anything is imported: what it is (a program and its sections, or
 * favourites, the reminders' texts, a few texts), and each text and group it brings with how it
 * stands against the library — new, already here, here under another name (then the library's is
 * used), or in conflict with the library's own (marked in orange, each with the choice to keep the
 * phone's or take the file's). Nothing changes until "Import".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImportReviewDialog(
    review: ImportReview,
    onImport: (takeTheirs: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var takeTheirs by remember(review) { mutableStateOf(emptySet<String>()) }
    val program = review.content.bundle.program
    val title = when (review.kind) {
        DhikraKind.PROGRAM -> R.string.import_title
        DhikraKind.FAVOURITES -> R.string.import_favourites_title
        DhikraKind.REMINDERS -> R.string.import_reminders_title
        DhikraKind.ITEMS -> R.string.import_items_title
    }
    // The conflicts first, then the new, the similar and those already here.
    val ordered = review.items.sortedBy { listOf(ImportStatus.CONFLICT, ImportStatus.NEW, ImportStatus.SIMILAR, ImportStatus.SAME).indexOf(it.status) }
    EditorPopup(
        title = {
            EditorPopupTitle(
                title = stringResource(title),
                subtitle = if (review.kind == DhikraKind.PROGRAM) program.name.ifBlank { stringResource(R.string.default_program_name) } else null,
            )
        },
        onDismiss = onDismiss,
        onSave = { onImport(takeTheirs) },
        dirty = false,
        // A confirmation: offered as it is, nothing needs changing first.
        saveNeedsChange = false,
        saveLabel = stringResource(R.string.import_confirm),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "summary") {
                Text(
                    when (review.kind) {
                        DhikraKind.PROGRAM -> stringResource(
                            R.string.import_message,
                            program.name.ifBlank { stringResource(R.string.default_program_name) },
                            uiDigits(program.sections.size),
                            uiDigits(program.itemCount),
                        )
                        DhikraKind.FAVOURITES -> stringResource(R.string.import_favourites_message, uiDigits(review.content.refs.size))
                        DhikraKind.REMINDERS -> stringResource(R.string.import_reminders_message, uiDigits(review.content.refs.size))
                        DhikraKind.ITEMS -> stringResource(R.string.import_items_message)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (review.items.isNotEmpty()) {
                item(key = "counts") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImportStatus.entries.forEach { status ->
                            val count = review.count(status)
                            if (count > 0) StatusChip(status, stringResource(status.countLabel, uiDigits(count)))
                        }
                    }
                }
            }
            if (review.conflicts.isNotEmpty()) {
                item(key = "conflictNotice") { PopupNotice(stringResource(R.string.import_conflicts_notice, uiDigits(review.conflicts.size))) }
            }
            items(ordered, key = { it.ref }) { item ->
                ImportRow(
                    item = item,
                    takeTheirs = item.ref in takeTheirs,
                    onTakeTheirs = { theirs -> takeTheirs = if (theirs) takeTheirs + item.ref else takeTheirs - item.ref },
                )
            }
        }
    }
}

/** A text or group of the file: its kind, title and how it stands, and for a conflict, the choice. */
@Composable
private fun ImportRow(item: ImportItem, takeTheirs: Boolean, onTakeTheirs: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = item.type.colors()
    val tone = item.status.tone()
    val conflict = item.status == ImportStatus.CONFLICT
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (conflict) tone.copy(alpha = 0.08f).compositeOver(scheme.surfaceContainerLowest) else scheme.surfaceContainerLowest,
        border = BorderStroke(if (conflict) 1.5.dp else 1.dp, if (conflict) tone.copy(alpha = 0.7f) else scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f).compositeOver(scheme.surfaceContainerLowest)),
                    contentAlignment = Alignment.Center,
                ) { Icon(item.type.icon, stringResource(item.type.label), tint = colors.accent, modifier = Modifier.size(17.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (item.isGroup) stringResource(R.string.import_group_texts, uiDigits(item.texts)) else stringResource(item.type.label),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusChip(item.status, stringResource(item.status.label))
            }
            when (item.status) {
                ImportStatus.CONFLICT -> {
                    Text(
                        stringResource(R.string.import_conflict_detail, item.existingTitle.orEmpty()),
                        style = MaterialTheme.typography.labelMedium,
                        color = tone,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !takeTheirs,
                            onClick = { onTakeTheirs(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text(stringResource(R.string.import_keep_mine), maxLines = 1) }
                        SegmentedButton(
                            selected = takeTheirs,
                            onClick = { onTakeTheirs(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text(stringResource(R.string.import_take_theirs), maxLines = 1) }
                    }
                }
                ImportStatus.SIMILAR -> Text(
                    stringResource(R.string.import_similar_detail, item.existingTitle.orEmpty()),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                else -> Unit
            }
        }
    }
}

@Composable
private fun StatusChip(status: ImportStatus, text: String) {
    val tone = status.tone()
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = tone,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tone.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** The colour of a status: new in green, already here in grey, similar in blue, conflict in orange. */
@Composable
private fun ImportStatus.tone(): Color = when (this) {
    ImportStatus.NEW -> MaterialTheme.colorScheme.primary
    ImportStatus.SAME -> MaterialTheme.colorScheme.onSurfaceVariant
    ImportStatus.SIMILAR -> io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette.current.slate.accent
    ImportStatus.CONFLICT -> Color(0xFFD9732B)
}

private val ImportStatus.label: Int
    get() = when (this) {
        ImportStatus.NEW -> R.string.import_status_new
        ImportStatus.SAME -> R.string.import_status_same
        ImportStatus.SIMILAR -> R.string.import_status_similar
        ImportStatus.CONFLICT -> R.string.import_status_conflict
    }

private val ImportStatus.countLabel: Int
    get() = when (this) {
        ImportStatus.NEW -> R.string.import_count_new
        ImportStatus.SAME -> R.string.import_count_same
        ImportStatus.SIMILAR -> R.string.import_count_similar
        ImportStatus.CONFLICT -> R.string.import_count_conflict
    }
