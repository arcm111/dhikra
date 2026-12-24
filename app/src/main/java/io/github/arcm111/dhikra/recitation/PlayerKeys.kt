package io.github.arcm111.dhikra.recitation

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Pauses and plays the app listened to as a headset's button does: Android gives the key to the app
 * that played last. It needs no permission, and says nothing of who took it: so the key is only sent
 * while it is the app listened to that plays (or nothing does).
 */
internal object PlayerKeys {
    /** Pauses it if it plays, else plays it; nothing while another app plays. */
    fun toggle(context: Context) {
        val wanted = when (Recitation.state.value.playback) {
            Playback.PLAYING -> Playback.PAUSED
            Playback.PAUSED -> Playback.PLAYING
            Playback.OTHER_APP -> return
        }
        // Not the key that does either: the app may have been paused, or played, a moment ago.
        val key = if (wanted == Playback.PLAYING) KeyEvent.KEYCODE_MEDIA_PLAY else KeyEvent.KEYCODE_MEDIA_PAUSE
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, key, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, key, 0))
        Recitation.pressed(wanted)
    }
}
