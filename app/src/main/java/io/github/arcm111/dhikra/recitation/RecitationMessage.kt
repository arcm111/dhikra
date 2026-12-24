package io.github.arcm111.dhikra.recitation

import androidx.annotation.StringRes
import io.github.arcm111.dhikra.R

/** What listening is at, said while no place is known. */
internal val RecitationState.message: Int
    @StringRes get() = when (status) {
        RecitationStatus.PREPARING -> R.string.recitation_preparing
        RecitationStatus.SILENT -> when {
            mic -> R.string.recitation_silent_mic
            app != null -> R.string.recitation_silent_app
            else -> R.string.recitation_silent
        }
        RecitationStatus.BLOCKED -> if (app != null) R.string.recitation_blocked_app else R.string.recitation_blocked
        RecitationStatus.UNKNOWN -> R.string.recitation_unknown
        else -> R.string.recitation_listening
    }
