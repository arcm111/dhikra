package io.github.arcm111.dhikra.ui.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import kotlin.math.pow
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.BuildingMap
import io.github.arcm111.dhikra.data.LatLon
import io.github.arcm111.dhikra.ui.components.FieldShape
import io.github.arcm111.dhikra.ui.components.dhikraFieldColors
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How close the map is, at the user's location: the street and the buildings round it. */
private const val ALIGN_ZOOM = 18f

/** How far it zooms out (the roads are fetched far enough for it) and in. */
private const val MIN_ZOOM = 16f
private const val MAX_ZOOM = 20f

/**
 * Aligning the indoor compass on a map instead of its dial: Google's ordinary map round [home]
 * (where the user set themselves), in the dial's circle, tinted in the dial's greens and a little
 * see-through, turning with the phone — [heading] is where the phone's top points (the gyroscope's
 * heading with a first guess, the magnetic compass's), so the map's north is at -[heading] on the
 * screen. In the middle, the arrow: the way the phone points. Should the map not lie as the streets
 * round the user do, a finger dragged round the dial turns it ([onTurn], degrees) — two fingers
 * turn it too, and pinch to zoom in or out (as do the faint + and − at its edge); the caller's
 * «Done» keeps the heading.
 */
@Composable
internal fun MapAlignFace(home: LatLon, heading: Float?, size: Dp, onTurn: (Float) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val measurer = rememberTextMeasurer()
    val north = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) "ش" else "N"
    val turn = -(heading ?: 0f)
    val latestTurn by androidx.compose.runtime.rememberUpdatedState(onTurn)
    // How close the map is: [zoom] the map drawn (Google's), [pinch] the scale on it while two
    // fingers pinch — made the map's own zoom when they let go.
    var zoom by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableFloatStateOf(ALIGN_ZOOM) }
    var pinch by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    fun settle() {
        zoom = (zoom + kotlin.math.log2(pinch)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        pinch = 1f
    }
    Box(
        modifier
            .size(size)
            .pointerInput(Unit) {
                // One finger dragged round the middle turns the map with it; two turn it too, and
                // pinch it in or out.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    var pinched = false
                    do {
                        val event = awaitPointerEvent()
                        val down = event.changes.count { it.pressed }
                        if (down >= 2) {
                            pinched = true
                            val visible = zoom + kotlin.math.log2(pinch * event.calculateZoom())
                            pinch = 2f.pow(visible.coerceIn(MIN_ZOOM, MAX_ZOOM) - zoom)
                            latestTurn(-event.calculateRotation())
                        } else if (down == 1 && !pinched) {
                            val change = event.changes.first { it.pressed }
                            val now = change.position - c
                            val before = change.previousPosition - c
                            if (now.getDistance() >= 24.dp.toPx() && before.getDistance() >= 24.dp.toPx()) {
                                var delta = Math.toDegrees(
                                    kotlin.math.atan2(now.y.toDouble(), now.x.toDouble()) - kotlin.math.atan2(before.y.toDouble(), before.x.toDouble()),
                                ).toFloat()
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                // The map's north follows the finger: the heading the other way.
                                latestTurn(-delta)
                            }
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } while (event.changes.any { it.pressed })
                    if (pinched) settle()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val mapSize = size - 28.dp
        val mapsKey = remember { hasMapsKey(context) }
        // The roads round the user (OpenStreetMap), drawn with an edge over Google's own; without
        // them (offline, servers busy) Google's alone.
        val streets by androidx.compose.runtime.produceState(if (mapsKey) StreetCache.loaded(home) else null, home) {
            if (value == null && mapsKey) value = StreetCache.load(context, home).await()
        }
        if (mapsKey) {
            val camera = rememberCameraPositionState(key = "${home.latitude},${home.longitude}") {
                position = CameraPosition.fromLatLngZoom(LatLng(home.latitude, home.longitude), zoom)
            }
            LaunchedEffect(zoom) {
                camera.position = CameraPosition.fromLatLngZoom(LatLng(home.latitude, home.longitude), zoom)
            }
            // The map and the streets on it, each a layer drawn larger than the circle so that,
            // turned, it still fills it; turned, tinted and see-through alike.
            val layer = Modifier
                .requiredSize(mapSize * 1.42f)
                .graphicsLayer {
                    rotationZ = turn
                    scaleX = pinch
                    scaleY = pinch
                    alpha = MAP_ALPHA
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        renderEffect = android.graphics.RenderEffect
                            .createColorFilterEffect(android.graphics.ColorMatrixColorFilter(GreenTone))
                            .asComposeRenderEffect()
                    }
                }
            // Lite mode: the map as a still picture (nothing to move by hand).
            Box(Modifier.size(mapSize).clip(CircleShape).background(MapUnder), contentAlignment = Alignment.Center) {
                Box(layer) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = camera,
                        googleMapOptionsFactory = { GoogleMapOptions().liteMode(true).mapToolbarEnabled(false) },
                        properties = MapProperties(mapType = MapType.NORMAL, mapStyleOptions = OutlineStyle),
                        uiSettings = MapUiSettings(
                            compassEnabled = false,
                            mapToolbarEnabled = false,
                            zoomControlsEnabled = false,
                            scrollGesturesEnabled = false,
                            zoomGesturesEnabled = false,
                            rotationGesturesEnabled = false,
                            tiltGesturesEnabled = false,
                        ),
                    )
                }
            }
        } else {
            Box(Modifier.size(mapSize).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.wall_google_no_key), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(32.dp))
            }
        }
        // The rim with north marked on it (red, as on the dial), turning with the map; the arrow.
        Canvas(Modifier.size(size)) {
            val center = Offset(this.size.width / 2, this.size.height / 2)
            val rim = mapSize.toPx() / 2
            // The streets, each twice — a wide dark line under a narrower light one: its edges —
            // in the circle, turned with the map, in the dial's greens. (Drawn here, over the map:
            // the map's own view would cover them.)
            streets?.let { list ->
                // Google draws roads narrower as it zooms out, wider as it zooms in (more slowly
                // than the map itself): the same here; and all of it scaled while pinching.
                val widthScale = 2f.pow((zoom - ALIGN_ZOOM) * 0.7f) * pinch
                val edgePx = ROAD_EDGE_DP.dp.toPx() * widthScale.coerceAtMost(1.4f)
                // Each road with its width; the wider drawn first (a lane joining a street meets it).
                val paths = list.sortedByDescending { roadDp(it.kind) }.map { street ->
                    roadDp(street.kind).dp.toPx() * widthScale to Path().apply {
                        street.points.forEachIndexed { k, p ->
                            val at = center + mercatorOffset(home, p, density, zoom) * pinch
                            if (k == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
                        }
                    }
                }
                val round = androidx.compose.ui.graphics.StrokeCap.Round
                val join = androidx.compose.ui.graphics.StrokeJoin.Round
                clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, rim)) }) {
                    rotate(turn, center) {
                        paths.forEach { (width, path) -> drawPath(path, StreetEdge, alpha = MAP_ALPHA, style = Stroke(width, cap = round, join = join)) }
                        paths.forEach { (width, path) -> drawPath(path, StreetFill, alpha = MAP_ALPHA, style = Stroke(width - 2 * edgePx, cap = round, join = join)) }
                    }
                }
            }
            drawCircle(Color.White.copy(alpha = 0.85f), rim, center, style = Stroke(3.dp.toPx()))
            rotate(turn, center) {
                val top = center.y - rim
                val half = 10.dp.toPx()
                drawPath(
                    Path().apply {
                        moveTo(center.x, top - 12.dp.toPx())
                        lineTo(center.x - half, top + 6.dp.toPx())
                        lineTo(center.x + half, top + 6.dp.toPx())
                        close()
                    },
                    NorthMark,
                )
                val label = measurer.measure(north, TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White))
                drawText(label, topLeft = Offset(center.x - label.size.width / 2f, top - 2.dp.toPx() - label.size.height / 2f))
            }
            // The phone's axis across the whole circle, both ways — to lay along a street or a wall.
            val axisTop = Offset(center.x, center.y - rim)
            val axisBottom = Offset(center.x, center.y + rim)
            drawLine(ArrowEdge.copy(alpha = 0.7f), axisTop, axisBottom, strokeWidth = 3.5.dp.toPx())
            drawLine(MustardLight.copy(alpha = 0.9f), axisTop, axisBottom, strokeWidth = 1.5.dp.toPx())
            // The arrow: where the phone points (always up), gold on a dark edge, from the user's spot.
            val tip = Offset(center.x, center.y - 19.dp.toPx())
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(center.x - 9.5.dp.toPx(), center.y + 10.dp.toPx())
                lineTo(center.x, center.y + 4.dp.toPx())
                lineTo(center.x + 9.5.dp.toPx(), center.y + 10.dp.toPx())
                close()
            }
            drawCircle(ArrowEdge.copy(alpha = 0.25f), 22.dp.toPx(), center)
            drawPath(arrow, ArrowEdge, style = Stroke(4.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawPath(arrow, MustardLight)
        }
        // Zooming, quietly offered: a faint + and − in the corner below the map (pinching does it too).
        if (mapsKey) {
            Column(
                Modifier.align(Alignment.BottomEnd),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            ) {
                ZoomButton("+", stringResource(R.string.indoor_zoom_in), enabled = zoom < MAX_ZOOM) { zoom = (zoom + 1f).coerceAtMost(MAX_ZOOM) }
                ZoomButton("−", stringResource(R.string.indoor_zoom_out), enabled = zoom > MIN_ZOOM) { zoom = (zoom - 1f).coerceAtLeast(MIN_ZOOM) }
            }
        }
    }
}

/**
 * The map drawn as outlines, for lining it up with what is round the user: buildings as their edges,
 * light (filled as the ground, so see-through), on a plain ground as dark as the dial's face; places'
 * icons and transit left out, street names kept, light. In greys: the green tint colours it. Google's styling draws no edge on
 * streets, so the roads with edges are drawn on it (OpenStreetMap's), Google's own left under them
 * so that none is missing where OpenStreetMap has no road.
 */
private fun outlineStyle() = com.google.android.gms.maps.model.MapStyleOptions(
    """
    [
      {"elementType": "geometry", "stylers": [{"color": "#b3b3b3"}]},
      {"featureType": "landscape.man_made", "elementType": "geometry.fill", "stylers": [{"color": "#b3b3b3"}]},
      {"featureType": "landscape.man_made", "elementType": "geometry.stroke", "stylers": [{"color": "#e8e8e8"}, {"weight": 2.2}]},
      {"featureType": "poi", "elementType": "labels", "stylers": [{"visibility": "off"}]},
      {"featureType": "poi.park", "elementType": "geometry", "stylers": [{"color": "#a8a8a8"}]},
      {"featureType": "transit", "stylers": [{"visibility": "off"}]},
      {"featureType": "road", "elementType": "geometry.fill", "stylers": [{"color": "#c2c2c2"}]},
      {"featureType": "road", "elementType": "labels.icon", "stylers": [{"visibility": "off"}]},
      {"featureType": "road", "elementType": "labels.text.fill", "stylers": [{"color": "#f4f4f4"}]},
      {"featureType": "road", "elementType": "labels.text.stroke", "stylers": [{"color": "#7a7a7a"}, {"weight": 3}]},
      {"featureType": "water", "elementType": "geometry", "stylers": [{"color": "#9f9f9f"}]}
    ]
    """.trimIndent(),
)

private val OutlineStyle = outlineStyle()

/**
 * A street's width on the map, as Google draws its kind at [ALIGN_ZOOM] (its own width on the
 * screen, not the road's), edges included (dp): main roads widest, service roads and the like
 * narrowest. An edge this thick each side. Light edges, the fill Google's road.
 */
private fun roadDp(kind: String): Float = when (kind.removeSuffix("_link")) {
    "motorway", "trunk", "primary", "secondary", "tertiary" -> 13f
    "service", "pedestrian" -> 7f
    else -> 10f
}
private const val ROAD_EDGE_DP = 1.8f
private val StreetEdge = Color(0xFFD6E3DC)
private val StreetFill = Color(0xFF71837B)

/**
 * Where [point] is on the map centred on [center] at [ALIGN_ZOOM], from its middle (px): Google's own
 * projection (Web Mercator, 256 dp the world at zoom 0), so the streets drawn lie on its map.
 */
private fun mercatorOffset(center: LatLon, point: LatLon, density: Float, zoom: Float = ALIGN_ZOOM): Offset {
    val world = 256.0 * Math.pow(2.0, zoom.toDouble()) * density
    fun y(lat: Double) = kotlin.math.ln(kotlin.math.tan(Math.PI / 4 + Math.toRadians(lat) / 2))
    val dx = (point.longitude - center.longitude) / 360.0 * world
    val dy = (y(center.latitude) - y(point.latitude)) / (2 * Math.PI) * world
    return Offset(dx.toFloat(), dy.toFloat())
}

/**
 * The roads round the user's location: kept on the phone (one place, the last asked), so the map
 * has them at once and offline; else fetched once (OpenStreetMap) — the fetch going on, and kept,
 * even if the map is closed meanwhile. Null when they cannot be had now (asked again next time).
 */
private object StreetCache {
    private const val FILE = "indoor_roads_v2.json"
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val loads = java.util.concurrent.ConcurrentHashMap<LatLon, kotlinx.coroutines.Deferred<List<io.github.arcm111.dhikra.data.Street>?>>()

    /** Already here (fetched or read), without waiting. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun loaded(at: LatLon): List<io.github.arcm111.dhikra.data.Street>? =
        loads[at]?.takeIf { it.isCompleted && !it.isCancelled }?.getCompleted()

    fun load(context: android.content.Context, at: LatLon): kotlinx.coroutines.Deferred<List<io.github.arcm111.dhikra.data.Street>?> {
        val app = context.applicationContext
        return loads.getOrPut(at) {
            scope.async {
                val streets = read(app, at)
                    ?: runCatching { BuildingMap.roadsAround(at) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { write(app, at, it) }
                if (streets == null) loads.remove(at)
                streets
            }
        }
    }

    private fun read(context: android.content.Context, at: LatLon): List<io.github.arcm111.dhikra.data.Street>? = runCatching {
        val file = java.io.File(context.filesDir, FILE)
        if (!file.exists()) return null
        val o = org.json.JSONObject(file.readText())
        if (o.getDouble("lat") != at.latitude || o.getDouble("lon") != at.longitude) return null
        val array = o.getJSONArray("streets")
        List(array.length()) { i ->
            val s = array.getJSONObject(i)
            val points = s.getJSONArray("points")
            io.github.arcm111.dhikra.data.Street(
                s.getString("name"),
                List(points.length()) { k -> points.getJSONArray(k).let { LatLon(it.getDouble(0), it.getDouble(1)) } },
                s.optString("kind"),
            )
        }.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun write(context: android.content.Context, at: LatLon, streets: List<io.github.arcm111.dhikra.data.Street>) {
        runCatching {
            val array = org.json.JSONArray()
            streets.forEach { s ->
                val points = org.json.JSONArray()
                s.points.forEach { p -> points.put(org.json.JSONArray().put(p.latitude).put(p.longitude)) }
                array.put(org.json.JSONObject().put("name", s.name).put("points", points).put("kind", s.kind))
            }
            val o = org.json.JSONObject().put("lat", at.latitude).put("lon", at.longitude).put("streets", array)
            java.io.File(context.filesDir, FILE).writeText(o.toString())
        }
    }
}

/** A small round zoom button, faint until wanted. */
@Composable
private fun ZoomButton(sign: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.16f else 0.06f))
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, color = Color.White.copy(alpha = if (enabled) 0.85f else 0.3f), fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}

/** The map's ground, under its see-through tint: the dial's own green. */
private val MapUnder = Color(0xFF2E4D41)
private val NorthMark = Color(0xFFD94A3D)
private val ArrowEdge = Color(0xFF14382A)

/** How much of the map shows over its ground. */
private const val MAP_ALPHA = 0.85f

/**
 * The map in the dial's greens, one tone: its lightness (stretched over the style's greys, 0.55 to 1)
 * from a deep green to a pale green-white — the ground coming out as the dial's face.
 */
private val GreenTone: android.graphics.ColorMatrix = run {
    val lo = floatArrayOf(30f, 52f, 43f)
    val hi = floatArrayOf(214f, 228f, 221f)
    // Lightness t = (luminance − 0.55) / 0.45: the style's greys (0.55 … 1) spread over 0 … 1.
    val stretch = 1f / 0.45f
    val shift = -0.55f / 0.45f
    val m = FloatArray(20)
    for (c in 0..2) {
        val span = hi[c] - lo[c]
        val k = span * stretch / 255f
        m[c * 5] = k * 0.299f
        m[c * 5 + 1] = k * 0.587f
        m[c * 5 + 2] = k * 0.114f
        m[c * 5 + 4] = lo[c] + shift * span
    }
    m[18] = 1f
    android.graphics.ColorMatrix(m)
}

/**
 * Setting where the user is, for the indoor compass's map: from [start] (their saved location), or
 * else where the phone is (when the app may already know it), or else from a postcode they type —
 * then Google's ordinary map there, moved under a fixed pin onto their place; saved with [onSave].
 */
@Composable
internal fun HomeLocationDialog(countryCode: String?, start: LatLon?, onDismiss: () -> Unit, onSave: (LatLon) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var center by remember { mutableStateOf(start) }
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val noInternet = stringResource(R.string.wall_error_internet)
    val notFound = stringResource(R.string.wall_error_not_found)
    val locate = rememberCurrentLocation(onLocated = { center = it }, onBusy = { busy = it }, onError = { error = it })
    // Where the phone is, at once, when the app may already ask (never asking for it here unasked).
    LaunchedEffect(Unit) {
        if (center == null && hasLocationPermission(context)) locate()
    }

    fun search() {
        if (query.isBlank()) return
        busy = true
        error = null
        scope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { BuildingMap.locate(query, countryCode) } }
            busy = false
            found.onSuccess { at -> if (at == null) error = notFound else center = at }.onFailure { error = noInternet }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.indoor_home_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.cancel)) }
                }
                Text(
                    stringResource(if (center == null) R.string.indoor_home_postcode else R.string.indoor_home_pin),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.indoor_home_postcode_hint)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = KeyboardType.Text),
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
                    val at = center
                    if (at != null && hasMapsKey(context)) {
                        PinMap(at, onCenter = { center = it })
                    } else if (at != null) {
                        Text(stringResource(R.string.wall_google_no_key), modifier = Modifier.align(Alignment.Center).padding(24.dp))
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
                Button(
                    onClick = { center?.let(onSave) },
                    enabled = center != null,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                ) { Text(stringResource(R.string.indoor_home_save)) }
            }
        }
    }
}

/**
 * Google's ordinary map round [start], moved by hand under a pin fixed in the middle; [onCenter]
 * gets the spot under the pin whenever the map stops. A new [start] (searched, located) moves it there.
 */
@Composable
private fun PinMap(start: LatLon, onCenter: (LatLon) -> Unit) {
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(start.latitude, start.longitude), ALIGN_ZOOM)
    }
    var shown by remember { mutableStateOf(start) }
    LaunchedEffect(start) {
        if (start != shown) {
            camera.position = CameraPosition.fromLatLngZoom(LatLng(start.latitude, start.longitude), ALIGN_ZOOM)
            shown = start
        }
    }
    LaunchedEffect(camera.isMoving) {
        if (!camera.isMoving) {
            val target = camera.position.target
            val at = LatLon(target.latitude, target.longitude)
            shown = at
            onCenter(at)
        }
    }
    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            properties = MapProperties(mapType = MapType.NORMAL),
            uiSettings = MapUiSettings(
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false,
                compassEnabled = false,
                mapToolbarEnabled = false,
                zoomControlsEnabled = false,
            ),
        )
        // The pin, its point on the middle of the map.
        Icon(
            Icons.Filled.LocationOn,
            null,
            tint = Color(0xFFD94A3D),
            modifier = Modifier.align(Alignment.Center).offset(y = (-20).dp).size(40.dp),
        )
        Box(Modifier.align(Alignment.Center).size(6.dp).clip(CircleShape).background(MustardLight))
    }
}
