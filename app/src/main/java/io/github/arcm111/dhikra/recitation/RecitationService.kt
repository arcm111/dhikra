package io.github.arcm111.dhikra.recitation

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import io.github.arcm111.dhikra.MainActivity
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.QuranDatabase
import io.github.arcm111.dhikra.ui.localized
import kotlin.concurrent.thread

/**
 * Listens to the recitation another app plays, as the user allowed it just before (Android asks
 * each time), and tells [Recitation] where in the Quran it is. Only the sound is taken — never the
 * screen, nor the microphone — and only its last seconds are kept, in memory, to be recognised on
 * the phone.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class RecitationService : Service() {

    private var projection: MediaProjection? = null
    @Volatile private var hearing: Hearing? = null
    @Volatile private var running = false
    /** Once ready. */
    @Volatile private var words: Words? = null
    @Volatile private var ended: RecitationEnd? = null

    private val projectionEnded = object : MediaProjection.Callback() {
        override fun onStop() {
            // Stopped by the system (its own chip, the screen locked, another app capturing).
            if (running) { ended = RecitationEnd.SYSTEM; stopSelf() }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val consent = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_CONSENT, Intent::class.java) }
        if (intent?.action == ACTION_TURN && running) {
            try {
                turn()
            } catch (e: Exception) {
                fail("unable to turn to another app", e)
            }
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP || consent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (running) return START_NOT_STICKY
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val granted = manager.getMediaProjection(Activity.RESULT_OK, consent) ?: error("no projection")
            projection = granted
            granted.registerCallback(projectionEnded, Handler(Looper.getMainLooper()))
            val app = HeardApps.chosen(this)
            val hearing = hear(granted, app)
            running = true
            Recitation.begin(app)
            show(app)
            thread(name = "recitation-sound") { listen(hearing) }
            thread(name = "recitation-recognition", priority = Thread.NORM_PRIORITY) { follow() }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to listen", e)
            ended = RecitationEnd.FAILED
            stopSelf()
        }
        return START_NOT_STICKY
    }

    /** Listens to the app chosen meanwhile, on the same consent, and starts over looking for the place. */
    private fun turn() {
        val app = HeardApps.chosen(this)
        val before = hearing
        val hearing = hear(checkNotNull(projection), app)
        words = null
        before?.let { runCatching { it.sound.stop() } }
        Recitation.turnTo(app)
        show(app)
        thread(name = "recitation-sound") { listen(hearing) }
    }

    /** Starts taking the sound of [app] (null: of all the apps). */
    private fun hear(projection: MediaProjection, app: HeardApp?): Hearing {
        val sound = record(projection, app?.let { HeardApps.uid(this, it.packageName) })
        return Hearing(sound, StereoWindow(RecitationRecognizer.SAMPLE_RATE * FIND_SECONDS)).also {
            sound.startRecording()
            hearing = it
        }
    }

    @SuppressLint("MissingPermission") // Asked before the consent (see the reader's listen button).
    private fun record(projection: MediaProjection, uid: Int?): AudioRecord {
        val rate = RecitationRecognizer.SAMPLE_RATE
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(rate)
            .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
            .build()
        val least = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        return AudioRecord.Builder()
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(least, rate * 4))
            .setAudioPlaybackCaptureConfig(
                AudioPlaybackCaptureConfiguration.Builder(projection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .run { if (uid != null) addMatchingUid(uid) else excludeUid(Process.myUid()) }
                    .build()
            )
            .build()
            .also { check(it.state == AudioRecord.STATE_INITIALIZED) { "AudioRecord not initialised" } }
    }

    /** Keeps the last seconds heard, and tells the word being said as they come. */
    private fun listen(hearing: Hearing) {
        val window = hearing.window
        val chunk = ShortArray(RecitationRecognizer.SAMPLE_RATE / 5) // 0.1 s
        val loudness = Loudness()
        var told = -1
        while (running && hearing === this.hearing) {
            val read = hearing.sound.read(chunk, 0, chunk.size)
            if (read > 0) {
                window.add(chunk, read)
                val quiet = loudness.quiet(chunk, read)
                val words = words?.takeIf { it.hearing === hearing } ?: continue
                val word = words.clock.wordAt(window.heard.toFloat() / RecitationRecognizer.SAMPLE_RATE, quiet) ?: -1
                if (word != told) {
                    told = word
                    Recitation.tellWord(if (word < 0) null else words.index.placeOfWord(word))
                    if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "word ${if (word < 0) null else words.index.placeOfWord(word)} at ${window.heard / 16} ms")
                }
            } else if (read < 0) {
                if (hearing === this.hearing) fail("read $read", null)
                break
            }
        }
        // Turned to another app: this sound is done with.
        if (running) hearing.sound.release()
    }

    /** Recognises the last seconds, again and again, and looks for them in the Quran. */
    private fun follow() {
        val recognizer: RecitationRecognizer
        val index: QuranIndex
        try {
            index = QuranIndex(wholeQuran(QuranDatabase.get(this)))
            recognizer = RecitationRecognizer(assets)
        } catch (e: Throwable) { // A missing native library is an Error.
            fail("recognition unavailable", e)
            return
        }
        try {
            val rate = RecitationRecognizer.SAMPLE_RATE
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            var status = RecitationStatus.LISTENING
            var heard = 0L
            var followed: Hearing? = null
            var matcher = RecitationMatcher(index)
            var clock = WordClock(index)
            while (running) {
                val start = SystemClock.elapsedRealtime()
                val hearing = hearing ?: break
                val window = hearing.window
                if (hearing !== followed) {
                    // Just started, or turned to another app: nothing known yet.
                    followed = hearing
                    matcher = RecitationMatcher(index)
                    clock = WordClock(index)
                    words = Words(index, clock, hearing)
                    status = RecitationStatus.LISTENING
                    heard = start
                    Recitation.tell(status, null)
                }
                if (window.peak(rate * 2) < QUIET) {
                    if (start - heard > IDLE_AFTER_MS) {
                        // Forgotten on: nothing to hear for long.
                        ended = RecitationEnd.IDLE
                        stopSelf()
                        break
                    }
                    // A pause between ayat is quiet too: said only once it lasts.
                    if (start - heard > SILENT_AFTER_MS && matcher.place == null) {
                        status = if (audio.isMusicActive) RecitationStatus.BLOCKED else RecitationStatus.SILENT
                    }
                } else {
                    if (status == RecitationStatus.SILENT || status == RecitationStatus.BLOCKED) status = RecitationStatus.LISTENING
                    heard = start
                    val seconds = if (matcher.place == null) FIND_SECONDS else if (matcher.followed) FOLLOW_SECONDS else LOOK_SECONDS
                    val sound = window.last(rate * seconds)
                    val said = recognizer.recognize(sound.samples, end = matcher.followed)
                    val from = sound.from.toFloat() / rate
                    matcher.hear(said.text, FloatArray(said.times.size) { said.times[it] + from })
                    clock.hear(matcher.words, sound.to.toFloat() / rate)
                    status = when {
                        matcher.place != null && matcher.misses < LOST_AFTER -> RecitationStatus.FOLLOWING
                        matcher.misses >= UNKNOWN_AFTER -> RecitationStatus.UNKNOWN
                        else -> RecitationStatus.LISTENING
                    }
                    if (Log.isLoggable(TAG, Log.DEBUG)) {
                        Log.d(TAG, "${SystemClock.elapsedRealtime() - start} ms, $status ${matcher.place}, misses ${matcher.misses}: ${said.text}")
                    }
                }
                if (!running) break
                if (hearing !== this.hearing) continue // Turned meanwhile: that was another app's.
                Recitation.tell(status, matcher.place)
                val rest = (if (matcher.followed) FOLLOW_STEP_MS else STEP_MS) - (SystemClock.elapsedRealtime() - start)
                Thread.sleep(rest.coerceAtLeast(100))
            }
        } catch (e: Throwable) {
            fail("recognition failed", e)
        } finally {
            recognizer.release()
        }
    }

    /** The words of the Quran, and which of them is being said in [hearing]. */
    private class Words(val index: QuranIndex, val clock: WordClock, val hearing: Hearing)

    /** The sound being taken (a new one when turned to another app), and its last seconds. */
    private class Hearing(val sound: AudioRecord, val window: StereoWindow)

    private fun fail(what: String, e: Throwable?) {
        if (!running) return
        Log.w(TAG, what, e)
        ended = RecitationEnd.FAILED
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        hearing?.sound?.let { runCatching { it.stop() }; it.release() }
        projection?.let { it.unregisterCallback(projectionEnded); it.stop() }
        Recitation.end(ended)
        super.onDestroy()
    }

    /** The notification, naming the app listened to. */
    @SuppressLint("MissingPermission") // Without it, it is just not shown.
    private fun show(app: HeardApp?) = NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification(app))

    private fun notification(app: HeardApp? = null): Notification {
        val ui = localized()
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(ui.getString(R.string.recitation_channel))
                .setDescription(ui.getString(R.string.recitation_channel_description))
                .setShowBadge(false)
                .build()
        )
        val immutable = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(
            this, 420, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), immutable,
        )
        val stop = PendingIntent.getService(this, 421, Intent(this, RecitationService::class.java).setAction(ACTION_STOP), immutable)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ui.getString(R.string.recitation_channel))
            .setContentText(if (app == null) ui.getString(R.string.recitation_notification) else ui.getString(R.string.recitation_notification_app, app.name))
            .setContentIntent(open)
            .addAction(0, ui.getString(R.string.recitation_stop), stop)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val TAG = "Recitation"
        private const val EXTRA_CONSENT = "consent"
        private const val ACTION_TURN = "io.github.arcm111.dhikra.recitation.TURN"
        private const val ACTION_STOP = "io.github.arcm111.dhikra.recitation.STOP"
        private const val CHANNEL_ID = "recitation"
        private const val NOTIFICATION_ID = 420

        /**
         * What is recognised at once, and how often: more to find a place (slow recitations say
         * little), or to look for it again; less, and oftener, to go along with it word by word.
         */
        private const val FIND_SECONDS = 16
        private const val LOOK_SECONDS = 10
        private const val FOLLOW_SECONDS = 6
        private const val STEP_MS = 1_500L
        private const val FOLLOW_STEP_MS = 500L
        /** Below this, nothing is heard (an app that can't be heard gives exact zeros). */
        private const val QUIET = 0.0005f
        private const val SILENT_AFTER_MS = 4_000L
        private const val IDLE_AFTER_MS = 10 * 60_000L
        /** Texts in a row found nowhere: the place is no longer sure; then, not the Quran. */
        private const val LOST_AFTER = 10
        private const val UNKNOWN_AFTER = 20

        /** Starts listening with the user's [consent] (the result of Android's own screen asking for it). */
        fun start(context: Context, consent: Intent) = ContextCompat.startForegroundService(
            context, Intent(context, RecitationService::class.java).putExtra(EXTRA_CONSENT, consent),
        )

        /** Listens to the app chosen ([HeardApps.choose]) from now on, when already listening. */
        fun turn(context: Context) {
            if (Recitation.state.value.on) context.startService(Intent(context, RecitationService::class.java).setAction(ACTION_TURN))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RecitationService::class.java))
        }

        /** The ayat to listen for: the basmala before each surah apart, as it is said there too. */
        private fun wholeQuran(database: QuranDatabase): List<IndexedAyah> = database.surahs().flatMap { surah ->
            val ref = io.github.arcm111.dhikra.data.QuranRef(surah.number, 1, surah.ayahCount)
            val ayat = checkNotNull(database.passage(ref)) { "no text for ${surah.number}" }.ayat.map { IndexedAyah(surah.number, it.number, it.text) }
            if (ref.opensWithBasmala) listOf(IndexedAyah(surah.number, 0, io.github.arcm111.dhikra.data.Quran.BASMALA)) + ayat else ayat
        }.also { check(it.isNotEmpty()) { "no Quran text" } }
    }
}
