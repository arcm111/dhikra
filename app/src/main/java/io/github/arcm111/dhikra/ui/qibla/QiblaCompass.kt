package io.github.arcm111.dhikra.ui.qibla

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.QiblaMath
import io.github.arcm111.dhikra.ui.components.KaabaIcon
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Within this many degrees of the qibla, the phone is facing it. */
private const val ALIGNED_DEGREES = 3f

/** The sun at least this high for it to be pointed at (or to cast a clear shadow). */
private const val SUN_MIN_ELEVATION = 5.0

/** The sun's yellow, on the dial and beside its guidance. */
private val SunYellow = Color(0xFFF2C14E)

/** The dial's north, a soft red that reads on the dark green. */
private val NorthRed = Color(0xFFFF8A80)

/**
 * The qibla from ([latitude], [longitude]) on the dark green of the prayer times' card, two ways:
 * **outdoors**, the magnetic compass (true north, how far it can be trusted shown in the dial) and
 * the sun's own guidance; **indoors**, where wiring and steel bend a magnetic compass, the
 * gyroscope alone, aligned once with a place's known direction (a wall, a prayer mat). All
 * offline; the sensors run only while it is shown.
 */
@Composable
fun QiblaCompass(latitude: Double, longitude: Double, timeZone: String?, modifier: Modifier = Modifier, countryCode: String? = null) {
    val context = LocalContext.current
    val qibla = remember(latitude, longitude) { QiblaMath.bearing(latitude, longitude).toFloat() }
    val distanceKm = remember(latitude, longitude) { QiblaMath.distanceToKaaba(latitude, longitude) }
    // The world round the user, under the dial (read once, off the main thread).
    val worldMap by produceState<io.github.arcm111.dhikra.data.WorldMap?>(null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { io.github.arcm111.dhikra.data.WorldMap.load(context) }.getOrNull()
        }
    }
    val compassThere = remember { hasCompass(context) }
    val gyroThere = remember { hasGyro(context) }
    var indoor by remember { mutableStateOf(QiblaPlaces.indoor(context) ?: (!compassThere && gyroThere)) }
    val face = QiblaFaceData(qibla, worldMap, latitude, longitude, distanceKm, countryCode)

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ModeSwitch(indoor = indoor, onChange = { indoor = it; QiblaPlaces.setIndoor(context, it) })
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.qibla_bearing, uiDigits(qibla.roundToInt())),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        Text(
            stringResource(R.string.qibla_distance, uiDigits(distanceKm.roundToInt())),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(8.dp))
        when {
            indoor && gyroThere -> IndoorQibla(face)
            indoor -> Hint(stringResource(R.string.qibla_no_gyro))
            compassThere -> OutdoorQibla(face, latitude, longitude, timeZone)
            else -> {
                Hint(stringResource(R.string.qibla_no_compass))
                OutdoorSun(latitude, longitude, timeZone, compass = null, onCalibrated = {})
            }
        }
    }
}

/** What every face of the dial shares: the qibla, the map, where the user is and how far Makkah. */
private class QiblaFaceData(
    val qibla: Float,
    val map: io.github.arcm111.dhikra.data.WorldMap?,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    /** The city's country (ISO), for finding a postcode. */
    val countryCode: String? = null,
)

/** Outdoors or indoors: two halves of one bar, the chosen one filled white. */
@Composable
private fun ModeSwitch(indoor: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .width(260.dp)
            .height(IntrinsicSize.Min)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .padding(3.dp)
            .selectableGroup(),
    ) {
        listOf(false to R.string.qibla_mode_outdoor, true to R.string.qibla_mode_indoor).forEach { (value, label) ->
            val on = value == indoor
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) Color.White else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onChange(value) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (on) Color(0xFF14382A) else Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.8f),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

/** Outdoors: the magnetic compass in the dial, the field's gauge, and the sun's guidance. */
@Composable
private fun OutdoorQibla(face: QiblaFaceData, latitude: Double, longitude: Double, timeZone: String?) {
    val context = LocalContext.current
    val reading by rememberCompass(latitude, longitude)
    // Set by pointing the phone at the sun: what the compass is off by (cleared on interference).
    var sunOffset by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(reading?.status) {
        if (reading?.status == CompassStatus.Interference) sunOffset = null
    }
    val sun by rememberSun(latitude, longitude)
    val heading = reading?.let { r -> sunOffset?.let { (r.heading + it + 360f) % 360f } ?: r.heading }
    val sunCalibrated = sunOffset != null
    val (status, tone) = reading?.let { r ->
        val spread = r.accuracy?.takeIf { !sunCalibrated && it in 0.5f..90f }?.roundToInt()
        val words = when {
            r.status == CompassStatus.Interference -> stringResource(R.string.qibla_short_interference)
            r.status == CompassStatus.Calibrate && !sunCalibrated -> stringResource(R.string.qibla_short_calibrate)
            sunCalibrated -> stringResource(R.string.qibla_status_sun)
            else -> stringResource(R.string.qibla_short_good)
        }
        val tone = when {
            r.status == CompassStatus.Interference -> WarnRed
            r.status == CompassStatus.Calibrate && !sunCalibrated -> MustardLight
            else -> GoodGreen
        }
        (if (spread != null) words + "  ·  ±" + uiDigits(spread) + "°" else words) to tone
    } ?: ("" to Color.White)
    QiblaDial(
        face = face,
        heading = heading,
        sunAzimuth = sun.azimuth.toFloat().takeIf { sun.elevation > 0 },
        accuracy = reading?.accuracy?.takeIf { !sunCalibrated },
        status = status,
        statusTone = tone,
        layFlat = reading?.tilt?.let { it in 25f..55f } == true,
    )
    reading?.takeIf { it.field > 0f && it.expectedField > 0f }?.let { r -> FieldGauge(r.field, r.expectedField) }
    // What to do about it, in full, under the gauge.
    when {
        reading?.status == CompassStatus.Interference -> Advice(stringResource(R.string.qibla_status_interference))
        reading?.status == CompassStatus.Calibrate && !sunCalibrated -> Advice(stringResource(R.string.qibla_status_calibrate))
    }
    // In the debug build: where the heading comes from.
    val debuggable = remember { (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
    if (debuggable) reading?.let { r ->
        Text(
            if (r.fused) "Google fused orientation" else "Android sensors",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    Spacer(Modifier.height(12.dp))
    OutdoorSun(
        latitude,
        longitude,
        timeZone,
        compass = reading,
        calibrated = sunCalibrated,
        onCalibrated = { sunOffset = it },
    )
}

@Composable
private fun Advice(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.75f),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
    )
}

/** The sun now, a fresh look every half minute. */
@Composable
private fun rememberSun(latitude: Double, longitude: Double) =
    produceState(QiblaMath.sun(latitude, longitude, System.currentTimeMillis()), latitude, longitude) {
        while (true) {
            value = QiblaMath.sun(latitude, longitude, System.currentTimeMillis())
            delay(30_000)
        }
    }

/** Outdoors only: today's moments the sun lines up with the qibla, and the calibration by it. */
@Composable
private fun OutdoorSun(
    latitude: Double,
    longitude: Double,
    timeZone: String?,
    compass: CompassReading?,
    calibrated: Boolean = false,
    onCalibrated: (Float?) -> Unit,
) {
    val sun by rememberSun(latitude, longitude)
    val zone = remember(timeZone) { TimeZone.getTimeZone(timeZone ?: TimeZone.getDefault().id) }
    val today = remember(zone) { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = zone }.format(System.currentTimeMillis()) }
    val alignment = remember(latitude, longitude, today) { QiblaMath.sunAlignment(latitude, longitude, today, zone, SUN_MIN_ELEVATION) }
    SunGuide(
        toward = alignment.toward?.let { minutesIn(it, zone) },
        shadow = alignment.shadow?.let { minutesIn(it, zone) },
        sunUp = sun.elevation >= SUN_MIN_ELEVATION,
        canCalibrate = compass != null,
        calibrated = calibrated,
        onCalibrate = { compass?.let { r -> onCalibrated(QiblaMath.signedDelta(sun.azimuth, r.heading.toDouble()).toFloat()) } },
        onReset = { onCalibrated(null) },
    )
}

/** An alignment of the gyroscope: in its [session], its azimuth plus [offset] is true north's; made at [at]. */
private data class GyroAlignment(val session: Int, val offset: Float, val at: Long, val place: String)

/**
 * Indoors: the gyroscope's heading, given its direction by aligning the phone — on the map round
 * where the user set themselves (turned until it lies as the streets do, north up), or with a saved
 * place's known direction; its likely error grows with the time since (drift), so re-aligning now
 * and then. Not aligned, the dial gives way to that map.
 */
@Composable
private fun IndoorQibla(face: QiblaFaceData) {
    val context = LocalContext.current
    val gyro by rememberGyroHeading()
    var places by remember { mutableStateOf(QiblaPlaces.load(context)) }
    var selectedId by remember { mutableStateOf(QiblaPlaces.selected(context)) }
    // The place in use: the one chosen (by default the last set up), else the first.
    val selected = places.firstOrNull { it.id == selectedId } ?: places.firstOrNull()
    var alignment by remember { mutableStateOf<GyroAlignment?>(null) }
    // Lost when the sensor starts again (its frame with it) or another place is chosen (an
    // alignment on the map of the user's location holds whichever place is chosen).
    val live = alignment?.takeIf { a -> a.session == gyro?.session && (a.place == selected?.id || a.place == HOME_ALIGNMENT) }
    // Where the user set themselves, for the map; the map shown while not aligned, or asked for again.
    var home by remember { mutableStateOf(QiblaPlaces.home(context)) }
    var realign by remember { mutableStateOf(false) }
    var setHome by remember { mutableStateOf(false) }
    // Where the map starts: the location set for it, or else the place in use's spot on the map.
    val placeSpot = selected?.let { p -> p.latitude?.let { lat -> p.longitude?.let { io.github.arcm111.dhikra.data.LatLon(lat, it) } } }
    val mapStart = home ?: placeSpot
    // Asked for once, the first time indoors with no location known.
    LaunchedEffect(Unit) {
        if (mapStart == null) setHome = true
    }
    val now by produceState(android.os.SystemClock.elapsedRealtime()) {
        while (true) {
            delay(5_000)
            value = android.os.SystemClock.elapsedRealtime()
        }
    }
    val minutes = live?.let { ((now - it.at).coerceAtLeast(0) / 60_000f) }
    val drift = minutes?.let { GYRO_BASE_ERROR + GYRO_DRIFT_PER_MINUTE * it }
    val heading = gyro?.let { g -> live?.let { (g.azimuth + it.offset + 360f) % 360f } }
    // The map open: for a new place (null), or to align [selected] again.
    var mapFor by remember { mutableStateOf<MapTask?>(null) }

    fun choose(id: String) {
        selectedId = id
        QiblaPlaces.select(context, id)
    }

    val mapHome = mapStart
    val onMap = mapHome != null && (live == null || realign)
    // The map's turn: the gyroscope's heading plus [mapOffset] — first the magnetic compass's guess
    // (or the alignment in use), then turned by hand until the map lies as round the user.
    var mapOffset by remember { mutableStateOf<Float?>(null) }
    val compass by rememberCompassWhile(onMap, face.latitude, face.longitude)
    val latestGyro by androidx.compose.runtime.rememberUpdatedState(gyro)
    val latestCompass by androidx.compose.runtime.rememberUpdatedState(compass)
    val latestLive by androidx.compose.runtime.rememberUpdatedState(live)
    LaunchedEffect(onMap) {
        if (!onMap) {
            mapOffset = null
            return@LaunchedEffect
        }
        // (The compass's first reading may come a moment after the gyroscope's: it is waited for, briefly.)
        var waited = 0
        while (mapOffset == null) {
            val g = latestGyro
            val guess = latestCompass?.heading
            if (g != null && (guess != null || waited >= 2_000)) {
                mapOffset = latestLive?.offset ?: guess?.let { it - g.azimuth } ?: -g.azimuth
            }
            delay(100)
            waited += 100
        }
    }
    val mapHeading = gyro?.let { g -> mapOffset?.let { ((g.azimuth + it) % 360f + 360f) % 360f } }
    if (mapHome != null && onMap) {
        // The map round the user, turning with the phone; turned by hand until it lies as around them, «Done».
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MapAlignFace(mapHome, mapHeading, minOf(maxWidth, 330.dp), onTurn = { by -> mapOffset = (mapOffset ?: 0f) + by })
        }
        Text(
            stringResource(R.string.indoor_align_map_hint),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.Button(
            onClick = {
                val g = gyro
                val offset = mapOffset
                if (g != null && offset != null) {
                    // The map lies as round the user: its heading is the compass's from now on.
                    alignment = GyroAlignment(g.session, offset, android.os.SystemClock.elapsedRealtime(), HOME_ALIGNMENT)
                    realign = false
                }
            },
            enabled = mapHeading != null,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF14382A)),
        ) { Text(stringResource(R.string.indoor_align_done)) }
    } else {
        QiblaDial(
            face = face,
            heading = heading,
            sunAzimuth = null,
            accuracy = drift,
            status = when {
                live != null -> stringResource(R.string.qibla_indoor_status, uiDigits(drift!!.roundToInt()))
                selected == null -> stringResource(R.string.qibla_indoor_add_first)
                else -> stringResource(R.string.qibla_indoor_align_first)
            },
            statusTone = if (live != null && (drift ?: 0f) <= 6f) GoodGreen else MustardLight,
            layFlat = gyro?.tilt?.let { it in 25f..55f } == true,
        )
    }
    Spacer(Modifier.height(10.dp))
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.White.copy(alpha = 0.07f),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The map of where the user is: to align on it again, or to set (change) that place.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mapStart != null && live != null && !realign) {
                    androidx.compose.material3.Button(
                        onClick = { realign = true },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF14382A)),
                    ) { Text(stringResource(R.string.indoor_align_again)) }
                }
                OutlinedButton(
                    onClick = { setHome = true },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                ) { Text(stringResource(if (home == null) R.string.indoor_home_set else R.string.indoor_home_change), color = Color.White) }
            }
            if (places.isEmpty()) {
                Text(stringResource(R.string.qibla_indoor_intro), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
            }
            // The places set up, to switch between; then one to set up another.
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                places.forEach { place -> PlaceChip(place.name, place.id == selected?.id) { choose(place.id) } }
                PlaceChip("+ " + stringResource(R.string.qibla_place_add), false) { mapFor = MapTask(null) }
            }
            selected?.let { place ->
                Text(
                    stringResource(if (live == null) R.string.place_align_how else R.string.place_realign_how),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // On the map, from the place's spot.
                    androidx.compose.material3.Button(
                        onClick = { mapFor = MapTask(place) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF14382A)),
                    ) { Text(stringResource(R.string.place_align_map)) }
                    // The phone laid as when last aligned here.
                    OutlinedButton(
                        onClick = {
                            gyro?.let { g ->
                                val bearing = if (place.qibla) face.qibla else place.bearing
                                alignment = GyroAlignment(g.session, bearing - g.azimuth, android.os.SystemClock.elapsedRealtime(), place.id)
                            }
                        },
                        enabled = gyro != null,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    ) { Text(stringResource(R.string.place_align_same), color = Color.White) }
                    Spacer(Modifier.weight(1f))
                    androidx.compose.material3.IconButton(onClick = {
                        places = places.filterNot { it.id == place.id }
                        QiblaPlaces.save(context, places)
                        if (alignment?.place == place.id) alignment = null
                        places.firstOrNull()?.let { choose(it.id) }
                    }) {
                        androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.Outlined.Delete,
                            stringResource(R.string.qibla_place_delete),
                            tint = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
                if (minutes != null) {
                    Text(
                        stringResource(R.string.qibla_aligned_ago, uiDigits(minutes.roundToInt())) +
                            if (minutes >= 3f) "  ·  " + stringResource(R.string.qibla_drift_hint) else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }
            RemoveLocationPermission()
        }
    }
    if (setHome) {
        HomeLocationDialog(
            countryCode = face.countryCode,
            start = mapStart,
            onDismiss = { setHome = false },
            onSave = { at ->
                QiblaPlaces.setHome(context, at)
                home = at
                setHome = false
                // Aligned on the new map next.
                realign = true
            },
        )
    }
    mapFor?.let { task ->
        // A first guess for the arrow: the magnetic compass's heading (fine-tuned on the map).
        val compass by rememberCompass(face.latitude, face.longitude)
        PlaceMapDialog(
            place = task.place,
            countryCode = face.countryCode,
            cityCenter = io.github.arcm111.dhikra.data.LatLon(face.latitude, face.longitude),
            gyro = gyro,
            guessHeading = compass?.heading,
            onDismiss = { mapFor = null },
            onSave = { setup ->
                val g = gyro
                val id = task.place?.id ?: java.util.UUID.randomUUID().toString()
                val saved = QiblaPlace(
                    id = id,
                    name = task.place?.name ?: setup.name,
                    bearing = setup.bearing,
                    latitude = setup.position.latitude,
                    longitude = setup.position.longitude,
                )
                // Kept (replacing it when aligned again: its spot and the way the phone lay), in use.
                places = if (task.place == null) places + saved else places.map { if (it.id == id) saved else it }
                QiblaPlaces.save(context, places)
                choose(id)
                if (g != null) {
                    alignment = GyroAlignment(g.session, setup.bearing - setup.gyroAzimuth, android.os.SystemClock.elapsedRealtime(), id)
                }
                mapFor = null
            },
        )
    }
}

/** The magnetic compass only while [on] (the map's first guess), its sensors off otherwise. */
@Composable
private fun rememberCompassWhile(on: Boolean, latitude: Double, longitude: Double): androidx.compose.runtime.State<CompassReading?> {
    if (!on) return remember { mutableStateOf(null) }
    return rememberCompass(latitude, longitude)
}

/** An alignment made on the map of the user's location (not with a saved place). */
private const val HOME_ALIGNMENT = "home"

/** The map open: to set up a new place ([place] null), or to align [place] again. */
private class MapTask(val place: QiblaPlace?)

/** The gyroscope's likely error just after aligning (±°), and how much it grows a minute. */
private const val GYRO_BASE_ERROR = 1.5f
private const val GYRO_DRIFT_PER_MINUTE = 1.5f

@Composable
private fun PlaceChip(text: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (on) Color.White else Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (on) Color(0xFF14382A) else Color.White,
        )
    }
}

/** [millis]'s time of day in [zone] (minutes from midnight). */
private fun minutesIn(millis: Long, zone: TimeZone): Int =
    Calendar.getInstance(zone).apply { timeInMillis = millis }.let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

private val GoodGreen = Color(0xFF9EE0B6)
private val WarnRed = Color(0xFFFFB4AB)


/**
 * The compass, after a classic marine one: a dark bezel with the degrees every 30°, a face with the
 * world round the user (Saudi Arabia in gold, Makkah marked), the four directions — north in red —
 * and a compass rose in the middle, all turning with the phone (north where north is). The qibla: a
 * gold line from the user to Makkah, and the Kaaba round the face; a fixed pointer at the top is the
 * way the phone faces (gold, with one buzz, when it faces the qibla). Inside, under the rose: how
 * far to turn, and how far the heading can be trusted ([status]); a soft wedge at the pointer shows
 * its likely error ([accuracy], ± degrees).
 */
@Composable
private fun QiblaDial(
    face: QiblaFaceData,
    heading: Float?,
    sunAzimuth: Float?,
    accuracy: Float?,
    status: String,
    statusTone: Color,
    layFlat: Boolean,
) {
    val haptic = LocalHapticFeedback.current
    val delta = heading?.let { QiblaMath.signedDelta(face.qibla.toDouble(), it.toDouble()).toFloat() }
    val aligned = delta != null && abs(delta) <= ALIGNED_DEGREES
    LaunchedEffect(aligned) {
        if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val turn = when {
        delta == null -> ""
        aligned -> stringResource(R.string.qibla_facing)
        delta > 0 -> stringResource(R.string.qibla_turn_right, uiDigits(delta.roundToInt()))
        else -> stringResource(R.string.qibla_turn_left, uiDigits((-delta).roundToInt()))
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth, 330.dp)
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            DialCanvas(face, heading, sunAzimuth, accuracy, aligned, size)
            // Inside, below the rose: how far to turn, and how far it can be trusted.
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(top = size * 0.34f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFF1E3B30).copy(alpha = 0.78f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (turn.isNotEmpty()) {
                    Text(
                        turn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (aligned) MustardLight else Color.White,
                    )
                }
                if (status.isNotEmpty()) {
                    Text(status, style = MaterialTheme.typography.labelSmall, color = statusTone, textAlign = TextAlign.Center)
                }
                if (layFlat) {
                    Text(stringResource(R.string.qibla_lay_flat), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun DialCanvas(
    face: QiblaFaceData,
    heading: Float?,
    sunAzimuth: Float?,
    accuracy: Float?,
    aligned: Boolean,
    size: Dp,
) {
    val measurer = rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    // The ring (its scale and degrees, the four directions among them) from its outer edge — room
    // above for the pointer — to the groove, and the face with the map inside the groove, as wide
    // as the ring leaves it.
    val outerPx = sizePx / 2 - with(density) { 14.dp.toPx() }
    val ringPx = with(density) { 32.dp.toPx() }
    val groovePx = with(density) { 9.dp.toPx() }
    val facePx = outerPx - ringPx - groovePx
    // The map's reach: a little past the Kaaba, so Makkah and Saudi Arabia show whole on the face
    // (not under 1,000 km, nor past 13,000 — beyond, the world is too bent to read).
    val viewKm = (face.distanceKm * MAP_ZOOM_OUT).coerceIn(MAP_MIN_KM, MAP_MAX_KM)
    val mapPaths = remember(face.map, face.latitude, face.longitude, sizePx) {
        face.map?.let { worldPaths(it, face.latitude, face.longitude, (facePx / viewKm).toFloat()) }
    }
    val makkahLabel = stringResource(R.string.qibla_makkah)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val cardinals = if (rtl) listOf("ش", "ق", "ج", "غ") else listOf("N", "E", "S", "W")
    // Between them (in English only: Arabic has no short forms for them).
    val between = if (rtl) null else listOf("NE", "SE", "SW", "NW")
    val gold = MustardLight
    val kaaba = rememberVectorPainter(KaabaIcon)
    Canvas(Modifier.size(size)) {
        val center = Offset(this.size.width / 2, this.size.height / 2)
        val turnDeg = -(heading ?: 0f)
        fun at(azimuth: Float, r: Float): Offset {
            val a = Math.toRadians((azimuth + turnDeg).toDouble() - 90)
            return Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
        }
        val ringInner = outerPx - ringPx
        // The ring, flat, with a soft shadow under it on the card's green.
        drawCircle(Color.Black.copy(alpha = 0.18f), outerPx + 3.dp.toPx(), center + Offset(0f, 3.dp.toPx()))
        drawCircle(DialRing, outerPx, center)
        // The groove, a darker band, and the face inside it.
        drawCircle(DialGroove, ringInner, center)
        drawCircle(DialGrooveDeep, ringInner - groovePx * 0.35f, center, style = Stroke(groovePx * 0.3f))
        drawCircle(DialFace, facePx, center)
        // The course: on the ring, from where the phone points round to the qibla (how far to turn).
        heading?.let {
            val gap = QiblaMath.signedDelta(face.qibla.toDouble(), it.toDouble()).toFloat()
            if (abs(gap) > 0.5f) {
                val r = outerPx - 7.dp.toPx()
                drawArc(
                    gold.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = gap,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(11.dp.toPx(), cap = StrokeCap.Butt),
                )
            }
        }
        rotate(turnDeg, center) {
            // The world round the user on the face: land a shade darker, Saudi Arabia in gold.
            mapPaths?.let { paths ->
                clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, facePx)) }) {
                    translate(center.x, center.y) {
                        drawPath(paths.land, DialLand)
                        drawPath(paths.borders, Color.White.copy(alpha = 0.10f), style = Stroke(0.7.dp.toPx()))
                        drawPath(paths.saudi, gold.copy(alpha = 0.45f))
                        drawPath(paths.saudi, gold, style = Stroke(1.2.dp.toPx()))
                    }
                }
            }
            // The scale round the ring's outer edge: every 2°, longer every 10°.
            for (deg in 0 until 360 step 2) {
                val long = deg % 10 == 0
                val a = Math.toRadians(deg.toDouble() - 90)
                val outer = outerPx - 1.5.dp.toPx()
                val inner = outer - (if (long) 9.dp else 5.dp).toPx()
                drawLine(
                    Color.White.copy(alpha = if (long) 0.95f else 0.6f),
                    Offset(center.x + outer * cos(a).toFloat(), center.y + outer * sin(a).toFloat()),
                    Offset(center.x + inner * cos(a).toFloat(), center.y + inner * sin(a).toFloat()),
                    strokeWidth = (if (long) 1.4.dp else 0.9.dp).toPx(),
                )
            }
            // The qibla across the face: gold from the user to Makkah, then dashed to the face's edge.
            val qa = Math.toRadians(face.qibla.toDouble() - 90)
            val makkahAt = (face.distanceKm / viewKm * facePx).toFloat().coerceAtMost(facePx)
            fun along(r: Float) = Offset(center.x + r * cos(qa).toFloat(), center.y + r * sin(qa).toFloat())
            drawLine(gold, center, along(makkahAt), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
            if (makkahAt < facePx) {
                drawLine(
                    gold.copy(alpha = 0.6f),
                    along(makkahAt),
                    along(facePx),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                )
            }
        }
        // The degrees every 10°, along the ring inside the scale, never upside down — but for 0, 90,
        // 180 and 270, where the four directions stand.
        for (deg in 0 until 360 step 10) {
            if (deg % 90 == 0) continue
            val layout = measurer.measure(uiDigits(deg), TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color.White))
            val p = at(deg.toFloat(), outerPx - 18.dp.toPx())
            val onScreen = ((deg + turnDeg) % 360 + 360) % 360
            rotate(if (onScreen > 90f && onScreen < 270f) onScreen + 180f else onScreen, p) {
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            }
        }
        // The four directions: a triangle each in place of its degrees (0, 90, 180, 270), from the
        // ring's inner edge pointing out to the scale, its letter inside (north red); the ones
        // between, as words just inside the face.
        val faceEdge = facePx - 13.dp.toPx()
        cardinals.forEachIndexed { i, label ->
            val az = i * 90f
            val a = Math.toRadians((az + turnDeg).toDouble() - 90)
            val base = ringInner + 1.dp.toPx()
            val tipR = outerPx - 9.dp.toPx()
            val half = 11.dp.toPx()
            val tip = Offset(center.x + tipR * cos(a).toFloat(), center.y + tipR * sin(a).toFloat())
            val side = a + Math.PI / 2
            val baseC = Offset(center.x + base * cos(a).toFloat(), center.y + base * sin(a).toFloat())
            val left = baseC + Offset((half * cos(side)).toFloat(), (half * sin(side)).toFloat())
            val right = baseC - Offset((half * cos(side)).toFloat(), (half * sin(side)).toFloat())
            drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }, if (i == 0) NorthRed else DialGrooveDeep)
            val layout = measurer.measure(label, TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White))
            val p = at(az, base + (tipR - base) * 0.34f)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
        }
        between?.forEachIndexed { i, label ->
            val layout = measurer.measure(label, TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f)))
            val p = at(45f + i * 90f, faceEdge)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
        }
        // Makkah on the map: a gold point with a halo, named.
        if (mapPaths != null) {
            val m = at(face.qibla, (face.distanceKm / viewKm * facePx).toFloat().coerceAtMost(facePx - 8.dp.toPx()))
            drawCircle(gold.copy(alpha = 0.35f), 11.dp.toPx(), m)
            drawCircle(gold, 6.dp.toPx(), m)
            drawCircle(DialGrooveDeep, 2.dp.toPx(), m)
            val label = measurer.measure(makkahLabel, TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White))
            drawText(label, topLeft = Offset(m.x - label.size.width / 2f, m.y + 12.dp.toPx()))
        }
        // The sun in the groove round the face, where it stands (outdoors).
        val groove = ringInner - groovePx / 2
        sunAzimuth?.let { az ->
            val p = at(az, groove)
            drawCircle(SunYellow.copy(alpha = 0.35f), 9.dp.toPx(), p)
            drawCircle(SunYellow, 5.5.dp.toPx(), p)
        }
        // The Kaaba in the groove round the face at the qibla — clear of the degrees, and of Makkah
        // on the map: on a white disc, gold once faced.
        val k = at(face.qibla, groove)
        drawCircle(DialGrooveDeep, 12.5.dp.toPx(), k)
        drawCircle(if (aligned) gold else Color.White, 11.dp.toPx(), k)
        drawKaaba(kaaba, k, 13.dp.toPx(), DialGrooveDeep)
        // How sure the heading is: a soft wedge on the face either side of the pointer.
        accuracy?.takeIf { it in 0.5f..90f }?.let { spread ->
            drawArc(
                Color.White.copy(alpha = 0.12f),
                startAngle = -90f - spread,
                sweepAngle = 2 * spread,
                useCenter = true,
                topLeft = Offset(center.x - facePx, center.y - facePx),
                size = Size(facePx * 2, facePx * 2),
            )
        }
        // The pointer: where the phone faces, fixed above the ring (gold when it faces the qibla),
        // and a fine line down the scale under it.
        val w = 9.dp.toPx()
        val top = center.y - outerPx
        drawPath(
            Path().apply {
                moveTo(center.x, top + 2.dp.toPx())
                lineTo(center.x - w, top - 12.dp.toPx())
                lineTo(center.x + w, top - 12.dp.toPx())
                close()
            },
            if (aligned) gold else Color.White,
        )
        drawLine(if (aligned) gold else Color.White, Offset(center.x, top), Offset(center.x, top + 12.dp.toPx()), strokeWidth = 2.dp.toPx())
        drawCircle(gold, 5.dp.toPx(), center)
        drawCircle(DialGrooveDeep, 2.dp.toPx(), center)
    }
}

/** The dial's greens, flat, after the app's own: the ring and face, the groove, the land. */
private val DialRing = Color(0xFF5B7D70)
private val DialFace = Color(0xFF5B7D70)
private val DialGroove = Color(0xFF45665A)
private val DialGrooveDeep = Color(0xFF2E4D41)
private val DialLand = Color(0xFF46685B)

/** The map reaches at least this far, and no farther than [MAP_MAX_KM] (km). */
private const val MAP_MIN_KM = 1_000.0
private const val MAP_MAX_KM = 13_000.0

/** How far past the Kaaba the map reaches (its distance times this). */
private const val MAP_ZOOM_OUT = 1.35

/** The map's paths, around (0, 0): the land, the borders, and Saudi Arabia. */
private class WorldPaths(val land: Path, val borders: Path, val saudi: Path)

/** Outlines this far round (near the far side of the Earth, where the map tears) are left out (km). */
private const val MAP_TEAR_KM = 17_000.0

/**
 * The [map] seen from ([latitude], [longitude]), as paths around (0, 0) — north up, [pxPerKm] —
 * on the azimuthal equidistant projection: every place at its true bearing and distance, so the
 * straight line to the Kaaba is the qibla. The land's coasts (closed) and the borders.
 */
private fun worldPaths(map: io.github.arcm111.dhikra.data.WorldMap, latitude: Double, longitude: Double, pxPerKm: Float): WorldPaths {
    // (Even-odd: a hole in the land, as an inland sea, stays open whichever way it winds.)
    val land = Path().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd }
    val borders = Path()
    val saudi = Path().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd }
    val xs = FloatArray(4096)
    val ys = FloatArray(4096)
    rings@ for (ring in map.rings) {
        val n = ring.latitudes.size
        val px = if (n <= xs.size) xs else FloatArray(n)
        val py = if (n <= ys.size) ys else FloatArray(n)
        for (i in 0 until n) {
            val p = QiblaMath.project(latitude, longitude, ring.latitudes[i].toDouble(), ring.longitudes[i].toDouble())
            if (p.distanceKm > MAP_TEAR_KM) continue@rings
            val b = Math.toRadians(p.bearing)
            val d = (p.distanceKm * pxPerKm).toFloat()
            px[i] = d * sin(b).toFloat()
            py[i] = -d * cos(b).toFloat()
        }
        val path = when {
            ring.land -> land
            ring.saudi -> saudi
            else -> borders
        }
        path.moveTo(px[0], py[0])
        for (i in 1 until n) path.lineTo(px[i], py[i])
        if (ring.land || ring.saudi) path.close()
    }
    return WorldPaths(land, borders, saudi)
}

/** The Kaaba icon, [size] square, centred on [center], in [tint]. */
private fun DrawScope.drawKaaba(painter: androidx.compose.ui.graphics.painter.Painter, center: Offset, size: Float, tint: Color) {
    translate(center.x - size / 2, center.y - size / 2) {
        with(painter) { draw(Size(size, size), colorFilter = ColorFilter.tint(tint)) }
    }
}

/**
 * The magnetic field: its strength measured and the Earth's expected here (µT), and a bar from 0 to
 * twice the expected with the measure on it — green while as expected, amber nearing the limit,
 * red past it (interference).
 */
@Composable
private fun FieldGauge(field: Float, expected: Float) {
    val off = abs(field - expected) / expected
    val tone = when {
        off > INTERFERENCE_SHARE -> Color(0xFFFFB4AB)
        off > NORMAL_SHARE -> MustardLight
        else -> Color(0xFF9EE0B6)
    }
    val percent = ((field - expected) / expected * 100).roundToInt()
    Column(Modifier.padding(top = 10.dp).width(260.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(
                R.string.qibla_field,
                uiDigits(field.roundToInt()),
                uiDigits(expected.roundToInt()),
                (if (percent > 0) "+" else if (percent < 0) "−" else "") + uiDigits(abs(percent)),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(6.dp))
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val w = size.width
            val y = size.height / 2
            val ltr = layoutDirection == LayoutDirection.Ltr
            // 0 … twice the expected, low to high in reading order.
            fun x(value: Float): Float = (value / (2 * expected)).coerceIn(0f, 1f).let { if (ltr) it * w else w - it * w }
            val track = 4.dp.toPx()
            drawLine(Color(0xFFFFB4AB).copy(alpha = 0.35f), Offset(0f, y), Offset(w, y), track, StrokeCap.Round)
            drawLine(MustardLight.copy(alpha = 0.45f), Offset(x(expected * (1 - INTERFERENCE_SHARE)), y), Offset(x(expected * (1 + INTERFERENCE_SHARE)), y), track)
            drawLine(Color(0xFF9EE0B6).copy(alpha = 0.6f), Offset(x(expected * (1 - NORMAL_SHARE)), y), Offset(x(expected * (1 + NORMAL_SHARE)), y), track)
            // The expected, a tick; the measure, a dot.
            drawLine(Color.White.copy(alpha = 0.7f), Offset(x(expected), 0f), Offset(x(expected), size.height), 1.5.dp.toPx())
            drawCircle(tone, 5.dp.toPx(), Offset(x(field), y))
            drawCircle(Color(0xFF14382A), 2.dp.toPx(), Offset(x(field), y))
        }
    }
}

/**
 * The sun as a guide, no compass needed: today's moment it stands toward the qibla ([toward]) and
 * when shadows point to it ([shadow]) (minutes of the city's day); while it is up, a calibration
 * of the compass by pointing the phone at it.
 */
@Composable
private fun SunGuide(
    toward: Int?,
    shadow: Int?,
    sunUp: Boolean,
    canCalibrate: Boolean,
    calibrated: Boolean,
    onCalibrate: () -> Unit,
    onReset: () -> Unit,
) {
    val soft = Color.White.copy(alpha = 0.75f)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.White.copy(alpha = 0.07f),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(10.dp)) { drawCircle(SunYellow) }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.qibla_sun_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            if (toward == null && shadow == null) {
                Text(stringResource(R.string.qibla_sun_none), style = MaterialTheme.typography.bodyMedium, color = soft)
            }
            toward?.let { Text(stringResource(R.string.qibla_sun_toward, formatClock(it)), style = MaterialTheme.typography.bodyMedium) }
            shadow?.let { Text(stringResource(R.string.qibla_sun_shadow, formatClock(it)), style = MaterialTheme.typography.bodyMedium) }
            if (canCalibrate) {
                Spacer(Modifier.height(4.dp))
                when {
                    !sunUp -> Text(stringResource(R.string.qibla_sun_low), style = MaterialTheme.typography.bodySmall, color = soft)
                    calibrated -> TextButton(onClick = onReset) { Text(stringResource(R.string.qibla_sun_reset), color = MustardLight) }
                    else -> {
                        Text(stringResource(R.string.qibla_sun_calibrate_hint), style = MaterialTheme.typography.bodySmall, color = soft)
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onCalibrate,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.qibla_sun_calibrate), color = Color.White) }
                    }
                }
            }
        }
    }
}
