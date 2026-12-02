package io.github.arcm111.dhikra.ui.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The field's strength off the Earth's by more than this share: interference (the gauge's red). */
const val INTERFERENCE_SHARE = 0.35f

/** Within this share of the Earth's: as expected (the gauge's green; amber between). */
const val NORMAL_SHARE = 0.22f

/** How far the compass can be trusted just now. */
enum class CompassStatus {
    /** Calibrated, the field as expected where the user is. */
    Good,
    /** The phone asks to be calibrated (moved in a figure of eight). */
    Calibrate,
    /** The field is not the Earth's alone: metal, a magnet, a magnetic case nearby. */
    Interference,
}

/**
 * Where the phone's top points: [heading] clockwise from **true** north (degrees, smoothed),
 * [tilt] how far from lying flat (degrees), how far it can be trusted ([status]), and the
 * heading's likely error as the phone's own sensor fusion estimates it ([accuracy], ± degrees;
 * null where the phone does not say).
 */
data class CompassReading(
    val heading: Float,
    val tilt: Float,
    val status: CompassStatus,
    val accuracy: Float? = null,
    /** From Google's fused orientation (Play services), else from the phone's own sensors. */
    val fused: Boolean = false,
    /** The magnetic field's strength measured (smoothed) and the Earth's expected here (µT). */
    val field: Float = 0f,
    val expectedField: Float = 0f,
)

/**
 * The phone's heading while the screen is shown (sensors only while the page is in front): first
 * from Google's fused orientation (Play services: its calibration tuned per phone, and an error
 * estimate), else — no Play services, or no answer from it — from the phone's fused rotation vector
 * (or the accelerometer and magnetometer without one); turned to true north by the declination of
 * the World Magnetic Model at ([latitude], [longitude]). All offline. Null while nothing has been
 * read yet, or for good on a phone without a compass.
 */
@Composable
fun rememberCompass(latitude: Double, longitude: Double): State<CompassReading?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<CompassReading?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, latitude, longitude) {
        val compass = Compass(context, latitude, longitude, state)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> compass.start()
                Lifecycle.Event.ON_PAUSE -> compass.stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) compass.start()
        onDispose {
            lifecycle.removeObserver(observer)
            compass.stop()
        }
    }
    return state
}

/** True when the phone has what a compass needs (a magnetometer). */
fun hasCompass(context: Context): Boolean =
    context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

private class Compass(
    context: Context,
    latitude: Double,
    longitude: Double,
    private val out: MutableState<CompassReading?>,
) : SensorEventListener {
    private val appContext = context.applicationContext
    private val manager = context.getSystemService(SensorManager::class.java)
    // Google's fused orientation, where Play services are there.
    private val fusedClient = runCatching {
        if (com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) ==
            com.google.android.gms.common.ConnectionResult.SUCCESS
        ) com.google.android.gms.location.LocationServices.getFusedOrientationProviderClient(appContext) else null
    }.getOrNull()
    private var usingFused = false
    private var fusedHeard = false
    private val fusedListener = com.google.android.gms.location.DeviceOrientationListener(::onFused)
    private val watchdog = android.os.Handler(android.os.Looper.getMainLooper())
    // The app's own magnetic heading meanwhile (flat enough), to tell which north Google's is on.
    private var magneticAzimuth = Float.NaN
    private var northGap: Double? = null
    private val rotation = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magnetic = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val gravitySensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // The Earth's field where the user is (the World Magnetic Model, built into Android).
    private val field = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis())
    private val declination = field.declination
    private val expectedStrength = field.fieldStrength / 1000f // nT → µT
    private val expectedDip = field.inclination

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var haveGravity = false
    private var haveMagnetic = false
    private val matrix = FloatArray(9)
    private val remapped = FloatArray(9)
    private val inclinationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    // The heading, smoothed on its sine and cosine (no jump between 359° and 0°).
    private var sinSmooth = 0.0
    private var cosSmooth = 0.0
    private var started = false
    private var shown = Float.NaN
    private var magneticAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    // How far the field strength and dip are from the expected, smoothed; interference with hysteresis.
    private var strengthOff = 0f
    private var dipOff = 0f
    private var interfered = false
    private var accuracy: Float? = null
    // The field's strength, smoothed, for the gauge (µT).
    private var fieldShown = 0f
    // Since when the field has said otherwise than the warning shown (0: it agrees).
    private var changingSince = 0L

    fun start() {
        if (manager == null || magnetic == null) return
        // The field and gravity always: for the interference check (and the north check).
        manager.registerListener(this, magnetic, SensorManager.SENSOR_DELAY_GAME)
        gravitySensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        val client = fusedClient
        if (client == null) {
            startOwnHeading()
            return
        }
        usingFused = true
        fusedHeard = false
        runCatching {
            client.requestOrientationUpdates(
                com.google.android.gms.location.DeviceOrientationRequest.Builder(
                    com.google.android.gms.location.DeviceOrientationRequest.OUTPUT_PERIOD_DEFAULT,
                ).build(),
                androidx.core.content.ContextCompat.getMainExecutor(appContext),
                fusedListener,
            ).addOnFailureListener { fallBack() }
        }.onFailure { fallBack() }
        // Not a word from it soon: the phone's own sensors instead.
        watchdog.postDelayed({ if (usingFused && !fusedHeard) fallBack() }, FUSED_WAIT_MS)
    }

    fun stop() {
        watchdog.removeCallbacksAndMessages(null)
        if (usingFused) runCatching { fusedClient?.removeOrientationUpdates(fusedListener) }
        usingFused = false
        manager?.unregisterListener(this)
        started = false
    }

    /** Google's fused orientation unavailable here: the phone's own sensors give the heading. */
    private fun fallBack() {
        if (!usingFused) return
        usingFused = false
        runCatching { fusedClient?.removeOrientationUpdates(fusedListener) }
        startOwnHeading()
    }

    private fun startOwnHeading() {
        rotation?.let { manager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    /**
     * Google's heading: its own error estimate, the tilt from its attitude, and — as it is on true
     * north only where it knows the declination — put on true north by comparing it with the app's
     * own magnetic heading (their gap is the declination, or nothing).
     */
    private fun onFused(o: com.google.android.gms.location.DeviceOrientation) {
        if (!usingFused) return
        fusedHeard = true
        val q = o.attitude
        if (q.size >= 4) SensorManager.getRotationMatrixFromVector(matrix, floatArrayOf(q[0], q[1], q[2], q[3]))
        val tilt = Math.toDegrees(kotlin.math.acos(matrix[8].coerceIn(-1f, 1f).toDouble())).toFloat()
        o.headingErrorDegrees.takeIf { it < 180f }?.let { estimate -> accuracy = accuracy?.let { it + (estimate - it) * 0.1f } ?: estimate }
        val heading = o.headingDegrees.toDouble()
        if (abs(declination) >= 1f && !magneticAzimuth.isNaN() && tilt < 40f) {
            val gap = ((heading - magneticAzimuth + 540) % 360) - 180
            northGap = northGap?.let { it + (gap - it) * 0.02 } ?: gap
        }
        // Nearer no gap than the declination: Google's is on magnetic north — turned to true here.
        val onMagnetic = northGap?.let { abs(it) < abs(it - declination) } ?: false
        deliver(heading + if (onMagnetic) declination.toDouble() else 0.0, tilt)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) magneticAccuracy = accuracy
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                lowPass(event.values, gravity, if (event.sensor.type == Sensor.TYPE_GRAVITY) 1f else 0.2f, haveGravity)
                haveGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                lowPass(event.values, geomagnetic, 0.3f, haveMagnetic)
                haveMagnetic = true
                if (event.accuracy != magneticAccuracy) magneticAccuracy = event.accuracy
                checkField()
                if (usingFused) {
                    // The app's own magnetic heading, beside Google's (for which north it is on).
                    val r = FloatArray(9)
                    if (haveGravity && SensorManager.getRotationMatrix(r, null, gravity, geomagnetic)) {
                        val o = FloatArray(3)
                        SensorManager.getOrientation(r, o)
                        magneticAzimuth = Math.toDegrees(o[0].toDouble()).toFloat()
                    }
                } else if (rotation == null && haveGravity && SensorManager.getRotationMatrix(matrix, null, gravity, geomagnetic)) {
                    // Without the fused rotation, the heading comes from these two.
                    update()
                }
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (usingFused) return
                // Its fifth value, where given: the heading's estimated accuracy (radians).
                if (event.values.size > 4 && event.values[4] > 0f) {
                    val estimate = Math.toDegrees(event.values[4].toDouble()).toFloat()
                    accuracy = accuracy?.let { it + (estimate - it) * 0.1f } ?: estimate
                }
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                update()
            }
        }
    }

    /** The field's strength and dip against the Earth's here: off by much, something interferes. */
    private fun checkField() {
        if (!haveGravity) return
        val strength = sqrt(geomagnetic[0] * geomagnetic[0] + geomagnetic[1] * geomagnetic[1] + geomagnetic[2] * geomagnetic[2])
        val strengthNow = abs(strength - expectedStrength) / expectedStrength
        var dipNow = 0f
        val r = FloatArray(9)
        if (SensorManager.getRotationMatrix(r, inclinationMatrix, gravity, geomagnetic)) {
            // Android's sign is the model's opposite (a field dipping down reads negative).
            val dip = -Math.toDegrees(SensorManager.getInclination(inclinationMatrix).toDouble()).toFloat()
            dipNow = abs(dip - expectedDip)
        }
        strengthOff += (strengthNow - strengthOff) * 0.05f
        fieldShown = if (fieldShown == 0f) strength else fieldShown + (strength - fieldShown) * 0.05f
        dipOff += (dipNow - dipOff) * 0.05f
        // A phone's own reading drifts with the way it faces and as it turns (measured on a phone in
        // use: strength up to 27% off, dip up to 16°, while all was well; a magnet nearby, 60% and
        // more): only well beyond the drift is it interference, and only once it has lasted a
        // moment — as its end must, before the warning goes.
        val bad = if (interfered) strengthOff > EXIT_STRENGTH || dipOff > EXIT_DIP else strengthOff > ENTER_STRENGTH || dipOff > ENTER_DIP
        val now = android.os.SystemClock.elapsedRealtime()
        if (bad == interfered) {
            changingSince = 0L
        } else if (changingSince == 0L) {
            changingSince = now
        } else if (now - changingSince >= if (interfered) CLEAR_MS else ENTER_MS) {
            interfered = bad
            changingSince = 0L
        }
    }

    private fun update() {
        // Tilt: how far the screen's normal is from straight up.
        val tilt = Math.toDegrees(kotlin.math.acos(matrix[8].coerceIn(-1f, 1f).toDouble())).toFloat()
        // Held up (as to look through it): the heading of where its back faces.
        val m = if (tilt > 55f && SensorManager.remapCoordinateSystem(matrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, remapped)) remapped else matrix
        SensorManager.getOrientation(m, orientation)
        deliver(Math.toDegrees(orientation[0].toDouble()) + declination, tilt)
    }

    /** A heading (true north, degrees) and the tilt: smoothed, then shown. */
    private fun deliver(heading: Double, tilt: Float) {
        val s = sin(Math.toRadians(heading))
        val c = cos(Math.toRadians(heading))
        if (!started) {
            sinSmooth = s
            cosSmooth = c
            started = true
        } else {
            sinSmooth += (s - sinSmooth) * SMOOTHING
            cosSmooth += (c - cosSmooth) * SMOOTHING
        }
        val smooth = ((Math.toDegrees(atan2(sinSmooth, cosSmooth)) + 360) % 360).toFloat()
        // A little dead band: the needle still while the hand is.
        if (!shown.isNaN() && abs(((smooth - shown + 540) % 360) - 180) < DEAD_BAND) {
            publish(shown, tilt)
            return
        }
        shown = smooth
        publish(smooth, tilt)
    }

    private fun publish(heading: Float, tilt: Float) {
        val status = when {
            interfered -> CompassStatus.Interference
            magneticAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassStatus.Calibrate
            // Its own estimate poor (wider than ±25°): a figure of eight usually brings it in.
            (accuracy ?: 0f) > POOR_ACCURACY -> CompassStatus.Calibrate
            else -> CompassStatus.Good
        }
        val reading = CompassReading(heading, tilt, status, accuracy, fused = usingFused, field = fieldShown, expectedField = expectedStrength)
        val old = out.value
        if (old == null || old.status != status || old.fused != usingFused || abs(old.field - fieldShown) > 0.5f || abs(old.heading - heading) > 0.01f || abs(old.tilt - tilt) > 1f ||
            abs((old.accuracy ?: 0f) - (accuracy ?: 0f)) > 0.5f
        ) out.value = reading
    }

    private fun lowPass(input: FloatArray, output: FloatArray, alpha: Float, initialised: Boolean) {
        for (i in 0..2) output[i] = if (initialised) output[i] + alpha * (input[i] - output[i]) else input[i]
    }

    private companion object {
        const val SMOOTHING = 0.12

        /** How long Google's fused orientation has to answer before the phone's sensors take over. */
        const val FUSED_WAIT_MS = 2500L

        /** An estimated error wider than this (± degrees) asks for calibration. */
        const val POOR_ACCURACY = 25f
        const val DEAD_BAND = 0.25f

        // Interference: the field's strength (share) or dip (degrees) off the Earth's by more than
        // this, for ENTER_MS; cleared once within the exit values for CLEAR_MS.
        const val ENTER_STRENGTH = INTERFERENCE_SHARE
        const val ENTER_DIP = 25f
        const val EXIT_STRENGTH = NORMAL_SHARE
        const val EXIT_DIP = 18f
        const val ENTER_MS = 800L
        const val CLEAR_MS = 1500L
    }
}
