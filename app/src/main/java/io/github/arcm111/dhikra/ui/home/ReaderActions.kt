package io.github.arcm111.dhikra.ui.home

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Refresh
import io.github.arcm111.dhikra.ui.editor.GroupIcon
import io.github.arcm111.dhikra.ui.components.NightInk
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.Favourites
import io.github.arcm111.dhikra.data.ProgramItem
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.overlay.CounterOverlayService
import io.github.arcm111.dhikra.overlay.FloatWhenLeaving
import io.github.arcm111.dhikra.ui.UiState

/** One action of the reader's top bar: shown as an icon when there is room, else in its menu. */
internal class ReaderAction(val label: String, val icon: Painter, val onClick: () -> Unit)

/** The library reference ([Favourites]) a step reads: its group, or its single text; null for a task. */
internal fun favouriteRef(step: ProgramItem): String? = when {
    step.isGroup -> Favourites.group(step.groupId)
    step.type.isContent && step.entryId.isNotEmpty() -> Favourites.entry(step.entryId)
    else -> null
}

/**
 * The reader's menu for the step on screen ([step], showing its text [text] — a group's text, or
 * the step itself), at the far end of the top bar: marking it a favourite (first), editing it in
 * place ([onEditInPlace]), a group's texts in its editor, counting the text in the floating counter
 * over other apps (a text read more than once), and finishing (or starting again) a whole group.
 */
@Composable
internal fun ReaderStepActions(
    section: ProgramSection,
    step: ProgramItem,
    text: ProgramItem,
    state: UiState,
    actions: HomeActions,
    /** Turns the screen into its editor (its words, notes and counts in place); null when not offered. */
    onEditInPlace: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    // What is being edited: the step, a text or a group, in the editors of the section view.
    var editing by remember { mutableStateOf<ProgramItem?>(null) }
    editing?.let { item -> StepActions(section, item, state, actions, onDone = { editing = null }, editDirectly = true) }

    // The floating counter: at once when allowed, else once "Display over other apps" is turned on.
    var explainOverlay by remember { mutableStateOf(false) }
    var awaitingOverlay by remember { mutableStateOf(false) }
    val floating = text.takeIf { it.type.isTrackable && it.entryId.isNotEmpty() && it.count > 1 }
    val startFloating = {
        floating?.let { t ->
            CounterOverlayService.startStep(
                context = context,
                entryId = t.entryId,
                stepId = t.id,
                target = t.target,
                day = state.day,
                sectionId = section.id.takeIf { state.program.section(it) != null },
            )
        }
    }
    val float = {
        startFloating()
        (context as? Activity)?.moveTaskToBack(true)
    }
    // Leaving the app with the text still being counted.
    FloatWhenLeaving(floating?.takeIf { state.doneCount(it) < it.target }?.id) { startFloating() }
    LifecycleResumeEffect(awaitingOverlay) {
        if (awaitingOverlay && CounterOverlayService.canShow(context)) {
            awaitingOverlay = false
            float()
        }
        onPauseOrDispose {}
    }
    if (explainOverlay) {
        AlertDialog(
            onDismissRequest = { explainOverlay = false },
            icon = { Icon(painterResource(R.drawable.ic_pop_out), null) },
            title = { Text(stringResource(R.string.overlay_permission_title)) },
            text = { Text(stringResource(R.string.overlay_permission_text)) },
            confirmButton = {
                TextButton(onClick = {
                    explainOverlay = false
                    awaitingOverlay = true
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
                    }
                }) { Text(stringResource(R.string.overlay_permission_go)) }
            },
            dismissButton = { TextButton(onClick = { explainOverlay = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    val ref = favouriteRef(step)
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more), tint = NightInk)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun item(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) =
                DropdownMenuItem(text = { Text(label) }, leadingIcon = icon, onClick = { open = false; onClick() })
            // The favourite first: marked or not, at a glance.
            ref?.let {
                val marked = it in state.favourites
                item(
                    stringResource(if (marked) R.string.favourite_remove else R.string.favourite_add),
                    {
                        Icon(
                            if (marked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            null,
                            tint = if (marked) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                        )
                    },
                ) { actions.onToggleFavourite(it) }
            }
            // Editing on the screen itself: its words, notes and counts.
            onEditInPlace?.let { edit ->
                item(stringResource(R.string.reader_edit_here), { Icon(Icons.Outlined.Edit, null) }, edit)
            }
            if (floating != null) {
                item(stringResource(R.string.overlay_pop_out), { Icon(painterResource(R.drawable.ic_pop_out), null, Modifier.size(22.dp)) }) {
                    if (CounterOverlayService.canShow(context)) float() else explainOverlay = true
                }
            }
            // A group finished (or started again) at once, every one of its texts.
            if (step.isGroup) {
                val complete = state.isComplete(step)
                item(
                    stringResource(if (complete) R.string.reader_group_undone else R.string.reader_group_done),
                    { Icon(if (complete) Icons.Outlined.Refresh else Icons.Filled.Check, null) },
                ) { actions.onSetComplete(step, !complete) }
            }
        }
    }
}
