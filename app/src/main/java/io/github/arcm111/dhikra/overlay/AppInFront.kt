package io.github.arcm111.dhikra.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the app's own screen is shown, as against another app's (told by MainActivity). */
object AppInFront {
    private val current = MutableStateFlow(false)
    val shown: StateFlow<Boolean> = current.asStateFlow()

    internal fun tell(shown: Boolean) { current.value = shown }
}
