package io.github.arcm111.dhikra.recitation

/** What the app listened to is doing, as far as its sound tells. */
enum class Playback {
    PLAYING,
    PAUSED,
    /** Something is playing, but by another app than the one listened to. */
    OTHER_APP,
}

/**
 * Tells the [Playback] from what is heard and whether the phone plays anything: the app itself can't
 * be asked. With [oneApp] only that app is heard, so playing without being heard is another's.
 *
 * A silence that lasts is taken for a pause, as browsers stay "playing" for long after one. Taken so
 * wrongly, between two ayat, it does no harm: the button then only asks to play.
 */
class PlaybackWatch(private val oneApp: Boolean) {
    private var activeSince = -1L
    private var lastHeard = -1L

    /** At [now] (ms): whether sound was [heard] since the last time, and [active], the phone playing. */
    fun at(now: Long, heard: Boolean, active: Boolean): Playback {
        if (!active) {
            activeSince = -1
            lastHeard = -1
            return Playback.PAUSED
        }
        if (activeSince < 0) activeSince = now
        if (heard) lastHeard = now
        val silent = now - maxOf(lastHeard, activeSince)
        return when {
            silent >= OTHER_AFTER_MS -> if (oneApp) Playback.OTHER_APP else Playback.PLAYING
            lastHeard >= 0 && silent < PAUSED_AFTER_MS -> Playback.PLAYING
            else -> Playback.PAUSED
        }
    }

    companion object {
        const val PAUSED_AFTER_MS = 3_000L
        const val OTHER_AFTER_MS = 20_000L
    }
}
