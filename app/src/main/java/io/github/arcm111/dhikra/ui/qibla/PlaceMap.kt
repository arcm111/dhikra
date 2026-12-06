package io.github.arcm111.dhikra.ui.qibla

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.BuildingArea
import io.github.arcm111.dhikra.data.BuildingMap
import io.github.arcm111.dhikra.data.LatLon
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A place set on the map: its [name], where it is, and the way the phone's top points on saving
 * ([bearing], from true north) with the gyroscope's own azimuth then ([gyroAzimuth]) — so the
 * compass is aligned at once.
 */
data class PlaceSetup(val name: String, val position: LatLon, val bearing: Float, val gyroAzimuth: Float)

/**
 * Sets a place for the indoor qibla on a map — OpenStreetMap's building outlines, or Google's
 * satellite image: a pointer where the user is (their location, a postcode or address found, or
 * where they tap), and on it an arrow that turns with the phone, a long dotted line along its axis.
 * Pointing the phone's top along something seen on the map (the street, a side of the building),
 * the user turns the arrow (the strip below, or a degree at a time) until its line runs along it;
 * saving keeps the place and aligns the compass. [place] given: only aligning it again, from its
 * spot. The arrow starts at [guessHeading] (the magnetic compass's, when known).
 */
@Composable
fun PlaceMapDialog(
    place: QiblaPlace?,
    countryCode: String?,
    cityCenter: LatLon,
    gyro: GyroReading?,
    guessHeading: Float?,
    onDismiss: () -> Unit,
    onSave: (PlaceSetup) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleKey = remember { hasMapsKey(context) }
    var google by remember { mutableStateOf(googleKey) }
    var query by remember { mutableStateOf("") }
    val start = place?.let { p -> p.latitude?.let { lat -> p.longitude?.let { LatLon(lat, it) } } }
    // Where the user is on the map (the pointer), and the buildings round it (outlines).
    var pointer by remember { mutableStateOf(start ?: cityCenter) }
    var area by remember { mutableStateOf<BuildingArea?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf(place?.name.orEmpty()) }
    // The arrow: the gyroscope's azimuth turned by [offset] — set from the guess, then by the user.
    var offset by remember { mutableStateOf<Float?>(null) }
    // (The compass's first reading may come a moment after the gyroscope's: it is waited for, briefly.)
    val latestGyro by androidx.compose.runtime.rememberUpdatedState(gyro)
    val latestGuess by androidx.compose.runtime.rememberUpdatedState(guessHeading)
    LaunchedEffect(Unit) {
        var waited = 0
        while (offset == null) {
            val g = latestGyro
            val guess = latestGuess
            if (g != null && (guess != null || waited >= 2_000)) offset = (guess ?: place?.bearing ?: 0f) - g.azimuth
            kotlinx.coroutines.delay(100)
            waited += 100
        }
    }
    val arrow = gyro?.let { g -> offset?.let { ((g.azimuth + it) % 360f + 360f) % 360f } }
    val noInternet = stringResource(R.string.wall_error_internet)
    val notFound = stringResource(R.string.wall_error_not_found)
    val noOutlines = stringResource(R.string.wall_error_no_buildings)
    val busyServers = stringResource(R.string.wall_error_busy)

    /** The buildings round [at] (OpenStreetMap), the pointer put there. */
    fun load(at: LatLon, movePointer: Boolean = true) {
        if (movePointer) pointer = at
        if (google) return
        busy = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { BuildingMap.around(at) } }
            busy = false
            result.onSuccess { area = it; if (it.buildings.isEmpty()) error = noOutlines }
                .onFailure { error = if (it is BuildingMap.BusyException) busyServers else noInternet }
        }
    }
    // Outlines shown: those round the pointer (fetched again when the switch comes to them).
    LaunchedEffect(google) {
        if (!google && area == null && (start != null || query.isNotBlank())) load(pointer, movePointer = false)
    }

    fun search() {
        if (query.isBlank()) return
        busy = true
        error = null
        scope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { BuildingMap.locate(query, countryCode) } }
            busy = false
            found.onSuccess { at -> if (at == null) error = notFound else load(at) }.onFailure { error = noInternet }
        }
    }

    val locate = rememberCurrentLocation(onLocated = { load(it) }, onBusy = { busy = it }, onError = { error = it })

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (place == null) R.string.place_title_new else R.string.place_title_align),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.cancel)) }
                }
                SourceSwitch(google, googleKey, onChange = { google = it })
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.wall_search_hint)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { search() }),
                        trailingIcon = { IconButton(onClick = { search() }) { Icon(Icons.Filled.Search, stringResource(R.string.wall_search)) } },
                        colors = dhikraFieldColors(),
                        shape = FieldShape,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = locate) { Icon(Icons.Outlined.LocationOn, stringResource(R.string.wall_my_location), tint = MaterialTheme.colorScheme.primary) }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        google && googleKey -> SatellitePlaceMap(pointer, arrow, onMove = { pointer = it })
                        google -> Message(stringResource(R.string.wall_google_no_key))
                        area != null -> OutlinePlaceMap(area!!, pointer, arrow, onMove = { pointer = it })
                        else -> Message(stringResource(R.string.wall_start_hint))
                    }
                    if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    error?.let { e ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                        ) { Text(e, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp)) }
                    }
                }
                // How: point the phone along what the dotted line should follow; turn the arrow; save.
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.place_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RotateStrip(arrow, enabled = arrow != null, onTurn = { by -> offset = (offset ?: 0f) + by })
                    if (place == null) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.qibla_place_name)) },
                            colors = dhikraFieldColors(),
                            shape = FieldShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Button(
                        onClick = {
                            val g = gyro ?: return@Button
                            val a = arrow ?: return@Button
                            onSave(PlaceSetup(name.trim(), pointer, a, g.azimuth))
                        },
                        enabled = arrow != null && (place != null || name.isNotBlank()),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(if (place == null) R.string.place_save else R.string.place_save_align)) }
                }
            }
        }
    }
}

/**
 * Turning the arrow by hand: dragged along (a degree every few millimetres), or a degree at a time;
 * the arrow's bearing shown in the middle.
 */
@Composable
private fun RotateStrip(bearing: Float?, enabled: Boolean, onTurn: (Float) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Anticlockwise and clockwise, by a degree (the buttons in the reading direction's order).
        OutlinedButton(onClick = { onTurn(if (rtl) 1f else -1f) }, enabled = enabled) { Text(if (rtl) "↻ ١°" else "↺ 1°") }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .weight(1f)
                .height(44.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(scheme.primary.copy(alpha = 0.08f))
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures { change, dx ->
                        change.consume()
                        onTurn(dx / 6.dp.toPx())
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 6.dp.toPx()
                var x = (size.width / 2f) % step
                while (x < size.width) {
                    drawLine(scheme.primary.copy(alpha = 0.25f), Offset(x, size.height * 0.3f), Offset(x, size.height * 0.7f), 1.dp.toPx())
                    x += step
                }
            }
            Text(
                bearing?.let { "⇆  " + uiDigits(it.roundToInt()) + "°" } ?: "…",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.primary,
                modifier = Modifier.background(scheme.background.copy(alpha = 0.85f), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { onTurn(if (rtl) -1f else 1f) }, enabled = enabled) { Text(if (rtl) "↺ ١°" else "↻ 1°") }
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** OpenStreetMap's building outlines or Google's satellite image (that one only with a key). */
@Composable
private fun SourceSwitch(google: Boolean, googleAvailable: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(CircleShape).background(scheme.primary.copy(alpha = 0.08f)).padding(3.dp).selectableGroup(),
    ) {
        listOf(false to R.string.wall_source_osm, true to R.string.wall_source_google).forEach { (value, label) ->
            val on = value == google
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) scheme.primary else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onChange(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        on -> scheme.onPrimary
                        value && !googleAvailable -> scheme.onSurfaceVariant.copy(alpha = 0.6f)
                        else -> scheme.primary
                    },
                )
            }
        }
    }
}

/**
 * The buildings and streets round the place found, north up, to pan and pinch; a tap moves the
 * pointer there. On the pointer, the arrow (the way the phone points) and its long dotted line.
 */
@Composable
private fun OutlinePlaceMap(area: BuildingArea, pointer: LatLon, arrow: Float?, onMove: (LatLon) -> Unit) {
    val measurer = rememberTextMeasurer()
    val credit = stringResource(R.string.wall_osm_credit)
    // Metres from the area's centre: east (x) and south (y).
    val lat0 = area.center.latitude
    val metresPerLon = 111_320.0 * cos(Math.toRadians(lat0))
    fun x(p: LatLon) = ((p.longitude - area.center.longitude) * metresPerLon).toFloat()
    fun y(p: LatLon) = (-(p.latitude - lat0) * 110_540.0).toFloat()
    var scale by remember(area) { mutableFloatStateOf(0f) }
    var pan by remember(area) { mutableStateOf(Offset.Zero) }
    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color(0xFFF3F1EA))
            .pointerInput(area) {
                detectTransformGestures { _, panChange, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.3f, 40f)
                    pan += panChange
                }
            }
            .pointerInput(area, scale, pan) {
                detectTapGestures { tap ->
                    // The pointer to where the map was tapped.
                    val d = tap - (Offset(size.width / 2f, size.height / 2f) + pan)
                    onMove(LatLon(lat0 - d.y / scale / 110_540.0, area.center.longitude + d.x / scale / metresPerLon))
                }
            },
    ) {
        if (scale == 0f) scale = size.minDimension / 2f / (BuildingMap.BUILDINGS_RADIUS_M * 0.8f)
        val c = Offset(size.width / 2f, size.height / 2f) + pan
        fun at(p: LatLon) = c + Offset(x(p) * scale, y(p) * scale)
        area.streets.forEach { street ->
            val path = Path().apply { street.points.forEachIndexed { i, p -> at(p).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } } }
            drawPath(path, Color.White, style = Stroke((7.dp.toPx() * (scale / 2f).coerceIn(0.6f, 2f)), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawPath(path, Color(0xFFD6D2C4), style = Stroke(1.dp.toPx()))
        }
        area.buildings.forEach { outline ->
            val path = Path().apply {
                outline.forEachIndexed { i, p -> at(p).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
                close()
            }
            drawPath(path, Color(0xFFD9CFC1))
            drawPath(path, Color(0xFF9C8F7D), style = Stroke(1.dp.toPx()))
        }
        area.streets.forEach { street ->
            val (a, b) = street.points.zipWithNext().maxByOrNull { (p, q) -> hypot(x(p) - x(q), y(p) - y(q)) } ?: return@forEach
            val pa = at(a)
            val pb = at(b)
            if (hypot(pa.x - pb.x, pa.y - pb.y) < 60.dp.toPx()) return@forEach
            val label = measurer.measure(street.name, TextStyle(fontSize = 11.sp, color = Color(0xFF5B5446), fontWeight = FontWeight.Medium))
            val mid = Offset((pa.x + pb.x) / 2, (pa.y + pb.y) / 2)
            var angle = Math.toDegrees(atan2((pb.y - pa.y).toDouble(), (pb.x - pa.x).toDouble())).toFloat()
            if (angle > 90f) angle -= 180f
            if (angle < -90f) angle += 180f
            rotate(angle, mid) { drawText(label, topLeft = Offset(mid.x - label.size.width / 2f, mid.y - label.size.height / 2f)) }
        }
        drawPointer(at(pointer), arrow, hypot(size.width, size.height))
        val n = measurer.measure("N ↑", TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC0392B)))
        drawText(n, topLeft = Offset(12.dp.toPx(), 10.dp.toPx()))
        val creditLayout = measurer.measure(credit, TextStyle(fontSize = 10.sp, color = Color(0xFF5B5446)))
        drawRect(
            Color.White.copy(alpha = 0.8f),
            Offset(size.width - creditLayout.size.width - 12.dp.toPx(), size.height - creditLayout.size.height - 6.dp.toPx()),
            androidx.compose.ui.geometry.Size(creditLayout.size.width + 8.dp.toPx(), creditLayout.size.height + 4.dp.toPx()),
        )
        drawText(creditLayout, topLeft = Offset(size.width - creditLayout.size.width - 8.dp.toPx(), size.height - creditLayout.size.height - 4.dp.toPx()))
    }
}

/**
 * The user on the map at [p]: a dot, and — the way the phone points ([bearing], north up) — a
 * long dotted line through it, both ways, and an arrow on it.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPointer(p: Offset, bearing: Float?, reach: Float) {
    val dark = Color(0xFF14382A)
    bearing?.let { b ->
        val a = Math.toRadians(b.toDouble() - 90)
        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
        val dots = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()))
        drawLine(dark.copy(alpha = 0.55f), p - dir * reach, p + dir * reach, strokeWidth = 4.dp.toPx(), pathEffect = dots)
        drawLine(MustardLight, p - dir * reach, p + dir * reach, strokeWidth = 2.dp.toPx(), pathEffect = dots)
        // The arrow: ahead of the dot, the way the phone's top points.
        val len = 30.dp.toPx()
        val tip = p + dir * len
        val back = p + dir * (len * 0.25f)
        val side = Offset(-dir.y, dir.x) * 11.dp.toPx()
        val arrow = Path().apply { moveTo(tip.x, tip.y); lineTo(back.x + side.x, back.y + side.y); lineTo(back.x - side.x, back.y - side.y); close() }
        drawPath(arrow, MustardLight)
        drawPath(arrow, dark, style = Stroke(2.dp.toPx()))
    }
    drawCircle(Color.White, 9.dp.toPx(), p)
    drawCircle(dark, 6.dp.toPx(), p)
}

/**
 * Google's satellite image round [pointer], north up; a tap moves the pointer. On it the arrow
 * (the way the phone points) and a long dotted line along its axis, both ways.
 */
@Composable
private fun SatellitePlaceMap(pointer: LatLon, arrow: Float?, onMove: (LatLon) -> Unit) {
    val camera = com.google.maps.android.compose.rememberCameraPositionState {
        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(
            com.google.android.gms.maps.model.LatLng(pointer.latitude, pointer.longitude),
            19f,
        )
    }
    // The camera follows a pointer found (searched, located), not one tapped (already in view).
    var followed by remember { mutableStateOf(pointer) }
    var tapped by remember { mutableStateOf<LatLon?>(null) }
    LaunchedEffect(pointer) {
        if (pointer != tapped && pointer != followed) {
            camera.position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(
                com.google.android.gms.maps.model.LatLng(pointer.latitude, pointer.longitude),
                19f,
            )
        }
        followed = pointer
    }
    fun gms(p: LatLon) = com.google.android.gms.maps.model.LatLng(p.latitude, p.longitude)
    // A few hundred metres each way: past the screen at any useful zoom.
    val reachM = 400.0
    com.google.maps.android.compose.GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = camera,
        properties = com.google.maps.android.compose.MapProperties(mapType = com.google.maps.android.compose.MapType.SATELLITE),
        uiSettings = com.google.maps.android.compose.MapUiSettings(
            rotationGesturesEnabled = false,
            tiltGesturesEnabled = false,
            compassEnabled = false,
            mapToolbarEnabled = false,
            zoomControlsEnabled = false,
        ),
        onMapClick = { at ->
            val p = LatLon(at.latitude, at.longitude)
            tapped = p
            onMove(p)
        },
    ) {
        arrow?.let { b ->
            val ahead = BuildingMap.destination(pointer, b.toDouble(), reachM)
            val behind = BuildingMap.destination(pointer, b.toDouble() + 180.0, reachM)
            val dots = listOf(com.google.android.gms.maps.model.Dash(28f), com.google.android.gms.maps.model.Gap(18f))
            com.google.maps.android.compose.Polyline(points = listOf(gms(behind), gms(ahead)), color = Color(0xFF14382A), width = 14f, pattern = dots)
            com.google.maps.android.compose.Polyline(points = listOf(gms(behind), gms(ahead)), color = MustardLight, width = 7f, pattern = dots)
            // The arrow: from the dot a few metres ahead, gold on a dark edge.
            val tip = BuildingMap.destination(pointer, b.toDouble(), 6.0)
            com.google.maps.android.compose.Polyline(points = listOf(gms(pointer), gms(tip)), color = Color(0xFF14382A), width = 26f)
            com.google.maps.android.compose.Polyline(points = listOf(gms(pointer), gms(tip)), color = MustardLight, width = 16f)
            com.google.maps.android.compose.Circle(center = gms(tip), radius = 1.2, fillColor = MustardLight, strokeColor = Color(0xFF14382A), strokeWidth = 5f)
        }
        com.google.maps.android.compose.Circle(center = gms(pointer), radius = 1.6, fillColor = Color(0xFF14382A), strokeColor = Color.White, strokeWidth = 6f)
    }
}

/** True when a Google Maps key came with the build. */
internal fun hasMapsKey(context: Context): Boolean = runCatching {
    val info = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
    !info.metaData?.getString("com.google.android.geo.API_KEY").isNullOrBlank()
}.getOrDefault(false)

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** True while the app may read where the phone is. */
fun hasLocationPermission(context: Context): Boolean =
    LOCATION_PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

/**
 * "Where am I", asking only when needed: why first (once), the system's own request, and — refused
 * for good, or the phone's location off — the way to its settings. [onLocated] gets the position.
 */
@Composable
internal fun rememberCurrentLocation(onLocated: (LatLon) -> Unit, onBusy: (Boolean) -> Unit, onError: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var explain by remember { mutableStateOf(false) }
    var toSettings by remember { mutableStateOf(false) }
    var locationOff by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.wall_error_location)

    fun fetch() {
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager != null && !androidx.core.location.LocationManagerCompat.isLocationEnabled(manager)) {
            locationOff = true
            return
        }
        onBusy(true)
        scope.launch {
            val at = currentLocation(context)
            onBusy(false)
            if (at != null) onLocated(at) else onError(failed)
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) {
            fetch()
        } else {
            // Refused for good (no more asking): only the settings can allow it now.
            val activity = context.findActivity()
            if (activity != null && LOCATION_PERMISSIONS.none { activity.shouldShowRequestPermissionRationale(it) }) toSettings = true
        }
    }

    if (explain) {
        AlertDialog(
            onDismissRequest = { explain = false },
            icon = { Icon(Icons.Outlined.LocationOn, null) },
            title = { Text(stringResource(R.string.wall_location_why_title)) },
            text = { Text(stringResource(R.string.wall_location_why)) },
            confirmButton = { TextButton(onClick = { explain = false; launcher.launch(LOCATION_PERMISSIONS) }) { Text(stringResource(R.string.wall_location_allow)) } },
            dismissButton = { TextButton(onClick = { explain = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (toSettings) {
        AlertDialog(
            onDismissRequest = { toSettings = false },
            title = { Text(stringResource(R.string.wall_location_why_title)) },
            text = { Text(stringResource(R.string.wall_location_settings)) },
            confirmButton = {
                TextButton(onClick = {
                    toSettings = false
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                }) { Text(stringResource(R.string.wall_open_settings)) }
            },
            dismissButton = { TextButton(onClick = { toSettings = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (locationOff) {
        AlertDialog(
            onDismissRequest = { locationOff = false },
            title = { Text(stringResource(R.string.wall_location_off_title)) },
            text = { Text(stringResource(R.string.wall_location_off)) },
            confirmButton = {
                TextButton(onClick = {
                    locationOff = false
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }) { Text(stringResource(R.string.wall_open_settings)) }
            },
            dismissButton = { TextButton(onClick = { locationOff = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    return {
        if (hasLocationPermission(context)) fetch() else explain = true
    }
}

/** Where the phone is now: Google's fused location where there, else the phone's own; null if unknown. */
@android.annotation.SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): LatLon? = withContext(Dispatchers.IO) {
    if (!hasLocationPermission(context)) return@withContext null
    runCatching {
        val client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
        val task = client.getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, null)
        com.google.android.gms.tasks.Tasks.await(task, 20, java.util.concurrent.TimeUnit.SECONDS)
    }.getOrNull()?.let { return@withContext LatLon(it.latitude, it.longitude) }
    val manager = context.getSystemService(LocationManager::class.java) ?: return@withContext null
    listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
        ?.let { LatLon(it.latitude, it.longitude) }
}

/**
 * Taking back the location permission once places are set: from Android 13, the app lets it go
 * itself (when it next closes — offered at once); before, the way to the app's settings.
 */
@Composable
fun RemoveLocationPermission() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    // Looked at again on coming back (from the permission's request, or the settings).
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) granted = hasLocationPermission(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var confirm by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    if (!granted && !done) return
    if (done) {
        Text(stringResource(R.string.wall_permission_removed), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        return
    }
    TextButton(onClick = { confirm = true }) {
        Text(stringResource(R.string.wall_remove_permission), color = Color.White.copy(alpha = 0.85f))
    }
    if (confirm) {
        val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.wall_remove_permission)) },
            text = { Text(stringResource(if (modern) R.string.wall_remove_permission_modern else R.string.wall_remove_permission_old)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    if (modern) {
                        // Let go when the app closes: closed now, so it is gone at once.
                        context.revokeSelfPermissionsOnKill(LOCATION_PERMISSIONS.toList())
                        done = true
                        granted = false
                        context.findActivity()?.finishAndRemoveTask()
                        android.os.Process.killProcess(android.os.Process.myPid())
                    } else {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                    }
                }) { Text(stringResource(if (modern) R.string.wall_remove_now else R.string.wall_open_settings)) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
