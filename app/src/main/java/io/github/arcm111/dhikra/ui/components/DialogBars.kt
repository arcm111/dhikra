package io.github.arcm111.dhikra.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * For a full-screen dialog drawn edge to edge: its status and navigation bar icons dark on a light
 * page (light on a dark one), so the clock and battery stay readable over the dialog.
 */
@Composable
fun DialogSystemBarIcons(
    /** What is under the status bar is light: its icons dark. */
    lightTop: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f,
    /** What is under the navigation bar is light (a dark green bar there: not). */
    lightBottom: Boolean = lightTop,
) {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightTop
            isAppearanceLightNavigationBars = lightBottom
        }
    }
}
