package io.github.arcm111.dhikra.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ItemType
import io.github.arcm111.dhikra.data.LibraryBlock
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.SectionTemplate
import io.github.arcm111.dhikra.data.TemplateItem
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.sectionIcon
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.editor.BlockTemplatePopup
import io.github.arcm111.dhikra.ui.editor.SectionEditPopup
import io.github.arcm111.dhikra.ui.editor.SubsectionIcon
import io.github.arcm111.dhikra.ui.editor.newSection
import io.github.arcm111.dhikra.ui.home.EditStepCard
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.uiDigits

/**
 * The program's templates, over its sections while it is edited: a card each (a tap edits it), and
 * a «+» first to make one, a prayer template, a general one or a subsection. The subsections ([blocks])
 * come last: read by the sections and the templates, and made among the templates only.
 */
@Composable
internal fun TemplatesStrip(
    templates: List<SectionTemplate>,
    onOpen: (SectionTemplate) -> Unit,
    onNew: (forPrayer: Boolean) -> Unit,
    blocks: List<LibraryBlock>,
    onOpenBlock: (LibraryBlock) -> Unit,
    onNewBlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.templates_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 8.dp).semantics { heading() },
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 8.dp),
        ) {
            item(key = "new") {
                var choosing by remember { mutableStateOf(false) }
                Box {
                    Surface(
                        onClick = { choosing = true },
                        shape = MaterialTheme.shapes.medium,
                        color = scheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, stringResource(R.string.template_add), tint = scheme.primary)
                        }
                    }
                    DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                        TemplateKindItems(onNew = { choosing = false; onNew(it) }, onNewBlock = { choosing = false; onNewBlock() })
                    }
                }
            }
            items(templates, key = { it.id }) { template ->
                TemplateCard(
                    icon = sectionIcon(template.section.icon),
                    title = template.section.title,
                    caption = templateCaption(template),
                    onClick = { onOpen(template) },
                    modifier = Modifier.widthIn(max = 200.dp),
                )
            }
            items(blocks, key = { "block/" + it.id }) { block ->
                TemplateCard(
                    icon = SubsectionIcon,
                    title = block.title,
                    caption = stringResource(R.string.type_subsection) + " · " + stepsText(block.items.size),
                    onClick = { onOpenBlock(block) },
                    modifier = Modifier.widthIn(max = 200.dp),
                )
            }
        }
    }
}

/** The kinds of template to make, in a «+» menu: a prayer's, a general one, a subsection. */
@Composable
internal fun TemplateKindItems(onNew: (forPrayer: Boolean) -> Unit, onNewBlock: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = { Text(stringResource(R.string.template_kind_prayer)) },
        leadingIcon = { Icon(PrayerIcon, null, tint = scheme.primary) },
        onClick = { onNew(true) },
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.template_kind_other)) },
        leadingIcon = { Icon(sectionIcon(""), null, tint = scheme.primary) },
        onClick = { onNew(false) },
    )
    DropdownMenuItem(
        text = {
            Column {
                Text(stringResource(R.string.template_kind_block))
                Text(
                    stringResource(R.string.template_kind_block_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
        leadingIcon = { Icon(SubsectionIcon, null, tint = scheme.primary) },
        onClick = { onNewBlock() },
    )
}

/** A template open in its editor: one of the program's (by its id), or a new one (null). */
internal sealed interface TemplateTarget {
    /** A section template, a new one of the kind [forPrayer]. */
    data class Section(val id: String?, val forPrayer: Boolean) : TemplateTarget
    data class Block(val id: String?) : TemplateTarget
}

/** The editor of the template [target], from the program's editing or the library: saved into the program followed. */
@Composable
internal fun TemplateEditor(target: TemplateTarget, state: UiState, actions: HomeActions, onClose: () -> Unit) {
    when (target) {
        is TemplateTarget.Section -> {
            val stored = target.id?.let(state.program::template)
            val initial = stored?.section ?: remember(target) { newSection(null, null).copy(reminderMinutes = null, anchor = null) }
            // Deleted meanwhile.
            if (target.id != null && stored == null) LaunchedEffect(target) { onClose() }
            else SectionEditPopup(
                initial = initial,
                isNew = stored == null,
                library = state.library,
                programs = state.libraryReaders,
                timetable = state.prayerTimes,
                onDismiss = onClose,
                onSave = {},
                onDelete = stored?.let { template ->
                    {
                        actions.onEditProgram { it.removeTemplate(template.id) }
                        onClose()
                    }
                },
                templateKind = stored?.forPrayer ?: target.forPrayer,
                onSaveTemplate = { edit, forPrayer ->
                    actions.onSaveTemplate(edit, forPrayer)
                    onClose()
                },
            )
        }
        is TemplateTarget.Block -> {
            val stored = target.id?.let(state.library::block)
            if (target.id != null && stored == null) LaunchedEffect(target) { onClose() }
            else BlockTemplatePopup(
                initial = stored,
                library = state.library,
                program = state.program,
                onDismiss = onClose,
                onSave = { block, entries, groups ->
                    actions.onSaveBlock(block, entries, groups)
                    onClose()
                },
                onDelete = stored?.let { block ->
                    {
                        actions.onDeleteBlock(block.id)
                        onClose()
                    }
                },
            )
        }
    }
}

/** A template or a subsection: its icon, title, and its kind or how many steps. */
@Composable
private fun TemplateCard(icon: ImageVector, title: String, caption: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.height(52.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TemplateIcon(icon)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(caption, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

/** A template as a card of the library, as a section shows its steps: its icon, title, and its kind and how many steps. */
@Composable
internal fun TemplateStepCard(item: TemplateItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EditStepCard(
        item = ProgramItem(id = item.id, type = ItemType.HEADING, title = item.title),
        missing = false,
        onClick = onClick,
        modifier = modifier,
        icon = if (item is TemplateItem.Section) sectionIcon(item.template.section.icon) else SubsectionIcon,
        label = when (item) {
            is TemplateItem.Section -> templateCaption(item.template)
            is TemplateItem.Block -> stringResource(R.string.type_subsection) + " · " + stepsText(item.block.items.size)
        },
        panel = MaterialTheme.colorScheme.primary,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp).size(22.dp),
        )
    }
}

@Composable
private fun TemplateIcon(icon: ImageVector) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(32.dp).background(scheme.primary.copy(alpha = 0.1f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(18.dp)) }
}

/** «٦ خطوات». */
@Composable
private fun stepsText(count: Int): String =
    androidx.compose.ui.platform.LocalResources.current.getQuantityString(R.plurals.template_steps, count, uiDigits(count))

/** «قالب صلاة · ٦ خطوات», or the steps alone. */
@Composable
private fun templateCaption(template: SectionTemplate): String {
    val steps = stepsText(template.section.items.size)
    return if (template.forPrayer) stringResource(R.string.template_kind_prayer) + " · " + steps else steps
}

/**
 * Adding a section to [prayer]'s time (null: to no time): from scratch, or from one of [templates]
 * (a prayer template only after a prayer).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartSectionSheet(
    prayer: Prayer?,
    templates: List<SectionTemplate>,
    onScratch: () -> Unit,
    onTemplate: (SectionTemplate) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val usable = templates.filter { !it.forPrayer || prayer?.isPrayer == true }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.section_start_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
            )
            StartRow(
                icon = { Icon(Icons.Filled.Add, null, tint = scheme.onPrimary, modifier = Modifier.size(20.dp)) },
                iconBack = scheme.primary,
                title = stringResource(R.string.section_from_scratch),
                caption = stringResource(R.string.section_from_scratch_hint),
                onClick = onScratch,
            )
            if (usable.isNotEmpty()) {
                Text(
                    stringResource(R.string.templates_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
                usable.forEach { template ->
                    StartRow(
                        icon = { Icon(sectionIcon(template.section.icon), null, tint = scheme.primary, modifier = Modifier.size(20.dp)) },
                        iconBack = scheme.primary.copy(alpha = 0.1f),
                        title = template.section.title,
                        caption = templateCaption(template),
                        onClick = { onTemplate(template) },
                    )
                }
            } else {
                Text(
                    stringResource(R.string.section_no_templates),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StartRow(icon: @Composable () -> Unit, iconBack: androidx.compose.ui.graphics.Color, title: String, caption: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(iconBack, CircleShape), contentAlignment = Alignment.Center) { icon() }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(caption, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
