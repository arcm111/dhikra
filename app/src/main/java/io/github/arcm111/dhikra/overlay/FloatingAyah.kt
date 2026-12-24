package io.github.arcm111.dhikra.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.view.isVisible
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.Quran
import io.github.arcm111.dhikra.data.QuranDatabase
import io.github.arcm111.dhikra.data.QuranPassage
import io.github.arcm111.dhikra.data.QuranRef
import io.github.arcm111.dhikra.recitation.Playback
import io.github.arcm111.dhikra.recitation.PlayerKeys
import io.github.arcm111.dhikra.recitation.Recitation
import io.github.arcm111.dhikra.recitation.RecitationState
import io.github.arcm111.dhikra.recitation.RecitationStatus
import io.github.arcm111.dhikra.recitation.RecitedPlace
import io.github.arcm111.dhikra.recitation.message
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

/**
 * The surah being recited, floating over the other apps while the app listening to it is left, in
 * the expanded floating counter's box: the surah's name on top, then three lines of its text, the
 * line recited in focus and the word being said lit, gliding on line by line (see [AyahView]). Its
 * buttons pause and play the app listened to, make the text smaller or larger, go back to the app,
 * and stop listening ([onStop]); dragged anywhere else, it moves. Only once "Display over other
 * apps" was allowed, and unless floating by itself was turned off in the settings.
 */
internal class FloatingAyah(private val context: Context, private val onStop: () -> Unit) {

    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private var card: Card? = null
    /** The surah last shown: its name and ayat. */
    private var surah: Pair<String, QuranPassage>? = null

    /** Shows and hides it, and keeps it at the recitation, until [scope] ends (then [hide] it). */
    fun follow(scope: CoroutineScope) = scope.launch {
        combine(Recitation.state, Recitation.atWord, AppInFront.shown) { state, word, inFront -> Triple(state, word, inFront) }
            .collectLatest { (state, word, inFront) ->
                if (inFront || !state.on) {
                    hide()
                    return@collectLatest
                }
                val card = card ?: show() ?: return@collectLatest
                card.playback(state.playback, state.mic)
                val following = state.status == RecitationStatus.FOLLOWING
                val place = (word.takeIf { following } ?: state.place)
                if (place == null) {
                    card.say(state)
                    return@collectLatest
                }
                val (name, passage) = surah?.takeIf { it.second.ref.sura == place.sura } ?: read(place.sura) ?: return@collectLatest
                card.at(place, name, passage, following)
            }
    }

    /** Laid out anew: the screen was turned. */
    fun turned() {
        val shown = card ?: return
        hide()
        val new = show() ?: return
        val state = Recitation.state.value
        new.playback(state.playback, state.mic)
        val (place, name, passage) = shown.last ?: return new.say(state)
        new.at(place, name, passage, following = state.status == RecitationStatus.FOLLOWING)
    }

    fun hide() {
        card?.let { runCatching { windows.removeView(it.root) } }
        card = null
    }

    private fun show(): Card? {
        if (!CounterOverlayService.canShow(context) || !ProgramRepository(context.applicationContext).loadOverlayAuto()) return null
        val new = Card(context.localized())
        return if (runCatching { windows.addView(new.root, new.params) }.isSuccess) new.also { card = it } else null
    }

    private suspend fun read(sura: Int): Pair<String, QuranPassage>? = withContext(Dispatchers.IO) {
        val quran = QuranDatabase.get(context)
        val surah = quran.surahs().firstOrNull { it.number == sura } ?: return@withContext null
        quran.passage(QuranRef(sura, 1, surah.ayahCount))?.let { surah.name to it }
    }?.also { surah = it }

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private inner class Card(private val ui: Context) {
        val root: View = LayoutInflater.from(ui).inflate(R.layout.overlay_ayah, null)
        private val title = root.findViewById<TextView>(R.id.ayah_surah)
        private val playDivider = root.findViewById<View>(R.id.ayah_play_divider)
        private val status = root.findViewById<TextView>(R.id.ayah_status)
        private val smaller = root.findViewById<View>(R.id.ayah_smaller)
        private val larger = root.findViewById<View>(R.id.ayah_larger)
        private val play = root.findViewById<ImageButton>(R.id.ayah_play)
        private val text = AyahView(ui)
        /** What it shows. */
        var last: Triple<RecitedPlace, String, QuranPassage>? = null
            private set

        val params: WindowManager.LayoutParams

        init {
            root.layoutDirection = if (AppLanguage.current.isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            val metrics = context.resources.displayMetrics
            // The full-screen counter's texture of faint stars over the box's night green, as the counter's box.
            root.background = android.graphics.drawable.LayerDrawable(arrayOf(root.background, StarLatticeDrawable(metrics.density)))
            val margin = (MARGIN_DP * metrics.density).toInt()
            val width = minOf((MAX_WIDTH_DP * metrics.density).toInt(), metrics.widthPixels - 2 * margin)
            params = WindowManager.LayoutParams(
                width,
                WindowManager.LayoutParams.WRAP_CONTENT,
                CounterOverlayService.overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                // Where it was left last time; at first in the middle, low on the screen.
                x = prefs.getInt(KEY_X, (metrics.widthPixels - width) / 2).coerceIn(0, maxOf(0, metrics.widthPixels - width))
                y = prefs.getInt(KEY_Y, metrics.heightPixels * 6 / 10).coerceIn(0, metrics.heightPixels * 9 / 10)
            }
            root.findViewById<FrameLayout>(R.id.ayah_text).addView(
                text, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT),
            )
            size(prefs.getInt(KEY_SIZE, 0))
            play.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                PlayerKeys.toggle(context)
            }
            smaller.setOnClickListener { resize(-1, it) }
            larger.setOnClickListener { resize(1, it) }
            root.findViewById<View>(R.id.ayah_open).setOnClickListener { open() }
            root.findViewById<View>(R.id.ayah_stop).setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onStop()
            }
            dragged()
        }

        /** The player's button, as the player is. */
        /** The player's button; none for the microphone (no player of the phone's to play or pause). */
        fun playback(playback: Playback, mic: Boolean) {
            play.isVisible = !mic
            playDivider.isVisible = !mic
            val playing = playback == Playback.PLAYING
            play.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
            play.contentDescription = ui.getString(if (playing) R.string.recitation_pause else R.string.recitation_play)
            play.isEnabled = playback != Playback.OTHER_APP
            play.alpha = if (play.isEnabled) 1f else DISABLED_ALPHA
        }

        /** No ayah known yet: what listening is at. */
        fun say(state: RecitationState) {
            last = null
            title.text = ui.getString(R.string.ayah_waiting)
            status.setText(state.message)
            status.isVisible = true
            text.isVisible = false
            awake(false)
        }

        /** At [place], of the surah [name]; its word lit while [following]. */
        fun at(place: RecitedPlace, name: String, passage: QuranPassage, following: Boolean) {
            last = Triple(place, name, passage)
            // The surah's name only; its text all there, the ayah's number closing each ayah.
            title.text = ui.getString(R.string.quran_reader_surah, name)
            status.isVisible = false
            text.isVisible = true
            text.surah(place.sura, passage.ref.opensWithBasmala, passage.ayat.map { it.text })
            text.at(place.ayah, if (following) place.word else 0)
            awake(following)
        }

        /** Nobody touches the screen while it is followed; once locked, no app could be heard. */
        private fun awake(on: Boolean) {
            val flags = if (on) params.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            else params.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
            if (flags == params.flags) return
            params.flags = flags
            if (root.isAttachedToWindow) runCatching { windows.updateViewLayout(root, params) }
        }

        private fun resize(by: Int, button: View) {
            val step = (prefs.getInt(KEY_SIZE, 0) + by).coerceIn(SMALLEST, LARGEST)
            button.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            prefs.edit { putInt(KEY_SIZE, step) }
            size(step)
        }

        private fun size(step: Int) {
            text.setTextSize(TEXT_SP + step * STEP_SP)
            smaller.alpha = if (step > SMALLEST) 1f else DISABLED_ALPHA
            larger.alpha = if (step < LARGEST) 1f else DISABLED_ALPHA
        }

        /** Back to the app, its reader going along with the recitation. */
        private fun open() {
            Recitation.attach(true)
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }

        /** A drag anywhere but on its buttons moves it; its place is kept for next time. */
        private fun dragged() {
            val slop = ViewConfiguration.get(ui).scaledTouchSlop
            var downX = 0f; var downY = 0f
            var startX = 0; var startY = 0
            var moving = false
            root.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX; downY = event.rawY
                        // Where it really is: kept on the screen as it grows.
                        val metrics = context.resources.displayMetrics
                        startX = params.x
                        startY = params.y.coerceIn(0, maxOf(0, metrics.heightPixels - view.height))
                        moving = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX; val dy = event.rawY - downY
                        if (!moving && hypot(dx, dy) > slop) moving = true
                        if (moving) {
                            val metrics = context.resources.displayMetrics
                            params.x = (startX + dx.toInt()).coerceIn(0, maxOf(0, metrics.widthPixels - view.width))
                            params.y = (startY + dy.toInt()).coerceIn(0, maxOf(0, metrics.heightPixels - view.height))
                            runCatching { windows.updateViewLayout(view, params) }
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (moving) prefs.edit {
                        putInt(KEY_X, params.x)
                        putInt(KEY_Y, params.y)
                    }
                }
                true
            }
        }
    }

    private companion object {
        const val PREFS = "recitation"
        const val KEY_X = "ayah_x"
        const val KEY_Y = "ayah_y"
        /** The text's size, in steps from the default. */
        const val KEY_SIZE = "ayah_size"
        const val TEXT_SP = 23f
        const val STEP_SP = 3f
        const val SMALLEST = -2
        const val LARGEST = 6
        const val MARGIN_DP = 10
        const val MAX_WIDTH_DP = 460
        const val DISABLED_ALPHA = 0.35f
    }
}
