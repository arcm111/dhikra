package io.github.arcm111.dhikra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.arcm111.dhikra.R

/**
 * The top of a screen other than the main view: no bar, the page itself — the way back, the
 * screen's [title] large in the app's green, and its [actions] — on the page's colour (the status
 * bar's icons dark on it), with [below] under them (tabs...).
 */
@Composable
fun PageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    below: (@Composable () -> Unit)? = null,
) = PageHeader(
    title = {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
    },
    onBack = onBack,
    modifier = modifier,
    actions = actions,
    below = below,
)

/** [PageHeader] with a title of its own making. */
@Composable
fun PageHeader(
    title: @Composable () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    below: (@Composable () -> Unit)? = null,
) {
    DarkStatusBarIcons()
    val scheme = MaterialTheme.colorScheme
    // On the page's own colour: what scrolls goes under it, not through it.
    Column(
        modifier
            .fillMaxWidth()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.primary) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
                Spacer(Modifier.width(4.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { title() }
                actions()
            }
        }
        below?.invoke()
    }
}

/** While shown: the status bar's icons dark, for a page of the light theme (left as they were after). */
@Composable
fun DarkStatusBarIcons() = StatusBarIcons(dark = MaterialTheme.colorScheme.background.luminance() > 0.5f)

/**
 * While shown: the status bar's icons light, over a dark screen (the full-screen reader, the
 * counter) — even when a light page under it asked for dark ones; as they were once it is gone.
 */
@Composable
fun LightStatusBarIcons() = StatusBarIcons(dark = false)

/** While shown: the status bar's icons [dark] (or light); see [BarIcons]. */
@Composable
private fun StatusBarIcons(dark: Boolean) = BarIcons.Ask(BarIcons.status, dark)

/**
 * What the screens shown ask of the system bars' icons: dark or light. The screen shown last wins;
 * when it goes, the one shown before it is heeded again; with none asking, the app's own: light
 * icons on the status bar (over the main view's green header), the system's on the navigation bar.
 * (A screen that put back what it found, when it went, would undo the screen after it while the two
 * are shown together, as one gives way to the other.)
 */
internal object BarIcons {
    class Bar(
        val set: (androidx.core.view.WindowInsetsControllerCompat, Boolean) -> Unit,
        val get: (androidx.core.view.WindowInsetsControllerCompat) -> Boolean,
        /** With none asking: this; null: what the bar had before it was first asked anything. */
        var unasked: Boolean? = null,
    ) {
        val asked = mutableListOf<Pair<Any, Boolean>>()
    }

    val status = Bar({ c, dark -> c.isAppearanceLightStatusBars = dark }, { it.isAppearanceLightStatusBars }, unasked = false)
    val navigation = Bar({ c, dark -> c.isAppearanceLightNavigationBars = dark }, { it.isAppearanceLightNavigationBars })

    /** While shown: [bar]'s icons [dark] (or light). */
    @Composable
    fun Ask(bar: Bar, dark: Boolean) {
        val view = LocalView.current
        if (view.isInEditMode) return
        DisposableEffect(view, dark) {
            val window = view.context.findActivity()?.window
            if (window == null) {
                onDispose { }
            } else {
                val controller = WindowCompat.getInsetsController(window, view)
                if (bar.unasked == null) bar.unasked = bar.get(controller)
                val ask = Any() to dark
                bar.asked += ask
                bar.set(controller, dark)
                onDispose {
                    bar.asked.remove(ask)
                    bar.set(controller, bar.asked.lastOrNull()?.second ?: bar.unasked ?: false)
                }
            }
        }
    }
}
