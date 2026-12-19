package io.github.arcm111.dhikra.ui.components

import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import androidx.compose.ui.platform.LocalDensity

/** About the main view's header height (app bar, next prayer, tabs, status bar): the gradient's length. */
private val HeaderGradientLength = 260.dp

/** Flat top (it runs under the status bar), generously rounded bottom. */
private val HeaderShape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)

/**
 * The branded header shared by every screen: a dark green gradient with a faint geometric star
 * lattice, drawn edge-to-edge behind the status bar and lifted above the page by a soft shadow,
 * so the app bar and the tabs read as their own layer, independent of the scrolling content.
 */
@Composable
fun DhikraHeader(
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 12.dp,
    /** The gradient's top and bottom colours; the theme's header greens by default. */
    colors: Pair<Color, Color>? = null,
    /** A rim along the header's rounded lower edge (a finished section's gold); none when null. */
    rim: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalDhikraPalette.current
    val (top, bottom) = colors ?: (palette.headerStart to palette.headerEnd)
    // The gradient runs over the main view's header height whatever this header's own: every
    // header has the same green at the same height, a short one showing the top of the tall one's.
    val gradientEnd = with(LocalDensity.current) { HeaderGradientLength.toPx() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Outside the header's edge, drawn before (under) it: the rim runs round its lower edge.
            .then(if (rim != null) Modifier.bottomRim(rim) else Modifier)
            .shadow(elevation = 8.dp, shape = HeaderShape)
            .background(Brush.verticalGradient(listOf(top, bottom), startY = 0f, endY = gradientEnd))
            .starLattice(Color.White.copy(alpha = 0.05f))
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(bottom = bottomPadding),
        content = content,
    )
}

/**
 * A pill-shaped tab inside [DhikraHeader]: outlined on the dark green gradient, filled once
 * [selected]. Place it in a `selectableGroup()` row.
 */
@Composable
fun HeaderTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalDhikraPalette.current
    val container by animateColorAsState(
        targetValue = if (selected) palette.tabSelected else Color.White.copy(alpha = 0.10f),
        label = "tabContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.onTabSelected else Color.White.copy(alpha = 0.92f),
        label = "tabContent",
    )
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = contentColor,
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier.semantics { role = Role.Tab },
    ) {
        Row(
            modifier = Modifier.height(40.dp).padding(start = 14.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** Transparent app bar colors with white content, for app bars placed inside [DhikraHeader]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun headerAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
    navigationIconContentColor = Color.White,
    titleContentColor = Color.White,
    actionIconContentColor = Color.White,
)

/**
 * A line just outside a [HeaderShape]'s lower edge — round its rounded corners and along its
 * bottom — drawn behind the header, so it frames it from outside.
 */
private fun Modifier.bottomRim(color: Color): Modifier = drawBehind {
    val stroke = 3.dp.toPx()
    val r = 18.dp.toPx()
    val half = stroke / 2
    val h = size.height
    val w = size.width
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(-half, h - r - 6.dp.toPx())
        lineTo(-half, h - r)
        arcTo(androidx.compose.ui.geometry.Rect(-half, h - 2 * r - half, 2 * r + half, h + half), 180f, -90f, false)
        lineTo(w - r, h + half)
        arcTo(androidx.compose.ui.geometry.Rect(w - 2 * r - half, h - 2 * r - half, w + half, h + half), 90f, -90f, false)
        lineTo(w + half, h - r - 6.dp.toPx())
    }
    drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
}

/** A search on a green header: a light pill of its own (white text and icons), cleared by its ×. */
@Composable
fun HeaderSearchField(value: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val white = Color.White
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { androidx.compose.material3.Text(hint, maxLines = 1) },
        leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Search, null) },
        trailingIcon = {
            if (value.isNotEmpty()) androidx.compose.material3.IconButton(onClick = { onChange("") }) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Close, androidx.compose.ui.res.stringResource(io.github.arcm111.dhikra.R.string.close))
            }
        },
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedTextColor = white,
            unfocusedTextColor = white,
            cursorColor = io.github.arcm111.dhikra.ui.theme.MustardLight,
            focusedContainerColor = white.copy(alpha = 0.16f),
            unfocusedContainerColor = white.copy(alpha = 0.12f),
            focusedBorderColor = io.github.arcm111.dhikra.ui.theme.MustardLight.copy(alpha = 0.8f),
            unfocusedBorderColor = white.copy(alpha = 0.22f),
            focusedLeadingIconColor = white.copy(alpha = 0.9f),
            unfocusedLeadingIconColor = white.copy(alpha = 0.75f),
            focusedTrailingIconColor = white.copy(alpha = 0.9f),
            unfocusedTrailingIconColor = white.copy(alpha = 0.75f),
            focusedPlaceholderColor = white.copy(alpha = 0.65f),
            unfocusedPlaceholderColor = white.copy(alpha = 0.65f),
            selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
                handleColor = io.github.arcm111.dhikra.ui.theme.MustardLight,
                backgroundColor = io.github.arcm111.dhikra.ui.theme.MustardLight.copy(alpha = 0.35f),
            ),
        ),
        shape = CircleShape,
        modifier = modifier.fillMaxWidth(),
    )
}
