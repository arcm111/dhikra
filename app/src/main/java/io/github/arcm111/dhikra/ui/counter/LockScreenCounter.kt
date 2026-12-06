package io.github.arcm111.dhikra.ui.counter

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.components.findActivity

/**
 * The daily counter over the lock screen. While it is open, a screen that sleeps by itself (the
 * user busy with something else) wakes onto the counter, still locked, to carry on counting —
 * with the phone's double tap to wake, or the power key. A screen turned off with the power key
 * locks as usual. Over the lock screen it takes the lock screen's black and white, the wallpaper behind it, and nothing
 * leads elsewhere without unlocking (see [rememberLockScreenSession]).
 *
 * Android does not say why the screen went off: it slept by itself when it was left untouched
 * for as long as the screen timeout.
 */
object LockScreenCounter {
    /** When the app was last touched ([SystemClock.elapsedRealtime]); from MainActivity.onUserInteraction. */
    @Volatile
    var lastInteraction: Long = 0L
        private set

    fun touched() {
        lastInteraction = SystemClock.elapsedRealtime()
    }

    /** Showing over the lock screen and asking to unlock: Android 8.1 and later. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

    /** Some leeway: the screen goes off a little after the timeout, or the timeout is read a little late. */
    const val SLACK_MS = 2_000L

    /** Whether a screen that went off [idleMs] after the last touch slept by itself, with the screen timeout [timeoutMs]. */
    fun sleptByItself(idleMs: Long, timeoutMs: Long): Boolean = idleMs >= timeoutMs - SLACK_MS

    /** The phone's screen timeout ("Screen timeout" in the display settings). */
    fun screenTimeout(context: Context): Long =
        runCatching { Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT).toLong() }
            .getOrDefault(DEFAULT_TIMEOUT_MS)

    private const val DEFAULT_TIMEOUT_MS = 30_000L

    fun isLocked(context: Context): Boolean =
        (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
}

/** The daily counter's lock-screen state: whether it shows over the locked phone, and the unlock guard. */
@Stable
internal class LockScreenSession(locked: Boolean, val unlockThen: (() -> Unit) -> Unit) {
    /** Shown over the lock screen: drawn in the lock screen's black and white, the wallpaper behind. */
    var locked by mutableStateOf(locked)
        internal set
}

/**
 * While this is composed (the daily counter is open) the app may show over the lock screen; it
 * stops when the counter closes. Over the lock screen the window lets the wallpaper show through.
 * [LockScreenSession.unlockThen] guards anything that leaves the counter: when the phone is locked,
 * it asks to unlock first (fingerprint, PIN …), and goes on only once unlocked.
 */
@Composable
internal fun rememberLockScreenSession(): LockScreenSession {
    val activity = LocalContext.current.findActivity()
    if (activity == null || !LockScreenCounter.supported) return remember { LockScreenSession(false) { action -> action() } }
    val session = remember(activity) {
        lateinit var created: LockScreenSession
        created = LockScreenSession(LockScreenCounter.isLocked(activity)) { action ->
            unlockThen(activity) {
                created.locked = false
                action()
            }
        }
        created
    }
    DisposableEffect(activity) {
        LockScreenCounter.touched()
        activity.setShowWhenLocked(true)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    // Slept by itself: it stays over the lock screen, already in its look (no flash
                    // of colour on waking); the power key: it locks as usual.
                    Intent.ACTION_SCREEN_OFF -> {
                        val idle = SystemClock.elapsedRealtime() - LockScreenCounter.lastInteraction
                        val byItself = LockScreenCounter.sleptByItself(idle, LockScreenCounter.screenTimeout(context))
                        activity.setShowWhenLocked(byItself)
                        if (byItself) session.locked = true
                    }
                    // Woken: locked or not (woken within the phone's lock delay, it is not).
                    Intent.ACTION_SCREEN_ON -> session.locked = LockScreenCounter.isLocked(context)
                    // Unlocked again, the counter still open: ready for the next time.
                    Intent.ACTION_USER_PRESENT -> {
                        session.locked = false
                        activity.setShowWhenLocked(true)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { activity.unregisterReceiver(receiver) }
            activity.setShowWhenLocked(false)
        }
    }
    LifecycleResumeEffect(activity) {
        session.locked = LockScreenCounter.isLocked(activity)
        onPauseOrDispose {}
    }
    // Over the lock screen the window is see-through, the wallpaper behind it, as on the lock screen.
    val locked = session.locked
    DisposableEffect(activity, locked) {
        if (!locked) return@DisposableEffect onDispose {}
        val window = activity.window
        val format = window.attributes.format
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawableResource(R.color.window_background)
            window.setFormat(format)
        }
    }
    return session
}

/** [action] at once when the phone is unlocked; else after the user unlocks it (nothing if they cancel). */
@RequiresApi(Build.VERSION_CODES.O_MR1)
private fun unlockThen(activity: Activity, action: () -> Unit) {
    if (!LockScreenCounter.isLocked(activity)) {
        action()
        return
    }
    val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    keyguard.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
        override fun onDismissSucceeded() = action()
    })
}
