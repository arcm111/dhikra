package io.github.arcm111.dhikra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.theme.MustardLight

/** The height of every search box of the app: a fifth lower than a text field. */
val SearchBoxHeight = 46.dp

/** The shape of every search box: softly rounded, not a pill. */
val SearchBoxShape = RoundedCornerShape(14.dp)

/**
 * The app's search box, the same size and shape everywhere: the magnifier, the text (or [placeholder])
 * and, once something is typed, a × clearing it. [onHeader]: on a green header, light on its glass.
 */
@Composable
fun SearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onHeader: Boolean = false,
    /** A search opened from a toolbar: its × always there, closing it ([onValueChange] not called). */
    onClose: (() -> Unit)? = null,
    /** A search run when asked (the keyboard's search key, or the magnifier then a button), not as typed. */
    onSearch: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val dark = scheme.surface.luminance() < 0.5f
    val fill = when {
        onHeader -> Color.White.copy(alpha = if (focused) 0.16f else 0.12f)
        dark -> scheme.surfaceContainerHighest
        else -> scheme.surfaceContainerLowest
    }
    val border = when {
        onHeader -> if (focused) MustardLight.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.22f)
        focused -> scheme.primary
        else -> scheme.outline.copy(alpha = 0.45f)
    }
    val ink = if (onHeader) Color.White else scheme.onSurface
    val soft = if (onHeader) Color.White.copy(alpha = 0.7f) else scheme.onSurfaceVariant
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style.copy(color = ink),
        cursorBrush = SolidColor(if (onHeader) MustardLight else scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().height(SearchBoxHeight),
        decorationBox = { field ->
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(SearchBoxShape)
                    .background(fill)
                    .border(if (focused) 1.5.dp else 1.dp, border, SearchBoxShape)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onSearch != null) {
                    IconButton(onClick = onSearch, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Search, stringResource(R.string.search), tint = soft, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                } else {
                    Icon(Icons.Outlined.Search, null, tint = soft, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                if (value.isNotEmpty() || onClose != null) {
                    IconButton(onClick = { if (onClose != null) onClose() else onValueChange("") }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Filled.Close, stringResource(R.string.close), tint = soft, modifier = Modifier.size(18.dp))
                    }
                } else Spacer(Modifier.width(8.dp))
            }
        },
    )
}
