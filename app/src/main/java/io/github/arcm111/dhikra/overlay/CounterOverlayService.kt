package io.github.arcm111.dhikra.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Choreographer
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.data.CounterStore
import io.github.arcm111.dhikra.data.DailyCounter
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.ReadingSpeeds
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.uiDigits
import io.github.arcm111.dhikra.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.SharedPreferences
import io.github.arcm111.dhikra.data.OverlayFade

/**
 * The floating counter: one daily counter as a small bubble over every app, counted with a tap
 * (see [OverlayCounterView]). A long press expands it into a box with the dhikr and its actions —
 * one step back, reset, reading along, and the full counter in the app. It lives in a foreground
 * service, with a quiet notification, while it is shown; counts go through [CounterStore], so the
 * app and the widget follow them.
 *
 * Reading along works as in the section reader: the repetition is read at the dhikr's learned
 * speed — the bubble's ring filling, the box's words lighting up — and waits for a tap, which
 * counts it, teaches the speed the user's real pace and starts the next.
 */
class CounterOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windows: WindowManager
    private lateinit var ui: Context
    private var bubble: OverlayCounterView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var box: View? = null
    private var boxParams: WindowManager.LayoutParams? = null
    /** The counter at the heart of the box. */
    private var boxDial: OverlayCounterView? = null
    /** Whether the box was moved since it opened (else the bubble comes back where it was). */
    private var boxMoved = false
    private var entryId: String? = null
    /**
     * A program step counted (rather than a daily counter): its progress key, its repetitions to
     * read, the day it is counted on and its section (to open it in the app). Null for a daily counter.
     */
    private var stepId: String? = null
    private var stepTarget: Int = 0
    private var stepDay: String = ""
    private var sectionId: String? = null
    private var title: String = ""
    private var text: String = ""
    private var count = 0
    private var snap: ValueAnimator? = null
    /** Tucked away at a side of the screen: -1 left, 1 right; 0 when shown. */
    private var tuckedSide = 0

    // Reading along.
    private var playing = false
    private var awaiting = false
    private var cycleStart = 0L
    private var speed = ProgramRepository.DEFAULT_LETTERS_PER_SECOND
    private var words: List<Word> = emptyList()
    private var shownWord = -2
    private var confirmReset = false
    // Left alone, the bubble fades (as set in the app's settings); not while reading along.
    private var fade = OverlayFade()
    private val dim = Runnable {
        // The tab at the edge never fades: it is what says the counter is still there.
        if (fade.enabled && !playing && tuckedSide == 0) bubble?.animate()?.alpha(fade.opacity)?.setDuration(400)?.start()
    }
    private val endConfirm = Runnable { setConfirmReset(false) }
    private val ticker = Choreographer.FrameCallback { tick() }

    // The size chosen in the app's settings, followed while the bubble is shown.
    private val sizeListener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
        if (key == KEY_SCALE) resize(prefs.getFloat(KEY_SCALE, 1f))
        if (key in OverlayFade.KEYS) {
            fade = ProgramRepository(applicationContext).loadOverlayFade()
            wake()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windows = getSystemService(WINDOW_SERVICE) as WindowManager
        ui = localized()
        getSharedPreferences(PREFS, MODE_PRIVATE).registerOnSharedPreferenceChangeListener(sizeListener)
        fade = ProgramRepository(applicationContext).loadOverlayFade()
        scope.launch {
            // Counted in the app: show its count.
            CounterStore.changes.filter { it == CounterStore.Source.APP }.collect { reload() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CLOSE) {
            stopSelf()
            return START_NOT_STICKY
        }
        val id = intent?.getStringExtra(EXTRA_ENTRY_ID)
        // Android asks for the notification at once; it is filled in once the entry is read.
        startInForeground(notification())
        if (id == null || !canShow(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        entryId = id
        stepId = intent.getStringExtra(EXTRA_STEP_ID)
        stepTarget = intent.getIntExtra(EXTRA_STEP_TARGET, 0).coerceAtLeast(1)
        stepDay = intent.getStringExtra(EXTRA_STEP_DAY) ?: io.github.arcm111.dhikra.data.ProgramDay.today(this)
        sectionId = intent.getStringExtra(EXTRA_SECTION_ID)
        shownEntryId = if (stepId == null) id else null
        bubble?.target = if (stepId != null) stepTarget else null
        scope.launch {
            val entry = withContext(Dispatchers.IO) {
                ProgramRepository(applicationContext).loadWithoutQuranText().library.entry(id)
            }
            if (entry == null) {
                stopSelf()
                return@launch
            }
            title = entry.title.ifBlank { entry.text }
            text = entry.text.ifBlank { entry.title }
            words = Word.split(text)
            count = withContext(Dispatchers.IO) { currentCount() }
            speed = withContext(Dispatchers.IO) { ReadingSpeeds.load(applicationContext, speedKey()) }
            if (bubble == null && !showBubble()) {
                stopSelf()
                return@launch
            }
            dials().forEach { it.target = if (stepId != null) stepTarget else null }
            setPlaying(false)
            collapse()
            render()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        getSharedPreferences(PREFS, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(sizeListener)
        scope.cancel()
        snap?.cancel()
        Choreographer.getInstance().removeFrameCallback(ticker)
        removeBox()
        bubble?.let { runCatching { windows.removeView(it) } }
        bubble = null
        if (shownEntryId == entryId) shownEntryId = null
        if (floatingKey == (stepId ?: entryId)) floatingKey = null
        super.onDestroy()
    }

    // ---------------------------------------------------------------- The bubble

    private fun showBubble(): Boolean {
        val view = OverlayCounterView(
            context = ui,
            onTap = { if (tuckedSide != 0) untuck() else countOne() },
            onLongPress = ::expand,
            onDrag = ::moveBy,
            onDragEnd = ::dropped,
            onTouched = ::wake,
        )
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val metrics = resources.displayMetrics
        view.target = if (stepId != null) stepTarget else null
        view.scale = prefs.getFloat(KEY_SCALE, 1f)
        val size = OverlayCounterView.sizePx(metrics.density, view.scale)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            // Where it was left last time; at first on the right edge, a third of the way down.
            x = prefs.getInt(KEY_X, metrics.widthPixels - size).coerceIn(0, metrics.widthPixels - size)
            y = prefs.getInt(KEY_Y, metrics.heightPixels / 3).coerceIn(0, metrics.heightPixels - size)
        }
        // Tucked away when it was closed: it comes back as the tab.
        val side = prefs.getInt(KEY_TUCKED, 0)
        if (side != 0) params.x = tuckedX(side, size)
        return runCatching { windows.addView(view, params) }
            .onSuccess {
                bubble = view
                bubbleParams = params
                setTucked(side)
                place(view, params)
                wake()
            }
            .isSuccess
    }

    /** The count shown: the step's on its day, or the daily counter's today (reads storage). */
    private fun currentCount(): Int {
        val id = entryId ?: return 0
        val step = stepId
        return if (step != null) CounterStore.stepCount(applicationContext, stepDay, step) else CounterStore.count(applicationContext, id)
    }

    /** Where the reading speed is learned: the step's, as in the reader, or the daily counter's. */
    private fun speedKey(): String = stepId ?: ReadingSpeeds.counterKey(entryId.orEmpty())

    /** Saves [delta] to what is counted, then shows the stored count. */
    private fun store(delta: Int) {
        val id = entryId ?: return
        val step = stepId
        val sync = { stored: Int -> if (stored != count) { count = stored; render() } }
        if (step != null) CounterStore.addStep(this, stepDay, step, delta, stepTarget, sync)
        else CounterStore.add(this, id, delta, sync)
    }

    /** A tap on the bubble or the box's text: +1; reading along, the repetition read, and the next. */
    private fun countOne() {
        entryId ?: return
        wake()
        // A step stops at its target: the step is done, and the gold bubble's tap goes back to its
        // section in the app, to go on with the next steps (the floating counter is then done with).
        if (stepId != null && count >= stepTarget) {
            bubble?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            setPlaying(false)
            openInApp()
            stopSelf()
            return
        }
        if (playing) {
            val elapsed = SystemClock.uptimeMillis() - cycleStart
            ReadingSpeeds.record(this, speedKey(), text, elapsed)
            ReadingSpeeds.learn(speed, speed, ArabicText.totalLetters(text), elapsed)?.let { speed = it.item }
            if (stepId == null || count + 1 < stepTarget) startCycle() else setPlaying(false)
        }
        count += 1
        render()
        store(1)
    }

    private fun undoOne() {
        entryId ?: return
        if (count == 0) return
        count -= 1
        render()
        store(-1)
    }

    /** Reset asks once more: the first tap arms it (the icon turns gold) for a few seconds. */
    private fun resetTapped() {
        val id = entryId ?: return
        if (count == 0) return
        if (!confirmReset) {
            setConfirmReset(true)
            return
        }
        setConfirmReset(false)
        box?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        count = 0
        render()
        val step = stepId
        if (step != null) CounterStore.resetStep(this, stepDay, step) else CounterStore.reset(this, id)
    }

    private fun setConfirmReset(armed: Boolean) {
        confirmReset = armed
        val button = box?.findViewById<ImageButton>(R.id.overlay_reset) ?: return
        button.removeCallbacks(endConfirm)
        button.setColorFilter(if (armed) OverlayCounterView.GOLD else WHITE)
        button.contentDescription = ui.getString(if (armed) R.string.counter_reset_confirm else R.string.counter_reset)
        if (armed) {
            button.postDelayed(endConfirm, RESET_CONFIRM_MS)
            android.widget.Toast.makeText(ui, R.string.counter_reset_confirm, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun reload() {
        entryId ?: return
        scope.launch {
            count = withContext(Dispatchers.IO) { currentCount() }
            speed = withContext(Dispatchers.IO) { ReadingSpeeds.load(applicationContext, speedKey()) }
            render()
        }
    }

    /** The dials shown: the bubble, and the box's while it is open. */
    private fun dials() = listOfNotNull(bubble, boxDial)

    private fun render() {
        dials().forEach { it.count = count }
        box?.let { view ->
            view.findViewById<View>(R.id.overlay_undo).alpha = if (count > 0) 1f else DISABLED_ALPHA
            view.findViewById<View>(R.id.overlay_reset).alpha = if (count > 0) 1f else DISABLED_ALPHA
        }
        NotificationManagerCompat.from(this).let { manager ->
            if (manager.areNotificationsEnabled()) runCatching { manager.notify(NOTIFICATION_ID, notification()) }
        }
    }

    private fun countLine() = uiDigits("$count/${if (stepId != null) stepTarget else DailyCounter.target(count)}")

    /** Solid while touched or in use; left alone, it fades after the set time (if fading is on). */
    private fun wake() {
        val view = bubble ?: return
        view.removeCallbacks(dim)
        view.animate().cancel()
        view.alpha = 1f
        if (fade.enabled && tuckedSide == 0) view.postDelayed(dim, fade.delaySeconds * 1_000L)
    }

    /** A new size from the settings: against the right side it stays there, elsewhere it stays on screen. */
    private fun resize(scale: Float) {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        val metrics = resources.displayMetrics
        val old = OverlayCounterView.sizePx(metrics.density, view.scale)
        val size = OverlayCounterView.sizePx(metrics.density, scale)
        val atRight = params.x + old >= metrics.widthPixels - 2
        view.scale = scale
        params.y = params.y.coerceIn(0, metrics.heightPixels - size)
        if (tuckedSide != 0) {
            // Tucked away it stays so, at the new size.
            params.x = tuckedX(tuckedSide, size)
            place(view, params)
            getSharedPreferences(PREFS, MODE_PRIVATE).edit {
                putInt(KEY_X, if (tuckedSide < 0) 0 else metrics.widthPixels - size)
                putInt(KEY_Y, params.y)
            }
            return
        }
        params.x = if (atRight) metrics.widthPixels - size else params.x.coerceIn(0, metrics.widthPixels - size)
        place(view, params)
        getSharedPreferences(PREFS, MODE_PRIVATE).edit {
            putInt(KEY_X, params.x)
            putInt(KEY_Y, params.y)
        }
        wake()
    }

    /**
     * The bubble follows the finger, and may go past a side of the screen, into the edge, until
     * only the tab shows. Crossing the point where letting go tucks it away (or brings it back out)
     * gives a tick.
     */
    private fun moveBy(dx: Float, dy: Float) {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        wake()
        snap?.cancel()
        val metrics = resources.displayMetrics
        val size = bubbleSize(view)
        val tab = tabPx()
        val before = view.edgeProgress >= TUCK_AT
        params.x = (params.x + dx.toInt()).coerceIn(tab - size, metrics.widthPixels - tab)
        params.y = (params.y + dy.toInt()).coerceIn(0, metrics.heightPixels - size)
        place(view, params)
        if (before != view.edgeProgress >= TUCK_AT) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /**
     * Let go: far enough into a side of the screen, it tucks away there, leaving the tab; else it
     * stays where it was put, unless that is close to a side — then it slides against it. Its place
     * is kept for next time.
     */
    private fun dropped() {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        val side = view.edgeSide
        if (side != 0 && view.edgeProgress >= TUCK_AT) {
            tuckInto(side)
            return
        }
        setTucked(0)
        val width = resources.displayMetrics.widthPixels
        val size = bubbleSize(view)
        val zone = SNAP_ZONE_DP * resources.displayMetrics.density
        val target = when {
            params.x < zone -> 0
            width - (params.x + size) < zone -> width - size
            else -> params.x
        }
        if (target != params.x) slideTo(view, params, target)
        getSharedPreferences(PREFS, MODE_PRIVATE).edit {
            putInt(KEY_X, target)
            putInt(KEY_Y, params.y)
            remove(KEY_TUCKED)
        }
        wake()
    }

    // ---------------------------------------------------------------- Tucked away at the edge

    private fun bubbleSize(view: OverlayCounterView) = OverlayCounterView.sizePx(resources.displayMetrics.density, view.scale)

    /** How much of the window shows (and can be touched) while tucked away: the tab and a little room round it. */
    private fun tabPx() = (TAB_VISIBLE_DP * resources.displayMetrics.density).toInt()

    /** The window's x tucked away at [side]: all but the tab past that side of the screen. */
    private fun tuckedX(side: Int, size: Int) = if (side < 0) tabPx() - size else resources.displayMetrics.widthPixels - tabPx()

    /** Moves the window to [params], and tells the bubble how far it is into a side of the screen. */
    private fun place(view: OverlayCounterView, params: WindowManager.LayoutParams) {
        runCatching { windows.updateViewLayout(view, params) }
        val width = resources.displayMetrics.widthPixels
        val size = bubbleSize(view)
        val travel = (size - tabPx()).coerceAtLeast(1).toFloat()
        when {
            params.x < 0 -> view.setEdge(-1, -params.x.toFloat(), (-params.x / travel).coerceIn(0f, 1f))
            params.x + size > width -> view.setEdge(1, (width - params.x).toFloat(), ((params.x + size - width) / travel).coerceIn(0f, 1f))
            else -> view.setEdge(0, 0f, 0f)
        }
    }

    /** Slides the window to [target], the bubble melting into an edge or coming out of it on the way. */
    private fun slideTo(view: OverlayCounterView, params: WindowManager.LayoutParams, target: Int, then: () -> Unit = {}) {
        snap?.cancel()
        var cancelled = false
        snap = ValueAnimator.ofInt(params.x, target).apply {
            duration = 200
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener {
                params.x = it.animatedValue as Int
                place(view, params)
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: android.animation.Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (!cancelled) then()
                }
            })
            start()
        }
    }

    /** Tucks the bubble away at [side], leaving the tab; reading along stops, nothing to read along with. */
    private fun tuckInto(side: Int) {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        if (playing) setPlaying(false)
        val size = bubbleSize(view)
        setTucked(side)
        slideTo(view, params, tuckedX(side, size))
        getSharedPreferences(PREFS, MODE_PRIVATE).edit {
            // Where it comes back: against that side.
            putInt(KEY_X, if (side < 0) 0 else resources.displayMetrics.widthPixels - size)
            putInt(KEY_Y, params.y)
            putInt(KEY_TUCKED, side)
        }
    }

    /** A tap on the tab: the bubble comes back out, against the side it was tucked into. */
    private fun untuck() {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        val side = tuckedSide
        if (side == 0) return
        setTucked(0)
        val target = if (side < 0) 0 else resources.displayMetrics.widthPixels - bubbleSize(view)
        slideTo(view, params, target)
        getSharedPreferences(PREFS, MODE_PRIVATE).edit {
            putInt(KEY_X, target)
            putInt(KEY_Y, params.y)
            remove(KEY_TUCKED)
        }
        wake()
    }

    private fun setTucked(side: Int) {
        tuckedSide = side
        val view = bubble ?: return
        view.tucked = side != 0
        if (side != 0) {
            // Never faded while tucked away.
            view.removeCallbacks(dim)
            view.animate().cancel()
            view.alpha = 1f
        }
    }

    // ---------------------------------------------------------------- Reading along

    private fun setPlaying(on: Boolean) {
        playing = on
        Choreographer.getInstance().removeFrameCallback(ticker)
        syncBox()
        if (on) {
            startCycle()
            wake()
        } else {
            awaiting = false
            dials().forEach {
                it.awaiting = false
                it.cycle = null
            }
            wake()
        }
    }

    private fun startCycle() {
        cycleStart = SystemClock.uptimeMillis()
        awaiting = false
        dials().forEach { it.awaiting = false }
        Choreographer.getInstance().removeFrameCallback(ticker)
        Choreographer.getInstance().postFrameCallback(ticker)
    }

    /** One frame of a repetition: how much is read at the learned speed. */
    private fun tick() {
        if (!playing || awaiting) return
        val read = (SystemClock.uptimeMillis() - cycleStart) / 1000f * speed
        val total = words.lastOrNull()?.end ?: 0f
        val progress = if (total > 0f) (read / total).coerceIn(0f, 1f) else 1f
        dials().forEach { it.cycle = progress }
        highlight(words.indexOfFirst { it.end > read }.let { if (it < 0) words.size else it })
        if (progress >= 1f) {
            // Read: it waits for the tap that counts it.
            awaiting = true
            dials().forEach { it.awaiting = true }
            dials().last().performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        } else {
            Choreographer.getInstance().postFrameCallback(ticker)
        }
    }

    /** The box's text with [current] word lit up, those read before it bright, the rest faint; -1 plain. */
    private fun highlight(current: Int) {
        if (current == shownWord && current != -1) return
        shownWord = current
        val view = box?.findViewById<TextView>(R.id.overlay_text) ?: return
        if (current < 0 || words.isEmpty()) {
            view.text = text
            return
        }
        val spans = SpannableString(text)
        words.forEachIndexed { index, word ->
            val color = when {
                index < current -> READ
                index == current -> OverlayCounterView.GOLD
                else -> UNREAD
            }
            spans.setSpan(ForegroundColorSpan(color), word.from, word.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        view.text = spans
    }

    // ---------------------------------------------------------------- The box

    /** A long press: the bubble opens into the box, where it stands. */
    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun expand() {
        val view = bubble ?: return
        val anchor = bubbleParams ?: return
        if (box != null) return
        val content = LayoutInflater.from(ui).inflate(R.layout.overlay_counter_box, null)
        content.layoutDirection = if (AppLanguage.current.isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        // The full-screen counter's texture of faint stars over the box's night green.
        content.background = android.graphics.drawable.LayerDrawable(
            arrayOf(content.background, StarLatticeDrawable(resources.displayMetrics.density))
        )
        // The counter, large in the middle: a tap counts, a drag moves the box, a long press folds it.
        val dial = OverlayCounterView(
            context = ui,
            onTap = ::countOne,
            onLongPress = ::collapse,
            onDrag = ::moveBoxBy,
            onDragEnd = {},
        ).apply {
            scale = BOX_DIAL_SCALE
            disc = false
            target = if (stepId != null) stepTarget else null
            count = this@CounterOverlayService.count
        }
        content.findViewById<android.widget.FrameLayout>(R.id.overlay_dial).addView(
            dial,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        content.findViewById<View>(R.id.overlay_undo).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            undoOne()
        }
        content.findViewById<View>(R.id.overlay_reset).setOnClickListener { resetTapped() }
        content.findViewById<View>(R.id.overlay_play).setOnClickListener { setPlaying(!playing) }
        // The full counter in the app: the floating one is no longer needed.
        content.findViewById<View>(R.id.overlay_expand).setOnClickListener {
            setPlaying(false)
            openInApp()
            stopSelf()
        }
        content.findViewById<View>(R.id.overlay_close).setOnClickListener { stopSelf() }
        // A drag on the box (its handle, its text, anywhere but a button) moves it; a touch
        // anywhere else on the screen folds it back into the bubble.
        val slop = android.view.ViewConfiguration.get(ui).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var lastX = 0f
        var lastY = 0f
        var moving = false
        content.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    collapse()
                    false
                }
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    lastX = downX; lastY = downY
                    moving = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!moving && kotlin.math.hypot(event.rawX - downX, event.rawY - downY) > slop) moving = true
                    if (moving) {
                        moveBoxBy(event.rawX - lastX, event.rawY - lastY)
                        lastX = event.rawX; lastY = event.rawY
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }

        val metrics = resources.displayMetrics
        val boxWidth = minOf((BOX_WIDTH_DP * metrics.density).toInt(), metrics.widthPixels - (16 * metrics.density).toInt())
        content.measure(
            View.MeasureSpec.makeMeasureSpec(boxWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val onLeft = anchor.x + view.width / 2 < metrics.widthPixels / 2
        val params = WindowManager.LayoutParams(
            boxWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            // Growing from the bubble's corner towards the open side of the screen.
            x = (if (onLeft) anchor.x else anchor.x + view.width - boxWidth).coerceIn(0, metrics.widthPixels - boxWidth)
            y = anchor.y.coerceIn(0, maxOf(0, metrics.heightPixels - content.measuredHeight))
        }
        if (runCatching { windows.addView(content, params) }.isFailure) return
        box = content
        boxParams = params
        boxDial = dial
        boxMoved = false
        content.alpha = 0f
        content.scaleX = 0.9f
        content.scaleY = 0.9f
        content.pivotX = if (onLeft) 0f else boxWidth.toFloat()
        content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start()
        // The bubble steps aside: hidden, and its window lets touches through while the box is open.
        view.removeCallbacks(dim)
        view.visibility = View.INVISIBLE
        anchor.flags = anchor.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { windows.updateViewLayout(view, anchor) }
        syncBox()
        render()
    }

    /** The box as reading along stands: its play icon, and the words read so far. */
    private fun syncBox() {
        box?.findViewById<ImageButton>(R.id.overlay_play)?.apply {
            setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
            contentDescription = ui.getString(if (playing) R.string.pause else R.string.play)
        }
        shownWord = -2
        highlight(if (!playing) -1 else if (awaiting) words.size else 0)
    }

    /** The box moves with the finger, staying on the screen. */
    private fun moveBoxBy(dx: Float, dy: Float) {
        val view = box ?: return
        val params = boxParams ?: return
        val metrics = resources.displayMetrics
        params.x = (params.x + dx.toInt()).coerceIn(0, maxOf(0, metrics.widthPixels - view.width))
        params.y = (params.y + dy.toInt()).coerceIn(0, maxOf(0, metrics.heightPixels - view.height))
        runCatching { windows.updateViewLayout(view, params) }
        boxMoved = true
    }

    /**
     * The box folds back into the bubble (reading along goes on there). The bubble comes back
     * where it was — or, when the box was moved, where the box was left: at its corner on the side
     * the box stands.
     */
    private fun collapse() {
        val shown = box ?: return
        val placed = boxParams
        setConfirmReset(false)
        removeBox()
        val view = bubble ?: return
        val params = bubbleParams ?: return
        if (placed != null && boxMoved) {
            val metrics = resources.displayMetrics
            val size = OverlayCounterView.sizePx(metrics.density, view.scale)
            val onLeft = placed.x + shown.width / 2 < metrics.widthPixels / 2
            params.x = (if (onLeft) placed.x else placed.x + shown.width - size).coerceIn(0, metrics.widthPixels - size)
            params.y = placed.y.coerceIn(0, metrics.heightPixels - size)
            getSharedPreferences(PREFS, MODE_PRIVATE).edit {
                putInt(KEY_X, params.x)
                putInt(KEY_Y, params.y)
            }
        }
        params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        runCatching { windows.updateViewLayout(view, params) }
        view.visibility = View.VISIBLE
        wake()
    }

    private fun removeBox() {
        box?.let { runCatching { windows.removeView(it) } }
        box = null
        boxParams = null
        boxDial = null
    }

    private fun openInApp() {
        val id = entryId ?: return
        startActivity(openIntent(id))
    }

    /** The app on what is counted: the step's section, or the daily counter. */
    private fun openIntent(id: String?) = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .apply {
            when {
                stepId != null -> sectionId?.let { putExtra(io.github.arcm111.dhikra.reminder.ReminderScheduler.EXTRA_SECTION_ID, it) }
                id != null -> putExtra(Widgets.EXTRA_COUNTER_ID, id)
            }
        }

    // ---------------------------------------------------------------- The notification

    private fun startInForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun notification(): Notification {
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(ui.getString(R.string.overlay_channel))
                .setDescription(ui.getString(R.string.overlay_channel_description))
                .setShowBadge(false)
                .build()
        )
        val open = PendingIntent.getActivity(
            this, 400, openIntent(entryId), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val close = PendingIntent.getService(
            this, 401, Intent(this, CounterOverlayService::class.java).setAction(ACTION_CLOSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title.ifBlank { ui.getString(R.string.overlay_channel) })
            .setContentText(if (title.isBlank()) null else countLine())
            .setContentIntent(open)
            .addAction(0, ui.getString(R.string.close), close)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /** One word of the dhikr: its place in the text, and the letters read by its end. */
    private data class Word(val from: Int, val to: Int, val end: Float) {
        companion object {
            fun split(text: String): List<Word> {
                var letters = 0f
                return Regex("\\S+").findAll(text).map { match ->
                    letters += ArabicText.totalLetters(match.value)
                    Word(match.range.first, match.range.last + 1, letters)
                }.toList()
            }
        }
    }

    companion object {
        private const val EXTRA_ENTRY_ID = "entry_id"
        private const val EXTRA_STEP_ID = "step_id"
        private const val EXTRA_STEP_TARGET = "step_target"
        private const val EXTRA_STEP_DAY = "step_day"
        private const val EXTRA_SECTION_ID = "section_id"
        private const val ACTION_CLOSE = "io.github.arcm111.dhikra.overlay.CLOSE"
        private const val CHANNEL_ID = "counter_overlay"
        private const val NOTIFICATION_ID = 7_001
        private const val PREFS = "dhikra"
        private const val KEY_X = "overlay_x"
        private const val KEY_Y = "overlay_y"
        /** Tucked away at a side of the screen when last left: -1 left, 1 right (absent when shown). */
        private const val KEY_TUCKED = "overlay_tucked"
        /** How much of the bubble's window shows while tucked away (the tab and room to touch it). */
        private const val TAB_VISIBLE_DP = 24
        /** How far into the edge it must go for letting go to tuck it away (a share of the way). */
        private const val TUCK_AT = 0.45f
        /** The bubble's size, a share of the default; written by the app's settings. */
        const val KEY_SCALE = "overlay_scale"
        private const val DISABLED_ALPHA = 0.35f
        private const val RESET_CONFIRM_MS = 3_000L
        private const val SNAP_ZONE_DP = 40
        private const val BOX_WIDTH_DP = 300
        /** The box's counter: larger than the bubble at its default size, the box's centre. */
        private const val BOX_DIAL_SCALE = 1.45f
        private const val WHITE = 0xEBFFFFFF.toInt()
        private const val READ = 0xEBFFFFFF.toInt()
        private const val UNREAD = 0x80FFFFFF.toInt()

        /** The counter shown floating now, if any. */
        @Volatile
        var shownEntryId: String? = null
            private set

        /** What is floating, or about to: a daily counter's text, or the step counted; null for nothing. */
        @Volatile
        var floatingKey: String? = null
            private set

        /** Whether the app may draw over other apps ("Display over other apps"). */
        fun canShow(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

        /** Floats the daily counter [entryId] over other apps (replacing one already floating). */
        fun start(context: Context, entryId: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, CounterOverlayService::class.java).putExtra(EXTRA_ENTRY_ID, entryId),
            )
            floatingKey = entryId
        }

        /**
         * Floats a program step over other apps: its text [entryId], counted up to [target] as the
         * step [stepId]'s progress on [day]; tapping through opens its section [sectionId].
         */
        fun startStep(context: Context, entryId: String, stepId: String, target: Int, day: String, sectionId: String?) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, CounterOverlayService::class.java)
                    .putExtra(EXTRA_ENTRY_ID, entryId)
                    .putExtra(EXTRA_STEP_ID, stepId)
                    .putExtra(EXTRA_STEP_TARGET, target)
                    .putExtra(EXTRA_STEP_DAY, day)
                    .putExtra(EXTRA_SECTION_ID, sectionId),
            )
            floatingKey = stepId
        }

        /**
         * Closes it from the app in front, after whatever it was asked before: one only just started
         * must first show its notification, or Android takes the app down.
         */
        fun close(context: Context) {
            runCatching { context.startService(Intent(context, CounterOverlayService::class.java).setAction(ACTION_CLOSE)) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CounterOverlayService::class.java))
        }

        @Suppress("DEPRECATION")
        internal fun overlayType() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }
}
