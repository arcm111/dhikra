package io.github.arcm111.dhikra.ui.qibla

import androidx.compose.material.icons.outlined.Edit
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInParent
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.BuildingMap
import io.github.arcm111.dhikra.data.LatLon
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async

/** How close the map is, at the user's location: the street and the buildings round it. */
private const val ALIGN_ZOOM = 18f

/** How far it zooms out (the area is fetched far enough for it) and in. */
private const val MIN_ZOOM = 16f
private const val MAX_ZOOM = 20f

/**
 * Aligning the indoor compass on a map instead of its dial: Google's ordinary map round [home]
 * (where the user set themselves), its streets made to stand out, in the dial's greens — or, without
 * it (no key, no Google Play services, or not loaded in [GOOGLE_WAIT_MS]), the buildings and roads
 * from OpenStreetMap, drawn here — in the dial's circle, turning with the phone — [heading] is where the phone's top points (the
 * gyroscope's heading with a first guess, the magnetic compass's), so the map's north is at
 * -[heading] on the screen. In the middle, the arrow: the way the phone points. Should the map not
 * lie as the streets round the user do, a finger dragged round the dial turns it ([onTurn],
 * degrees) — two fingers turn it too, and pinch to zoom in or out, freely (as do the faint + and −
 * at its edge); the caller's «Done» keeps the heading. The pencil in its other corner ([onEdit]):
 * to change the location.
 *
 * Google's still map (lite mode) is drawn at whole zoom levels: it is drawn at the nearest, and
 * scaled the rest of the way, so that the zoom moves freely.
 */
@Composable
internal fun MapAlignFace(home: LatLon, heading: Float?, size: Dp, onTurn: (Float) -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val north = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) "ش" else "N"
    val turn = -(heading ?: 0f)
    val latestTurn by androidx.compose.runtime.rememberUpdatedState(onTurn)
    // How close the map is: [zoom] the map drawn, [pinch] the scale on it while two fingers pinch —
    // made its zoom when they let go.
    var zoom by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableFloatStateOf(ALIGN_ZOOM) }
    var pinch by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    fun settle() {
        zoom = (zoom + kotlin.math.log2(pinch)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        pinch = 1f
    }
    // When the last pinch ended: fingers let go one after the other are no tap.
    var pinchEnded by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    // Where the zoom buttons are (in the circle's box): a finger coming down on them is no tap.
    var buttons by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    // Google's map, where there is one; should it not come (offline, say), OpenStreetMap's.
    val googleThere = remember { hasMapsKey(context) && googlePlay(context) }
    var googleLoaded by remember(home) { mutableStateOf(false) }
    var googleFailed by remember(home) { mutableStateOf(false) }
    LaunchedEffect(home, googleThere) {
        if (googleThere) {
            kotlinx.coroutines.delay(GOOGLE_WAIT_MS)
            if (!googleLoaded) googleFailed = true
        }
    }
    val useGoogle = googleThere && !googleFailed
    // Without it: the buildings and roads round the user, kept on the phone, else fetched (once);
    // null while they come, or when they can't be had now ([failed]).
    var failed by remember(home) { mutableStateOf(false) }
    val area by androidx.compose.runtime.produceState(if (useGoogle) null else AreaCache.loaded(home), home, useGoogle) {
        if (!useGoogle && value == null) {
            value = AreaCache.load(context, home).await()
            failed = value == null
        }
    }
    // Their shapes at this zoom, around the user (px): made again only when the zoom changes —
    // turning and pinching move them whole.
    val pxPerDp = androidx.compose.ui.platform.LocalDensity.current.density
    val shapes = remember(area, zoom, pxPerDp) { area?.let { MapShapes.of(it, home, pxPerDp, zoom) } }
    Box(
        modifier
            .size(size)
            .pointerInput(Unit) {
                // One finger dragged round the middle turns the map with it; two turn it too, and
                // pinch it in or out.
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    var pinched = false
                    // A tap: one finger on the map (not on the zoom buttons), let go where it came
                    // down, and not just after a pinch.
                    val mapRadius = (this.size.width / 2f) - 14.dp.toPx()
                    var moved = (first.position - c).getDistance() > mapRadius || buttons.inflate(6.dp.toPx()).contains(first.position)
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
                            if ((change.position - first.position).getDistance() > viewConfiguration.touchSlop) moved = true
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
                    val now = android.os.SystemClock.uptimeMillis()
                    if (pinched) {
                        settle()
                        pinchEnded = now
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val mapSize = size - 28.dp
        if (useGoogle) {
            // Google's still map at the nearest whole zoom, scaled the rest of the way; drawn larger
            // than the circle so that, turned, it still fills it; turned and tinted with the dial.
            val mapZoom = kotlin.math.round(zoom)
            val residual = 2f.pow(zoom - mapZoom)
            val camera = rememberCameraPositionState(key = "${home.latitude},${home.longitude}") {
                position = CameraPosition.fromLatLngZoom(LatLng(home.latitude, home.longitude), mapZoom)
            }
            LaunchedEffect(mapZoom) {
                camera.position = CameraPosition.fromLatLngZoom(LatLng(home.latitude, home.longitude), mapZoom)
            }
            Box(Modifier.size(mapSize).clip(CircleShape).background(MapUnder), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .requiredSize(mapSize * 1.42f)
                        .graphicsLayer {
                            rotationZ = turn
                            scaleX = pinch * residual
                            scaleY = pinch * residual
                            alpha = MAP_ALPHA
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                renderEffect = android.graphics.RenderEffect
                                    .createColorFilterEffect(android.graphics.ColorMatrixColorFilter(GreenTone))
                                    .asComposeRenderEffect()
                            }
                        },
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = camera,
                        // Lite mode: the map as a still picture (nothing to move by hand).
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
                        onMapLoaded = { googleLoaded = true },
                        // Taps are the circle's own (a lite map tapped would open Google Maps).
                        onMapClick = {},
                        onMapLongClick = {},
                    )
                }
            }
        }
        Canvas(Modifier.size(size)) {
            val center = Offset(this.size.width / 2, this.size.height / 2)
            val rim = mapSize.toPx() / 2
            if (!useGoogle) drawCircle(MapGround, rim, center)
            shapes?.takeIf { !useGoogle }?.let { map ->
                // Roads drawn narrower as it zooms out, wider as it zooms in (more slowly than the
                // map itself), as maps do.
                val widthScale = 2f.pow((zoom - ALIGN_ZOOM) * 0.7f)
                val edgePx = ROAD_EDGE_DP.dp.toPx() * widthScale.coerceAtMost(1.4f)
                val round = androidx.compose.ui.graphics.StrokeCap.Round
                val join = androidx.compose.ui.graphics.StrokeJoin.Round
                clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, rim)) }) {
                    withTransform({
                        translate(center.x, center.y)
                        rotate(turn, Offset.Zero)
                        scale(pinch, pinch, Offset.Zero)
                    }) {
                        drawPath(map.buildings, BuildingFill)
                        drawPath(map.buildings, BuildingEdge, style = Stroke(1.dp.toPx() / pinch))
                        map.roads.forEach { (dp, path) -> drawPath(path, StreetEdge, style = Stroke(dp.dp.toPx() * widthScale, cap = round, join = join)) }
                        map.roads.forEach { (dp, path) ->
                            drawPath(path, StreetFill, style = Stroke((dp.dp.toPx() * widthScale - 2 * edgePx).coerceAtLeast(1f), cap = round, join = join))
                        }
                    }
                    // The streets' names, along them, never upside down (not turned with the scale).
                    val rad = Math.toRadians(turn.toDouble())
                    val cosT = kotlin.math.cos(rad).toFloat()
                    val sinT = kotlin.math.sin(rad).toFloat()
                    map.labels.forEach { label ->
                        if (label.length * pinch < 70.dp.toPx()) return@forEach
                        val m = label.middle * pinch
                        val at = center + Offset(m.x * cosT - m.y * sinT, m.x * sinT + m.y * cosT)
                        if ((at - center).getDistance() > rim - 16.dp.toPx()) return@forEach
                        var angle = label.angle + turn
                        while (angle > 180f) angle -= 360f
                        while (angle < -180f) angle += 360f
                        if (angle > 90f) angle -= 180f
                        if (angle < -90f) angle += 180f
                        val text = measurer.measure(label.name, TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = StreetName))
                        rotate(angle, at) { drawText(text, topLeft = Offset(at.x - text.size.width / 2f, at.y - text.size.height / 2f)) }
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
        // The map yet to come: a moment (fetched), or why it can't be had now.
        if (!useGoogle && area == null) {
            if (failed) {
                Text(
                    stringResource(R.string.wall_error_internet),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(top = 70.dp).width(mapSize * 0.7f),
                )
            } else {
                androidx.compose.material3.CircularProgressIndicator(Modifier.padding(top = 90.dp).size(26.dp), color = MustardLight, strokeWidth = 2.5.dp)
            }
        }
        // Zooming, quietly offered: a faint + and − in the corner below the map (pinching does it too).
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .onGloballyPositioned { buttons = it.boundsInParent() },
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            ZoomButton("+", stringResource(R.string.indoor_zoom_in), enabled = zoom < MAX_ZOOM) { zoom = (zoom + 1f).coerceAtMost(MAX_ZOOM) }
            ZoomButton("−", stringResource(R.string.indoor_zoom_out), enabled = zoom > MIN_ZOOM) { zoom = (zoom - 1f).coerceAtLeast(MIN_ZOOM) }
        }
        // The location, changed: a pencil in the other corner, as faint as the zoom.
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(onClickLabel = stringResource(R.string.indoor_home_change), onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Outlined.Edit,
                stringResource(R.string.indoor_home_change),
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** A street's name on the map: the middle of its longest stretch (px from the user), its angle, that stretch's length. */
private class StreetLabel(val name: String, val middle: Offset, val angle: Float, val length: Float)

/** The map's shapes at one zoom, around the user (px): the buildings, the roads by width (dp), the names. */
private class MapShapes(val buildings: Path, val roads: List<Pair<Float, Path>>, val labels: List<StreetLabel>) {
    companion object {
        fun of(area: io.github.arcm111.dhikra.data.BuildingArea, home: LatLon, density: Float, zoom: Float): MapShapes {
            fun at(p: LatLon) = mercatorOffset(home, p, density, zoom)
            val buildings = Path().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd }
            area.buildings.forEach { outline ->
                outline.forEachIndexed { i, p -> at(p).let { if (i == 0) buildings.moveTo(it.x, it.y) else buildings.lineTo(it.x, it.y) } }
                buildings.close()
            }
            // Each road with its width; the wider drawn first (a lane joining a street meets it).
            val roads = area.streets.sortedByDescending { roadDp(it.kind) }.map { street ->
                roadDp(street.kind) to Path().apply {
                    street.points.forEachIndexed { i, p -> at(p).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
                }
            }
            val labels = area.streets.filter { it.name.isNotBlank() }.mapNotNull { street ->
                val (a, b) = street.points.map(::at).zipWithNext().maxByOrNull { (p, q) -> (p - q).getDistance() } ?: return@mapNotNull null
                val angle = Math.toDegrees(kotlin.math.atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat()
                StreetLabel(street.name, Offset((a.x + b.x) / 2, (a.y + b.y) / 2), angle, (a - b).getDistance())
            }
            return MapShapes(buildings, roads, labels)
        }
    }
}

/**
 * A street's width on the map at [ALIGN_ZOOM], edges included (dp): main roads widest, service
 * roads and the like narrowest. An edge this thick each side.
 */
private fun roadDp(kind: String): Float = when (kind.removeSuffix("_link")) {
    "motorway", "trunk", "primary", "secondary", "tertiary" -> 13f
    "service", "pedestrian" -> 7f
    else -> 10f
}
private const val ROAD_EDGE_DP = 1.8f
private val StreetEdge = Color(0xFFD6E3DC)
private val StreetFill = Color(0xFF71837B)
private val StreetName = Color(0xFFE8F0EC)

/** How long Google's map is waited for before OpenStreetMap's is drawn instead (ms). */
private const val GOOGLE_WAIT_MS = 10_000L

/** True when Google Play services are there to draw Google's map. */
private fun googlePlay(context: android.content.Context): Boolean = runCatching {
    com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) ==
        com.google.android.gms.common.ConnectionResult.SUCCESS
}.getOrDefault(false)

/**
 * Google's map drawn as outlines, for lining it up with what is round the user: buildings as their
 * edges, light (filled as the ground), on a plain ground; places' icons and transit left out, street
 * names kept, light. In greys: the green tint ([GreenTone]) colours it.
 */
private val OutlineStyle = com.google.android.gms.maps.model.MapStyleOptions(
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

/** How much of Google's map shows over its ground. */
private const val MAP_ALPHA = 0.68f

/** The tint's contrast: its lights and darks spread this much more round its middle (1: none). */
private const val TONE_CONTRAST = 1.2f

/**
 * Google's map in the dial's greens, one tone: its lightness (stretched over the style's greys, 0.55
 * to 1, then spread by [TONE_CONTRAST] round its middle) from a deep green to a pale green-white —
 * the ground coming out as the dial's face.
 */
private val GreenTone: android.graphics.ColorMatrix = run {
    // (Its darks a fifth darker than the dial's own deep green: the lights, the streets and the
    // buildings' edges, as they were.)
    val lo = floatArrayOf(24f, 42f, 34f)
    val hi = floatArrayOf(214f, 228f, 221f)
    // Lightness t = (luminance − 0.55) / 0.45, then 0.5 + (t − 0.5) · contrast.
    val stretch = TONE_CONTRAST / 0.45f
    val shift = TONE_CONTRAST * (-0.55f / 0.45f - 0.5f) + 0.5f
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

/** Under Google's see-through map: the dial's dark green. */
private val MapUnder = Color(0xFF2E4D41)

/** The map's ground and buildings, in the dial's greens. */
private val MapGround = Color(0xFF3A5D50)
private val BuildingFill = Color(0xFF4A6E60)
private val BuildingEdge = Color(0xFF9EC2B2)

/**
 * Where [point] is on a map centred on [center] at [zoom], from its middle (px): Web Mercator, the
 * world 256 dp at zoom 0.
 */
private fun mercatorOffset(center: LatLon, point: LatLon, density: Float, zoom: Float = ALIGN_ZOOM): Offset {
    val world = 256.0 * Math.pow(2.0, zoom.toDouble()) * density
    fun y(lat: Double) = kotlin.math.ln(kotlin.math.tan(Math.PI / 4 + Math.toRadians(lat) / 2))
    val dx = (point.longitude - center.longitude) / 360.0 * world
    val dy = (y(center.latitude) - y(point.latitude)) / (2 * Math.PI) * world
    return Offset(dx.toFloat(), dy.toFloat())
}

/**
 * The buildings and roads round the user's location: kept on the phone (one place, the last asked),
 * so the map has them at once and offline; else fetched once (OpenStreetMap) — the fetch going on,
 * and kept, even if the map is closed meanwhile. Null when they cannot be had now (asked again next time).
 */
private object AreaCache {
    private const val FILE = "indoor_area_v1.json"
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val loads = java.util.concurrent.ConcurrentHashMap<LatLon, kotlinx.coroutines.Deferred<io.github.arcm111.dhikra.data.BuildingArea?>>()

    /** Already here (fetched or read), without waiting. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun loaded(at: LatLon): io.github.arcm111.dhikra.data.BuildingArea? =
        loads[at]?.takeIf { it.isCompleted && !it.isCancelled }?.getCompleted()

    fun load(context: android.content.Context, at: LatLon): kotlinx.coroutines.Deferred<io.github.arcm111.dhikra.data.BuildingArea?> {
        val app = context.applicationContext
        return loads.getOrPut(at) {
            scope.async {
                val area = read(app, at)
                    ?: runCatching { BuildingMap.areaAround(at) }.getOrNull()?.takeIf { it.streets.isNotEmpty() || it.buildings.isNotEmpty() }
                        ?.also { write(app, at, it) }
                if (area == null) loads.remove(at)
                area
            }
        }
    }

    private fun points(array: org.json.JSONArray) = List(array.length()) { k -> array.getJSONArray(k).let { LatLon(it.getDouble(0), it.getDouble(1)) } }

    private fun json(points: List<LatLon>) = org.json.JSONArray().apply { points.forEach { p -> put(org.json.JSONArray().put(p.latitude).put(p.longitude)) } }

    private fun read(context: android.content.Context, at: LatLon): io.github.arcm111.dhikra.data.BuildingArea? = runCatching {
        val file = java.io.File(context.filesDir, FILE)
        if (!file.exists()) return null
        val o = org.json.JSONObject(file.readText())
        if (o.getDouble("lat") != at.latitude || o.getDouble("lon") != at.longitude) return null
        val streets = o.getJSONArray("streets").let { array ->
            List(array.length()) { i ->
                val s = array.getJSONObject(i)
                io.github.arcm111.dhikra.data.Street(s.getString("name"), points(s.getJSONArray("points")), s.optString("kind"))
            }
        }
        val buildings = o.getJSONArray("buildings").let { array -> List(array.length()) { i -> points(array.getJSONArray(i)) } }
        io.github.arcm111.dhikra.data.BuildingArea(at, buildings, streets)
    }.getOrNull()

    private fun write(context: android.content.Context, at: LatLon, area: io.github.arcm111.dhikra.data.BuildingArea) {
        runCatching {
            val streets = org.json.JSONArray()
            area.streets.forEach { s -> streets.put(org.json.JSONObject().put("name", s.name).put("points", json(s.points)).put("kind", s.kind)) }
            val buildings = org.json.JSONArray()
            area.buildings.forEach { buildings.put(json(it)) }
            val o = org.json.JSONObject().put("lat", at.latitude).put("lon", at.longitude).put("streets", streets).put("buildings", buildings)
            java.io.File(context.filesDir, FILE).writeText(o.toString())
            // The roads alone, kept before there were buildings: no longer read.
            java.io.File(context.filesDir, "indoor_roads_v2.json").delete()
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

private val NorthMark = Color(0xFFD94A3D)
private val ArrowEdge = Color(0xFF14382A)
