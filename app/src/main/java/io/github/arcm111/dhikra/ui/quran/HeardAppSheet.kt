package io.github.arcm111.dhikra.ui.quran

import androidx.compose.foundation.layout.Column
import io.github.arcm111.dhikra.ui.components.MicIcon
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.recitation.HeardApp
import io.github.arcm111.dhikra.recitation.HeardApps
import io.github.arcm111.dhikra.ui.components.ListenIcon
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Which app to listen to: all of them, or one — first those likely to play a recitation (browsers,
 * players, Quran apps), then the others. [chosen] (null: all) comes first, marked; [note] is said
 * under the title, then [extra]. With [onMic], the microphone first of all: a recitation heard
 * around the phone, or the user's own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeardAppSheet(
    chosen: HeardApp?,
    note: String,
    onChoose: (String?) -> Unit,
    onDismiss: () -> Unit,
    extra: @Composable () -> Unit = {},
    onMic: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    // Each app's name is read from its package: off the main thread.
    val apps by produceState<List<HeardApp>?>(null) { value = withContext(Dispatchers.IO) { HeardApps.installed(context) } }
    val key = ArabicText.searchKey(query.trim())
    val found = remember(apps, key) { apps.orEmpty().filter { if (key.isEmpty()) it.packageName != chosen?.packageName else key in ArabicText.searchKey(it.name) } }
    val (likely, others) = remember(found) { found.partition { it.likely } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(
            stringResource(R.string.recitation_app_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
        )
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 12.dp),
        )
        extra()
        io.github.arcm111.dhikra.ui.components.SearchBox(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.recitation_app_search),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
            modifier = Modifier.navigationBarsPadding().heightIn(min = 320.dp, max = 520.dp),
        ) {
            if (key.isEmpty()) {
                if (onMic != null) {
                    item(key = "mic") {
                        AppRow(stringResource(R.string.recitation_mic), selected = false, onClick = onMic, note = stringResource(R.string.recitation_mic_note)) {
                            Icon(MicIcon, null, tint = scheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                if (chosen != null) {
                    item(key = "chosen") { AppRow(chosen.name, selected = true, onClick = { onChoose(chosen.packageName) }) { AppIcon(chosen.packageName) } }
                }
                item(key = "all") {
                    AppRow(stringResource(R.string.recitation_app_all), selected = chosen == null, onClick = { onChoose(null) }) {
                        Icon(ListenIcon, null, tint = scheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
            }
            if (apps != null && found.isEmpty() && key.isNotEmpty()) {
                item(key = "none") {
                    Text(stringResource(R.string.no_results), color = scheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
            listOf(R.string.recitation_app_likely to likely, R.string.recitation_app_others to others).forEach { (title, group) ->
                if (group.isEmpty()) return@forEach
                item(key = "h$title") {
                    Text(
                        stringResource(title),
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary,
                        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp).semantics { heading() },
                    )
                }
                items(group, key = { it.packageName }) { app ->
                    AppRow(app.name, selected = app.packageName == chosen?.packageName, onClick = { onChoose(app.packageName) }) { AppIcon(app.packageName) }
                }
            }
        }
    }
}

@Composable
private fun AppRow(name: String, selected: Boolean, onClick: () -> Unit, note: String? = null, icon: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { icon() }
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) scheme.primary else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = scheme.primary)
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val size = with(LocalDensity.current) { 36.dp.roundToPx() }
    val image by produceState<ImageBitmap?>(null, packageName) { value = withContext(Dispatchers.IO) { appIcon(context, packageName, size) } }
    image?.let { Image(it, null, Modifier.size(36.dp)) }
}

private fun appIcon(context: Context, packageName: String, size: Int): ImageBitmap? =
    runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(size, size).asImageBitmap() }.getOrNull()
