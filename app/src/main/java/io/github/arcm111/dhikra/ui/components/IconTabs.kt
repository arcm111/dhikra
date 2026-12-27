package io.github.arcm111.dhikra.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/**
 * A page's tabs as one bar of glass: side by side and of one width, parted by faint lines, each its
 * icon over its name (the icons alone when a name would not fit); the one shown a brighter pane of
 * the glass. [onHeader]: light on a green header; else in the app's green on the page.
 */
@Composable
fun IconTabs(tabs: List<Pair<ImageVector, String>>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, onHeader: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (onHeader) Color.White else scheme.primary
    val style = MaterialTheme.typography.labelMedium
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (onHeader) Color.White.copy(alpha = 0.10f) else scheme.surfaceContainerLowest,
        border = if (onHeader) null else BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints {
            // All of them or none: a bar with one name missing would look broken.
            val measurer = rememberTextMeasurer()
            val widest = remember(tabs.map { it.second }, style, measurer) {
                tabs.maxOf { (_, name) -> measurer.measure(name, style.copy(fontWeight = FontWeight.SemiBold), maxLines = 1).size.width }
            }
            val named = widest <= constraints.maxWidth / tabs.size - with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
            Row(Modifier.height(if (named) 56.dp else 48.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { index, (icon, name) ->
                    if (index > 0) {
                        // No line beside the selected pane: it is set apart by its own glass.
                        val quiet = index == selected || index - 1 == selected
                        Box(Modifier.width(1.dp).height(24.dp).background(ink.copy(alpha = if (quiet) 0f else 0.16f)))
                    }
                    val on = index == selected
                    val tint = ink.copy(alpha = if (on) 1f else 0.66f)
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(ink.copy(alpha = if (!on) 0f else if (onHeader) 0.18f else 0.12f))
                            .selectable(selected = on, role = Role.Tab) { onSelect(index) }
                            .semantics { contentDescription = name },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                        if (named) Text(
                            name,
                            style = style,
                            fontWeight = if (on) FontWeight.SemiBold else null,
                            color = tint,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                }
            }
        }
    }
}
