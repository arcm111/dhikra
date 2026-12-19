package io.github.arcm111.dhikra.recitation

import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What listening to a recitation is at. */
enum class RecitationStatus {
    /** Not listening. */
    OFF,
    /** The recognition getting ready. */
    PREPARING,
    /** Hearing a recitation, its place not known (yet, or any more). */
    LISTENING,
    /** Heard for a while, and nowhere in the Quran. */
    UNKNOWN,
    /** Nothing is playing. */
    SILENT,
    /** Something is playing, by an app that lets no other hear it. */
    BLOCKED,
    /** At [RecitationState.place]. */
    FOLLOWING,
}

/** Why listening ended, when it was not by its stop button. */
enum class RecitationEnd { SYSTEM, FAILED, IDLE }

data class RecitationState(
    val status: RecitationStatus = RecitationStatus.OFF,
    /** Where the recitation is (the last place known, while it pauses). */
    val place: RecitedPlace? = null,
    /** Whether the reader goes along with it: not once its reader turned a page or left, until they ask to go back. */
    val attached: Boolean = true,
    val ended: RecitationEnd? = null,
    /** The only app listened to; null: all of them. */
    val app: HeardApp? = null,
    /** The surah the reader was taken to by the recitation, rather than by its reader's choice. */
    val opened: Int? = null,
) {
    val on: Boolean get() = status != RecitationStatus.OFF
}

/**
 * The recitation another app plays, followed: told by [RecitationService], watched by the Quran
 * reader.
 */
object Recitation {
    /** Other apps can be heard from Android 10. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    private val current = MutableStateFlow(RecitationState())
    val state: StateFlow<RecitationState> = current.asStateFlow()

    private val word = MutableStateFlow<RecitedPlace?>(null)

    /** The word being recited, as it moves on between the recitation's places heard; null: not known. */
    val atWord: StateFlow<RecitedPlace?> = word.asStateFlow()

    /** Whether the reader goes along with the recitation. */
    fun attach(attached: Boolean) = current.update { it.copy(attached = attached) }

    /** The reader taken to [sura] by the recitation; null: to another, by its reader's choice. */
    fun opened(sura: Int?) = current.update { it.copy(opened = sura) }

    /** The way it ended, seen. */
    fun clearEnd() = current.update { it.copy(ended = null) }

    internal fun tellWord(place: RecitedPlace?) { word.value = place }

    /** Listening starts, to [app] alone or (null) to all. */
    internal fun begin(app: HeardApp?) {
        word.value = null
        current.value = RecitationState(RecitationStatus.PREPARING, app = app)
    }

    /** Another app is listened to from now on: what was heard of the one before is forgotten. */
    internal fun turnTo(app: HeardApp?) {
        word.value = null
        current.update { if (it.on) it.copy(status = RecitationStatus.PREPARING, place = null, app = app) else it }
    }

    internal fun tell(status: RecitationStatus, place: RecitedPlace?) =
        current.update { if (it.on) it.copy(status = status, place = place) else it }

    internal fun end(reason: RecitationEnd?) {
        word.value = null
        current.value = RecitationState(ended = reason)
    }
}
