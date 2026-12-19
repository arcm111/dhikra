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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.BuildingMap
import io.github.arcm111.dhikra.data.LatLon
import io.github.arcm111.dhikra.ui.components.starLattice
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How close the map opens on a location: the street and the buildings round it. */
private const val PIN_ZOOM = 18f

/** The compass's greens, for the screens round it: its face, its groove, and the darkest. */
private val FaceGreen = Color(0xFF5B7D70)
private val GrooveGreen = Color(0xFF2E4D41)
private val InkGreen = Color(0xFF14382A)
private val WarnRed = Color(0xFFFFB4AB)

private fun LatLon.gms() = LatLng(latitude, longitude)

/**
 * Where the user is, for the indoor compass, full screen on the compass's green: the saved locations
 * to choose from (or a new one), a postcode to look for, the phone's location, and the map — in the
 * dial's greens, with none of Google's buttons, only the compass's own — moved by hand under a pin
 * fixed in its middle. Saved with [onSave] ([startId]'s id when changing a saved one, null for a new
 * one, named first). Opens on the location [startId], else [last] (the last used), else — when the
 * app may already know it — where the phone is, else [fallback] (the prayer times' city). The
 * location permission, on or off, at the bottom.
 */
@Composable
internal fun LocationScreen(
    places: List<QiblaPlace>,
    startId: String?,
    last: LatLon?,
    fallback: LatLon,
    countryCode: String?,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, at: LatLon) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalDhikraPalette.current
    val mapsKey = remember { hasMapsKey(context) }
    // The saved location being changed; null: a new one.
    var editing by remember { mutableStateOf(startId?.takeIf { id -> places.any { it.id == id } }) }
    val editingPlace = places.firstOrNull { it.id == editing }
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom((editingPlace?.spot ?: last ?: fallback).gms(), PIN_ZOOM)
    }
    fun moveTo(at: LatLon) {
        camera.position = CameraPosition.fromLatLngZoom(at.gms(), maxOf(camera.position.zoom, PIN_ZOOM))
    }
    fun zoomBy(by: Float) {
        camera.position = CameraPosition.fromLatLngZoom(camera.position.target, (camera.position.zoom + by).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM))
    }
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    val noInternet = stringResource(R.string.wall_error_internet)
    val notFound = stringResource(R.string.wall_error_not_found)
    val locate = rememberCurrentLocation(onLocated = { moveTo(it) }, onBusy = { busy = it }, onError = { error = it })
    // A first location, none to start from: where the phone is, when the app may already know it.
    LaunchedEffect(Unit) {
        if (editingPlace == null && last == null && hasLocationPermission(context)) locate()
    }

    fun search() {
        if (query.isBlank()) return
        busy = true
        error = null
        scope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { BuildingMap.locate(query, countryCode) } }
            busy = false
            found.onSuccess { at -> if (at == null) error = notFound else moveTo(at) }.onFailure { error = noInternet }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(palette.headerStart, palette.headerEnd)))
                .starLattice(Color.White.copy(alpha = 0.05f)),
        ) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.indoor_home_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.cancel), tint = Color.White) }
                }
                // The saved locations: one to change (the map going to it), or a new one.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LocationDropdown(
                        places = places,
                        selectedId = editing,
                        emptyLabel = stringResource(R.string.indoor_location_new),
                        onSelect = { place ->
                            editing = place.id
                            place.spot?.let(::moveTo)
                        },
                        onAdd = { editing = null },
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    editingPlace?.let { place ->
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = {
                            onDelete(place.id)
                            editing = null
                        }) { Icon(Icons.Outlined.Delete, stringResource(R.string.qibla_place_delete), tint = Color.White.copy(alpha = 0.8f)) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.indoor_home_postcode_hint)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }),
                    trailingIcon = { IconButton(onClick = { search() }) { Icon(Icons.Filled.Search, stringResource(R.string.wall_search)) } },
                    colors = onGreenFieldColors(),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.indoor_home_pin),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                // The map, framed like the compass's dial.
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(GrooveGreen)
                        .border(BorderStroke(3.dp, FaceGreen), MaterialTheme.shapes.extraLarge),
                ) {
                    if (mapsKey) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = camera,
                            properties = MapProperties(
                                mapStyleOptions = GreenMapStyle,
                                isBuildingEnabled = false,
                                isIndoorEnabled = false,
                                minZoomPreference = MIN_MAP_ZOOM,
                                maxZoomPreference = MAX_MAP_ZOOM,
                            ),
                            uiSettings = MapUiSettings(
                                compassEnabled = false,
                                indoorLevelPickerEnabled = false,
                                mapToolbarEnabled = false,
                                myLocationButtonEnabled = false,
                                rotationGesturesEnabled = false,
                                tiltGesturesEnabled = false,
                                zoomControlsEnabled = false,
                            ),
                        )
                        // The pin, its point on the middle of the map.
                        Pin(Modifier.align(Alignment.Center))
                        // The compass's own controls: closer, farther, and where the phone is.
                        Column(
                            Modifier.align(Alignment.BottomEnd).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MapButton(stringResource(R.string.indoor_zoom_in), enabled = camera.position.zoom < MAX_MAP_ZOOM, onClick = { zoomBy(1f) }) {
                                Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                            }
                            MapButton(stringResource(R.string.indoor_zoom_out), enabled = camera.position.zoom > MIN_MAP_ZOOM, onClick = { zoomBy(-1f) }) {
                                Text("−", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.height(4.dp))
                            MapButton(stringResource(R.string.wall_my_location), onClick = locate) { MyLocationMark() }
                        }
                    } else {
                        Text(
                            stringResource(R.string.wall_google_no_key),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        )
                    }
                    if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center), color = MustardLight)
                    error?.let { e ->
                        Surface(
                            color = InkGreen.copy(alpha = 0.92f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).clickable { error = null },
                        ) { Text(e, color = WarnRed, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp)) }
                    }
                }
                LocationPermissionSwitch(Modifier.padding(top = 10.dp))
                Button(
                    onClick = {
                        val at = camera.position.target.let { LatLon(it.latitude, it.longitude) }
                        val place = editingPlace
                        if (place != null) onSave(place.id, place.name, at) else naming = true
                    },
                    enabled = mapsKey && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = InkGreen),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                ) { Text(stringResource(R.string.indoor_home_save), fontWeight = FontWeight.SemiBold) }
            }
        }
        if (naming) {
            val first = stringResource(R.string.indoor_home_default)
            var name by remember { mutableStateOf(if (places.isEmpty()) first else "") }
            AlertDialog(
                onDismissRequest = { naming = false },
                title = { Text(stringResource(R.string.indoor_location_name_title)) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.qibla_place_name)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            naming = false
                            onSave(null, name.trim(), camera.position.target.let { LatLon(it.latitude, it.longitude) })
                        },
                        enabled = name.isNotBlank(),
                    ) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { naming = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

/** How far the location's map zooms out and in. */
private const val MIN_MAP_ZOOM = 4f
private const val MAX_MAP_ZOOM = 20f

/**
 * The saved locations, on the compass's green: the one in use ([selectedId], else [emptyLabel]) on
 * a pill, the others to choose from under it, and a new one to add ([onAdd]).
 */
@Composable
internal fun LocationDropdown(
    places: List<QiblaPlace>,
    selectedId: String?,
    emptyLabel: String,
    onSelect: (QiblaPlace) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val selected = places.firstOrNull { it.id == selectedId }
    Box(modifier) {
        Row(
            Modifier
                .widthIn(min = 180.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .clickable { open = true }
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.LocationOn, null, tint = MustardLight, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                selected?.name ?: emptyLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Filled.ArrowDropDown, null, tint = Color.White)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = InkGreen) {
            places.forEach { place ->
                DropdownMenuItem(
                    text = { Text(place.name, color = Color.White) },
                    leadingIcon = {
                        Icon(Icons.Filled.Check, null, tint = if (place.id == selectedId) MustardLight else Color.Transparent)
                    },
                    onClick = { open = false; onSelect(place) },
                )
            }
            if (places.isNotEmpty()) HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
            DropdownMenuItem(
                text = { Text(stringResource(R.string.indoor_location_add), color = MustardLight) },
                leadingIcon = { Text("+", color = MustardLight, fontSize = 20.sp, modifier = Modifier.width(24.dp)) },
                onClick = { open = false; onAdd() },
            )
        }
    }
}

/** A text field on the compass's green: white words, a gold edge when typing in it. */
@Composable
private fun onGreenFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color.White.copy(alpha = 0.08f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
    focusedBorderColor = MustardLight,
    unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
    cursorColor = MustardLight,
    focusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
    unfocusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
    focusedTrailingIconColor = Color.White,
    unfocusedTrailingIconColor = Color.White.copy(alpha = 0.8f),
)

/** A round button over the map, in the dial's darkest green. */
@Composable
private fun MapButton(label: String, enabled: Boolean = true, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(GrooveGreen.copy(alpha = if (enabled) 0.92f else 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** "Where the phone is": a ring with its four ticks and a gold dot. */
@Composable
private fun MyLocationMark() {
    Canvas(Modifier.size(22.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.32f
        val w = 2.dp.toPx()
        drawCircle(Color.White, r, c, style = Stroke(w))
        listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)).forEach { d ->
            drawLine(Color.White, c + d * r, c + d * (size.minDimension / 2), strokeWidth = w)
        }
        drawCircle(MustardLight, r * 0.45f, c)
    }
}

/** The pin over the map's middle: gold on a dark edge, its point on the spot. */
@Composable
private fun Pin(modifier: Modifier) {
    Canvas(modifier.offset(y = (-18).dp).size(width = 30.dp, height = 40.dp)) {
        val w = size.width
        val h = size.height
        val r = w / 2
        val head = Offset(w / 2, r)
        val pin = Path().apply {
            moveTo(w / 2, h)
            lineTo(w / 2 - r * 0.78f, r + r * 0.62f)
            arcTo(androidx.compose.ui.geometry.Rect(head, r), 141f, 258f, false)
            close()
        }
        drawPath(pin, MustardLight)
        drawPath(pin, InkGreen, style = Stroke(2.dp.toPx()))
        drawCircle(InkGreen, r * 0.38f, head)
    }
}

/**
 * The map in the dial's greens: the ground as its face's darkest, the buildings a shade lighter with
 * pale edges, the roads lighter still, their names white; places' icons and transit left out.
 */
private val GreenMapStyle = com.google.android.gms.maps.model.MapStyleOptions(
    """
    [
      {"elementType": "geometry", "stylers": [{"color": "#2e4d41"}]},
      {"elementType": "labels.text.fill", "stylers": [{"color": "#d6e3dc"}]},
      {"elementType": "labels.text.stroke", "stylers": [{"color": "#1e3b30"}, {"weight": 3}]},
      {"featureType": "administrative", "elementType": "geometry.stroke", "stylers": [{"color": "#5b7d70"}]},
      {"featureType": "landscape.man_made", "elementType": "geometry.fill", "stylers": [{"color": "#3d6052"}]},
      {"featureType": "landscape.man_made", "elementType": "geometry.stroke", "stylers": [{"color": "#9ec2b2"}, {"weight": 1.2}]},
      {"featureType": "poi", "elementType": "labels", "stylers": [{"visibility": "off"}]},
      {"featureType": "poi", "elementType": "geometry", "stylers": [{"color": "#355a4b"}]},
      {"featureType": "poi.park", "elementType": "geometry", "stylers": [{"color": "#3a6a52"}]},
      {"featureType": "road", "elementType": "geometry.fill", "stylers": [{"color": "#71837b"}]},
      {"featureType": "road", "elementType": "geometry.stroke", "stylers": [{"color": "#1e3b30"}]},
      {"featureType": "road", "elementType": "labels.icon", "stylers": [{"visibility": "off"}]},
      {"featureType": "road.highway", "elementType": "geometry.fill", "stylers": [{"color": "#8fa69c"}]},
      {"featureType": "transit", "stylers": [{"visibility": "off"}]},
      {"featureType": "water", "elementType": "geometry", "stylers": [{"color": "#1f3d4a"}]}
    ]
    """.trimIndent(),
)

/**
 * The location permission as a switch: on asks for it (the system's own request; refused for good,
 * the way to the app's settings); off gives it up — from Android 13 the app lets it go itself (the
 * app closing, so it is gone at once, after saying so), before, the way to its settings.
 */
@Composable
internal fun LocationPermissionSwitch(modifier: Modifier = Modifier) {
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
    var toSettings by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.any { it }
        if (!granted) {
            // Refused for good (no more asking): only the settings can allow it now.
            val activity = context.findActivity()
            if (activity != null && LOCATION_PERMISSIONS.none { activity.shouldShowRequestPermissionRationale(it) }) toSettings = true
        }
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.indoor_location_permission), style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(stringResource(R.string.indoor_location_permission_note), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = granted,
            onCheckedChange = { on -> if (on) launcher.launch(LOCATION_PERMISSIONS) else confirm = true },
            colors = SwitchDefaults.colors(
                checkedThumbColor = InkGreen,
                checkedTrackColor = MustardLight,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.15f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.4f),
            ),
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

