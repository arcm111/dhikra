package io.github.arcm111.dhikra.recitation

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackWatchTest {
    @Test
    fun aPauseBetweenAyatIsStillPlaying() {
        val watch = PlaybackWatch(oneApp = true)
        assertEquals(Playback.PLAYING, watch.at(0, heard = true, active = true))
        assertEquals(Playback.PLAYING, watch.at(2_500, heard = false, active = true))
        assertEquals(Playback.PLAYING, watch.at(5_000, heard = true, active = true))
    }

    @Test
    fun nothingPlayingIsPaused() {
        val watch = PlaybackWatch(oneApp = true)
        watch.at(0, heard = true, active = true)
        assertEquals(Playback.PAUSED, watch.at(500, heard = false, active = false))
        assertEquals(Playback.PLAYING, watch.at(9_000, heard = true, active = true))
    }

    @Test
    fun playingWithoutBeingHeardIsAnotherApp_onceItLasts() {
        val watch = PlaybackWatch(oneApp = true)
        watch.at(0, heard = true, active = true)
        watch.at(500, heard = false, active = false)
        assertEquals(Playback.PAUSED, watch.at(60_000, heard = false, active = true))
        assertEquals(Playback.OTHER_APP, watch.at(60_000 + PlaybackWatch.OTHER_AFTER_MS, heard = false, active = true))
        assertEquals(Playback.PLAYING, watch.at(90_000, heard = true, active = true))
    }

    @Test
    fun aBrowserPausedButStillOpenIsPaused() {
        val watch = PlaybackWatch(oneApp = true)
        watch.at(0, heard = true, active = true)
        assertEquals(Playback.PAUSED, watch.at(PlaybackWatch.PAUSED_AFTER_MS, heard = false, active = true))
        assertEquals(Playback.PAUSED, watch.at(12_000, heard = false, active = true))
        assertEquals(Playback.PLAYING, watch.at(13_000, heard = true, active = true))
    }

    @Test
    fun listeningToAllApps_oneNotLettingItselfBeHeardIsPlaying() {
        val watch = PlaybackWatch(oneApp = false)
        assertEquals(Playback.PAUSED, watch.at(0, heard = false, active = true))
        assertEquals(Playback.PLAYING, watch.at(PlaybackWatch.OTHER_AFTER_MS, heard = false, active = true))
        assertEquals(Playback.PAUSED, watch.at(61_000, heard = false, active = false))
    }
}
