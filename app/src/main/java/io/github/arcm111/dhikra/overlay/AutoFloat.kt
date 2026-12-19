package io.github.arcm111.dhikra.overlay

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.ui.counter.LockScreenCounter

/**
 * Leaving the app (home, the recent apps, another app's notification) with a counter open on the whole
 * screen: it goes on floating over the other apps by itself, and back in the app it gives way to the
 * full screen again. Only once "Display over other apps" was allowed, and unless turned off in the settings.
 */
object AutoFloat {
    private class Counter(val key: String, val float: () -> Unit)

    private var counter: Counter? = null
    /** The counter floated by leaving (not by its button): closed on coming back. */
    private var floated: String? = null

    /** The user leaves the app (MainActivity.onUserLeaveHint; not when the screen goes off, or for a page of ours). */
    fun leaving(context: Context) {
        val open = counter ?: return
        // Floating already, by its button.
        if (CounterOverlayService.floatingKey == open.key) return
        if (!CounterOverlayService.canShow(context) || LockScreenCounter.isLocked(context)) return
        if (!ProgramRepository(context.applicationContext).loadOverlayAuto()) return
        // Android may refuse a service started while leaving: the count is kept all the same.
        runCatching { open.float() }.onSuccess { floated = open.key }
    }

    fun returned(context: Context) {
        val key = floated ?: return
        floated = null
        if (CounterOverlayService.floatingKey == key) CounterOverlayService.close(context)
    }

    internal fun open(key: String, float: () -> Unit): Any = Counter(key, float).also { counter = it }

    internal fun closed(token: Any) {
        if (counter === token) counter = null
    }
}

/** While this is composed, leaving the app floats the counter [key] with [float]; null for none. */
@Composable
internal fun FloatWhenLeaving(key: String?, float: () -> Unit) {
    val latest by rememberUpdatedState(float)
    DisposableEffect(key) {
        val token = key?.let { AutoFloat.open(it) { latest() } }
        onDispose { token?.let(AutoFloat::closed) }
    }
}
