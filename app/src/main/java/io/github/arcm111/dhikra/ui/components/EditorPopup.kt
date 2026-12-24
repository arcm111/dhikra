package io.github.arcm111.dhikra.ui.components

import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.DhikraTheme
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.arcm111.dhikra.R

/** A button of an [EditorPopup]'s footer, before its cancel and save: adding a step... */
class PopupAction(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * The app's popups: a card over the screen (not the whole screen) with a compact header — its
 * [title], [headerActions] and a close button — the [content] (which scrolls; see [PopupBody]) and a
 * footer of buttons sharing its whole width, divided by lines: the [actions], cancel, and save
 * ([onSave]; without it, cancel alone reads "close"). Closing it in any way (the close button,
 * back, a tap outside it) while [dirty] asks first whether to discard the changes.
 */
@Composable
fun EditorPopup(
    title: @Composable () -> Unit,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Whether something was changed: closing then asks first, and saving is offered. */
    dirty: Boolean = true,
    saveEnabled: Boolean = true,
    /** Saving is only offered once something changed ([dirty]); not for a confirmation (importing...). */
    saveNeedsChange: Boolean = true,
    saveLabel: String = stringResource(R.string.save),
    /** What is edited (a collection's, a section's colour): the header's tint. */
    accent: Color = MaterialTheme.colorScheme.primary,
    headerActions: @Composable RowScope.() -> Unit = {},
    actions: List<PopupAction> = emptyList(),
    /** Something kept at the bottom, over the buttons, while the body scrolls (a search field...). */
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    /** A dot on the save button while [dirty]: there are unsaved changes. */
    unsavedDot: Boolean = false,
    /** The [content] alone, without the header and the buttons: while it is typed in and the keyboard leaves little room. */
    contentOnly: Boolean = false,
    /** More of the header, under the title row and as wide as the card (a section's time...). */
    headerExtra: (@Composable ColumnScope.() -> Unit)? = null,
    /** The whole screen rather than a card over it (a section's editor): closed by its buttons and back only. */
    fullScreen: Boolean = false,
    /** Cancel and save in the footer; without them (saved from the header), only the [actions] are. */
    footerButtons: Boolean = true,
    /** The footer on the app's dark green, its top corners rounded (the section editor's bar). */
    greenFooter: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Inside a [NightEditor]: the whole screen, on the reader's night; what it opens in turn, cards.
    val night = LocalNightEditor.current
    val fullScreen = fullScreen || night
    // The header on a soft tint of what is edited, the same for every popup, set apart from the body.
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val bars = if (night) Color.Transparent else accent.copy(alpha = 0.10f).compositeOver(scheme.surfaceContainerLow)
    // The footer a light grey, a shade deeper than the body; the body a shade deeper than its white cards.
    val footer: Modifier = when {
        // Rounded over its bar; with nothing in it (a drawer open above), the drawer's own green carried down.
        greenFooter && bottomBar != null -> Modifier
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
        greenFooter -> Modifier.background(palette.headerEnd)
        night -> Modifier.background(Color.Black.copy(alpha = 0.18f))
        else -> Modifier.background(scheme.surfaceContainerHigh)
    }
    val line = if (night) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    var confirmDiscard by remember { mutableStateOf(false) }
    val close = { if (dirty) confirmDiscard = true else onDismiss() }
    // Edge to edge: the window is not resized for the keyboard; the card makes room for it (and the
    // system bars) itself, so it never sits under the keyboard.
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
      CompositionLocalProvider(LocalNightEditor provides false) {
        // Full screen, the clock and the battery readable over it: dark on a light header, light on
        // the night (and over the green bar at the bottom).
        if (fullScreen) DialogSystemBarIcons(lightTop = !night, lightBottom = !night && !greenFooter)
        val card: @Composable (Modifier) -> Unit = { cardModifier ->
            Column(cardModifier) {
                if (!contentOnly) Column(Modifier.fillMaxWidth().background(bars).then(if (fullScreen) Modifier.statusBarsPadding() else Modifier).padding(top = 14.dp, bottom = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { title() }
                        headerActions()
                        IconButton(onClick = close) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
                    }
                    if (headerExtra != null) {
                        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), content = headerExtra)
                    }
                }
                if (!contentOnly) HorizontalDivider(color = line)
                // Full screen, the body takes the room between the header and the buttons: those at the bottom.
                if (fullScreen) Column(Modifier.weight(1f).fillMaxWidth(), content = content) else content()
                if (!contentOnly && !greenFooter) HorizontalDivider(color = line)
                if (!contentOnly) Column(Modifier.fillMaxWidth().then(footer).then(if (fullScreen) Modifier.navigationBarsPadding() else Modifier)) {
                    val buttons = footerButtons || actions.isNotEmpty()
                    if (bottomBar != null) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (buttons) 0.dp else 8.dp), content = bottomBar)
                    }
                    if (bottomBar != null && buttons) HorizontalDivider(Modifier.padding(top = 12.dp), color = line)
                    // The buttons share the footer's whole width, divided by lines.
                    if (buttons) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = FooterHeight)) {
                        actions.forEachIndexed { index, action ->
                            FooterCell(
                                label = action.label,
                                icon = action.icon,
                                enabled = action.enabled,
                                ink = scheme.primary,
                                onClick = action.onClick,
                            )
                            if (footerButtons || index < actions.lastIndex) VerticalDivider(color = line)
                        }
                        if (footerButtons) FooterCell(
                            label = stringResource(if (onSave == null) R.string.close else R.string.cancel),
                            icon = Icons.Filled.Close,
                            ink = scheme.onSurfaceVariant,
                            bold = false,
                            onClick = close,
                        )
                        if (footerButtons && onSave != null) {
                            VerticalDivider(color = line)
                            val canSave = saveEnabled && (dirty || !saveNeedsChange)
                            FooterCell(
                                label = saveLabel,
                                icon = Icons.Filled.Check,
                                enabled = canSave,
                                ink = scheme.onPrimary,
                                fill = scheme.primary,
                                dot = unsavedDot && dirty,
                                onClick = onSave,
                            )
                        }
                    }
                }
            }
        }
        if (fullScreen) {
            // The whole screen: the header under the status bar, the buttons over the navigation bar,
            // the body over the keyboard.
            val body = Modifier.fillMaxSize().imePadding().then(if (contentOnly) Modifier.statusBarsPadding() else Modifier)
            if (night) {
                // The reader's night, a little deeper, with its faint stars.
                Box(
                    modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(NightTop(palette.nightStart), NightTop(palette.nightEnd))))
                        .starLattice(Color.White.copy(alpha = 0.035f), spacing = 58.dp, starRadius = 15.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides Color.White) { card(body) }
                }
            } else {
                Surface(color = scheme.surfaceContainerLow, modifier = modifier.fillMaxSize()) { card(body) }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // A tap around the card closes it (as for a standard dialog).
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = close)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = scheme.surfaceContainerLow,
                    // The program tab's section tiles' frame.
                    border = BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp,
                    modifier = modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        // Taps on the card stay on it.
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
                ) {
                    card(Modifier)
                }
            }
        }
      }
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onDismiss() }) {
                    Text(stringResource(R.string.discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.keep_editing)) } },
        )
    }
}

private val FooterHeight = 54.dp

/** Whether the next [EditorPopup] is a [NightEditor]'s: the whole screen, on the night. */
val LocalNightEditor = staticCompositionLocalOf { false }

private fun NightTop(color: Color): Color = lerp(color, Color.Black, 0.2f)

/**
 * Something new written on the night, as a step is edited in the reader: the [EditorPopup] inside
 * takes the whole screen, on the reader's dark green with its stars, in the dark theme, with gold
 * where the app has its green (the fields typed into, the save button).
 */
@Composable
fun NightEditor(content: @Composable () -> Unit) {
    DhikraTheme(darkTheme = true) {
        val palette = LocalDhikraPalette.current
        val base = NightTop(lerp(palette.nightStart, palette.nightEnd, 0.5f))
        fun shade(alpha: Float) = Color.White.copy(alpha = alpha).compositeOver(base)
        val scheme = MaterialTheme.colorScheme.copy(
            primary = MustardLight,
            onPrimary = Color(0xFF2A2000),
            background = base,
            surface = base,
            surfaceContainerLowest = shade(0.07f),
            surfaceContainerLow = shade(0.04f),
            surfaceContainer = shade(0.10f),
            surfaceContainerHigh = shade(0.13f),
            surfaceContainerHighest = shade(0.16f),
            surfaceVariant = shade(0.12f),
        )
        MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
            CompositionLocalProvider(LocalNightEditor provides true, content = content)
        }
    }
}

/** A button of the footer: as wide as the others, as tall as the footer; [fill] for the main one. */
@Composable
private fun RowScope.FooterCell(
    label: String,
    icon: ImageVector?,
    ink: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    fill: Color? = null,
    bold: Boolean = true,
    dot: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val background = when {
        fill == null -> Color.Transparent
        enabled -> fill
        else -> scheme.onSurface.copy(alpha = 0.10f)
    }
    val color = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        else -> ink
    }
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Medium,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (dot) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(scheme.tertiaryContainer))
        }
    }
}

/**
 * An [EditorPopup]'s title, the same in every popup: an optional [icon] in a disc of [tint], then
 * one line, with an optional smaller line under it.
 */
@Composable
fun EditorPopupTitle(
    title: String,
    subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = subtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The scrolling content of an [EditorPopup]: it takes the room left, no more than its own. */
@Composable
fun ColumnScope.PopupBody(
    modifier: Modifier = Modifier,
    spacing: Arrangement.Vertical = Arrangement.spacedBy(14.dp),
    padding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(padding),
        verticalArrangement = spacing,
        content = content,
    )
}

/** A small heading inside a popup, with optional [trailing] content (an «add» button...). */
@Composable
fun PopupLabel(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** The footer's note that there are unsaved changes: a dot and the words, or nothing. */
@Composable
fun UnsavedNote(dirty: Boolean) {
    if (!dirty) return
    val tint = MaterialTheme.colorScheme.tertiary
    Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
    Spacer(Modifier.width(6.dp))
    Text(
        stringResource(R.string.unsaved_changes),
        style = MaterialTheme.typography.labelMedium,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A soft banner in a popup: something to know about what is edited (shared with other steps...). */
@Composable
fun PopupNotice(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = scheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.2f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = scheme.onSecondaryContainer)
        }
    }
}

/** The «+ add» button at the end of a [PopupLabel]: as tall as the heading's line, not a full row. */
@Composable
fun PopupAddButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.height(34.dp),
    ) {
        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text)
    }
}
