package io.github.arcm111.dhikra.ui.qibla

import android.content.Context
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
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The phone's turning by the gyroscope alone (with the accelerometer): [azimuth] in its own frame —
 * not north, set at an arbitrary start — and [tilt]. No magnetometer, so metal and wiring cannot
 * bend it; it is given a direction by aligning it once with a known one. [session] changes each
 * time the sensor starts again (the frame with it), when any alignment is lost.
 */
data class GyroReading(val azimuth: Float, val tilt: Float, val session: Int)

/** True when the phone can turn by the gyroscope (a game rotation vector). */
fun hasGyro(context: Context): Boolean =
    context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null

/**
 * The gyroscope's heading while the screen is shown. Left behind — the screen off, another app in
 * front — the sensor keeps running a while ([GYRO_GRACE_MS]), so that its frame, and an alignment
 * made in it, is still there on coming back; stopped after that (an alignment then is lost).
 */
@Composable
fun rememberGyroHeading(): State<GyroReading?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<GyroReading?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val gyro = Gyro(context, state)
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val stop = Runnable { gyro.stop() }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    handler.removeCallbacks(stop)
                    gyro.start()
                }
                Lifecycle.Event.ON_STOP -> handler.postDelayed(stop, GYRO_GRACE_MS)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) gyro.start()
        onDispose {
            lifecycle.removeObserver(observer)
            handler.removeCallbacks(stop)
            gyro.stop()
        }
    }
    return state
}

/** How long the gyroscope keeps running once the app is left (the screen off, say). */
private const val GYRO_GRACE_MS = 3 * 60_000L

private class Gyro(context: Context, private val out: MutableState<GyroReading?>) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor = manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val matrix = FloatArray(9)
    private val remapped = FloatArray(9)
    private val orientation = FloatArray(3)
    private var session = 0
    private var started = false
    private var running = false
    private var sinSmooth = 0.0
    private var cosSmooth = 0.0

    /** Starts it (a new frame, a new session); running already, it goes on in its frame. */
    fun start() {
        val s = sensor ?: return
        if (running) return
        running = true
        session += 1
        started = false
        manager?.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        running = false
        manager?.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        val tilt = Math.toDegrees(kotlin.math.acos(matrix[8].coerceIn(-1f, 1f).toDouble())).toFloat()
        // Held up: the heading of where its back faces (as the magnetic compass does).
        val m = if (tilt > 55f && SensorManager.remapCoordinateSystem(matrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, remapped)) remapped else matrix
        SensorManager.getOrientation(m, orientation)
        val heading = Math.toDegrees(orientation[0].toDouble())
        val s = sin(Math.toRadians(heading))
        val c = cos(Math.toRadians(heading))
        if (!started) {
            sinSmooth = s
            cosSmooth = c
            started = true
        } else {
            // Lighter than the magnetic compass's: the gyroscope is steady already.
            sinSmooth += (s - sinSmooth) * 0.3
            cosSmooth += (c - cosSmooth) * 0.3
        }
        val azimuth = ((Math.toDegrees(atan2(sinSmooth, cosSmooth)) + 360) % 360).toFloat()
        val old = out.value
        if (old == null || old.session != session || abs(old.azimuth - azimuth) > 0.05f || abs(old.tilt - tilt) > 1f) {
            out.value = GyroReading(azimuth, tilt, session)
        }
    }
}

/**
 * A place set up for the indoor compass: where it is ([latitude], [longitude], when set on a map)
 * and the [bearing] from true north the phone's top pointed when last aligned there — so it can be
 * aligned again by laying the phone the same way. When [qibla] (older places), that way was the
 * qibla itself.
 */
data class QiblaPlace(
    val id: String,
    val name: String,
    val bearing: Float,
    val qibla: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/** Where the place is on the map; null for an older place set without one. */
val QiblaPlace.spot: io.github.arcm111.dhikra.data.LatLon?
    get() = latitude?.let { lat -> longitude?.let { io.github.arcm111.dhikra.data.LatLon(lat, it) } }

/** The saved places, the one chosen, and the compass's mode (outdoor or indoor), kept on the phone. */
object QiblaPlaces {
    private const val PREFS = "qibla"
    private const val KEY_PLACES = "places"
    private const val KEY_SELECTED = "selected_place"
    private const val KEY_INDOOR = "indoor"
    private const val KEY_HOME_LAT = "home_lat"
    private const val KEY_HOME_LON = "home_lon"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<QiblaPlace> = runCatching {
        val array = JSONArray(prefs(context).getString(KEY_PLACES, "[]"))
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            QiblaPlace(
                o.getString("id"),
                o.getString("name"),
                o.getDouble("bearing").toFloat(),
                o.optBoolean("qibla"),
                o.optDouble("lat").takeUnless { it.isNaN() },
                o.optDouble("lon").takeUnless { it.isNaN() },
            )
        }
    }.getOrDefault(emptyList())

    fun save(context: Context, places: List<QiblaPlace>) {
        val array = JSONArray()
        places.forEach { p ->
            val o = JSONObject().put("id", p.id).put("name", p.name).put("bearing", p.bearing.toDouble()).put("qibla", p.qibla)
            p.latitude?.let { o.put("lat", it) }
            p.longitude?.let { o.put("lon", it) }
            array.put(o)
        }
        prefs(context).edit { putString(KEY_PLACES, array.toString()) }
    }

    fun selected(context: Context): String? = prefs(context).getString(KEY_SELECTED, null)

    fun select(context: Context, id: String?) = prefs(context).edit { putString(KEY_SELECTED, id) }

    fun indoor(context: Context): Boolean? =
        prefs(context).takeIf { it.contains(KEY_INDOOR) }?.getBoolean(KEY_INDOOR, false)

    fun setIndoor(context: Context, indoor: Boolean) = prefs(context).edit { putBoolean(KEY_INDOOR, indoor) }

    /** Where the user set themselves on the map, the indoor compass's map centred there; null until set. */
    fun home(context: Context): io.github.arcm111.dhikra.data.LatLon? {
        val p = prefs(context)
        if (!p.contains(KEY_HOME_LAT) || !p.contains(KEY_HOME_LON)) return null
        return io.github.arcm111.dhikra.data.LatLon(
            java.lang.Double.longBitsToDouble(p.getLong(KEY_HOME_LAT, 0L)),
            java.lang.Double.longBitsToDouble(p.getLong(KEY_HOME_LON, 0L)),
        )
    }

    /**
     * The saved locations (places with a spot on the map), after making the location set before
     * there were several (the "home") one of them, named [homeName], in use when none was chosen.
     */
    fun locations(context: Context, homeName: String): List<QiblaPlace> {
        val places = load(context)
        val home = home(context)
        if (home != null) {
            val moved = if (places.any { it.spot == home }) places
            else places + QiblaPlace(java.util.UUID.randomUUID().toString(), homeName, 0f, latitude = home.latitude, longitude = home.longitude)
            save(context, moved)
            if (moved.none { it.id == selected(context) && it.spot != null }) select(context, moved.first { it.spot == home }.id)
            prefs(context).edit {
                remove(KEY_HOME_LAT)
                remove(KEY_HOME_LON)
            }
            return moved.filter { it.spot != null }
        }
        return places.filter { it.spot != null }
    }
}
