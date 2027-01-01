package io.github.arcm111.dhikra.ui.prayer

import io.github.arcm111.dhikra.ui.components.BarIcons
import io.github.arcm111.dhikra.ui.components.LightStatusBarIcons
import io.github.arcm111.dhikra.ui.components.headerAppBarColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.WindowInsets
import io.github.arcm111.dhikra.data.appPrayerTimes
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Stable
import androidx.compose.runtime.MutableState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Delete
import io.github.arcm111.dhikra.ui.components.PageHeader
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
import io.github.arcm111.dhikra.data.ReminderSound
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.contentDescription
import io.github.arcm111.dhikra.data.AsrMadhab
import io.github.arcm111.dhikra.data.PrayerDefaults
import io.github.arcm111.dhikra.data.PrayerMethod
import io.github.arcm111.dhikra.data.PrayerSettings
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.provider.Settings
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import io.github.arcm111.dhikra.data.PrayerAlert
import io.github.arcm111.dhikra.reminder.ReminderScheduler
import io.github.arcm111.dhikra.ui.components.ReminderSoundDialog
import io.github.arcm111.dhikra.ui.components.reminderSoundLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerCity
import io.github.arcm111.dhikra.data.PrayerTimesSource
import io.github.arcm111.dhikra.data.PrayerTimetable
import io.github.arcm111.dhikra.ui.components.PrayerIcon
import io.github.arcm111.dhikra.ui.components.starLattice
import io.github.arcm111.dhikra.ui.formatClock
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette
import io.github.arcm111.dhikra.ui.uiDigits
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Notifications
import io.github.arcm111.dhikra.ui.components.BellOffIcon

/** Why the city list is open: to change the user's own city, or to add one to look at. */
private const val PICK_HOME = "home"
private const val PICK_ADD = "add"

/**
 * The cities whose times the prayer tab shows: the user's own first ([homeId]), then the others kept
 * to look at. The header's card has a page for each ([pager]); the page under it follows the one shown.
 */
@Stable
internal class CitiesState(
    val ids: List<String>,
    val homeId: String?,
    val pager: PagerState,
    private val timetables: Map<String, PrayerTimetable>,
    private val picking: MutableState<String?>,
    val show: (String) -> Unit,
    val add: (String) -> Unit,
    val remove: (String) -> Unit,
) {
    fun timetableOf(id: String): PrayerTimetable? = timetables[id]

    /** The pager's last page, after the cities: the empty card that adds another. The times under it stay the last city's. */
    val addPage: Int get() = ids.size
    val shownId: String? get() = ids.getOrNull(pager.currentPage.coerceAtMost(ids.lastIndex)) ?: homeId
    val shown: PrayerTimetable? get() = shownId?.let(::timetableOf)
    val homeShown: Boolean get() = shownId == homeId

    fun pickHome() { picking.value = PICK_HOME }
    fun pickAnother() { picking.value = PICK_ADD }

    /** The city list, while it is open. */
    @Composable
    fun Picker(onSelectHome: (String) -> Unit) {
        val why = picking.value ?: return
        val context = LocalContext.current
        CityPickerSheet(
            source = remember { appPrayerTimes(context) },
            selectedId = if (why == PICK_HOME) homeId else null,
            onSelect = { city ->
                if (why == PICK_HOME) {
                    onSelectHome(city.id)
                    show(city.id)
                } else {
                    add(city.id)
                }
                picking.value = null
            },
            onDismiss = { picking.value = null },
        )
    }
}

/** [CitiesState], with the user's own city's times ([home]); the others' are calculated here, each for its own day. */
@Composable
internal fun rememberCities(home: PrayerTimetable?, settings: PrayerSettings): CitiesState {
    val context = LocalContext.current
    val homeId = home?.city?.id
    var saved by remember { mutableStateOf(PrayerCities.load(context)) }
    LaunchedEffect(homeId) {
        if (homeId != null && homeId !in saved) {
            saved = listOf(homeId) + saved
            PrayerCities.save(context, saved)
        }
    }
    val ids = remember(saved, homeId) { listOfNotNull(homeId) + saved.filter { it != homeId } }
    val others by produceState(emptyMap<String, PrayerTimetable>(), ids, settings) {
        value = withContext(Dispatchers.IO) {
            val source = appPrayerTimes(context)
            ids.filter { it != homeId }.mapNotNull { id ->
                source.city(id)?.let { city -> source.timetable(id, todayIn(city.timeZone)) }?.let { id to it }
            }.toMap()
        }
    }
    // (The page after the last city: the empty card that adds one.)
    val pager = rememberPagerState { ids.size + 1 }
    val picking = rememberSaveable { mutableStateOf<String?>(null) }
    // A city to go to: waited for until it is among them (the user's own changes a moment later).
    var showNext by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ids, showNext) {
        val at = showNext?.let { ids.indexOf(it) }?.takeIf { it >= 0 } ?: return@LaunchedEffect
        pager.animateScrollToPage(at)
        showNext = null
    }
    return remember(ids, homeId, home, others, pager) {
        CitiesState(
            ids = ids,
            homeId = homeId,
            pager = pager,
            timetables = if (home != null) others + (home.city.id to home) else others,
            picking = picking,
            show = { showNext = it },
            add = { id ->
                if (id !in saved) {
                    saved = saved + id
                    PrayerCities.save(context, saved)
                }
                showNext = id
            },
            remove = { id ->
                saved = saved - id
                PrayerCities.save(context, saved)
            },
        )
    }
}

/** Today's date ("yyyy-MM-dd") where it is now in [timeZone] (the phone's when null). */
private fun todayIn(timeZone: String?): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .apply { this.timeZone = java.util.TimeZone.getTimeZone(timeZone ?: java.util.TimeZone.getDefault().id) }
        .format(System.currentTimeMillis())

/** The cities kept to look at, by id, in the order added (the user's own among them), on the phone. */
private object PrayerCities {
    private const val PREFS = "prayer_cities"
    private const val KEY = "saved"

    fun load(context: android.content.Context): List<String> =
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(KEY, null)
            ?.split(',')?.filter { it.isNotBlank() }.orEmpty()

    fun save(context: android.content.Context, ids: List<String>) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putString(KEY, ids.joinToString(",")).apply()
    }
}

private val MaxWidth = 560.dp

/**
 * The prayer tab's title over the city its times are for (the user's own with the location mark,
 * another with a globe). Tapped: the cities kept, to see or remove one, to add another, and to
 * change the user's own.
 */
@Composable
internal fun PrayerTabTitle(cities: CitiesState) {
    var menu by remember { mutableStateOf(false) }
    val soft = Color.White.copy(alpha = 0.8f)
    val city = cities.shown?.city
    Box {
        Column(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = stringResource(R.string.prayer_change_city)) { if (cities.homeId == null) cities.pickHome() else menu = true },
        ) {
            Text(stringResource(R.string.prayer_times), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(cityIcon(cities.homeShown), null, tint = soft, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    city?.shownName ?: stringResource(R.string.prayer_choose_city),
                    style = MaterialTheme.typography.labelMedium,
                    color = soft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Filled.ArrowDropDown, null, tint = soft, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (cities.ids.size > 1) {
                cities.ids.forEach { id ->
                    val shown = id == cities.shownId
                    DropdownMenuItem(
                        text = { Text(cities.timetableOf(id)?.city?.shownName.orEmpty(), fontWeight = if (shown) FontWeight.SemiBold else null) },
                        leadingIcon = { Icon(cityIcon(id == cities.homeId), null) },
                        trailingIcon = if (id == cities.homeId) null else ({
                            IconButton(onClick = { menu = false; cities.remove(id) }) { Icon(Icons.Outlined.Delete, stringResource(R.string.prayer_city_remove)) }
                        }),
                        onClick = { menu = false; cities.show(id) },
                    )
                }
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.prayer_city_add)) },
                leadingIcon = { Icon(Icons.Filled.Add, null) },
                onClick = { menu = false; cities.pickAnother() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.prayer_change_city)) },
                leadingIcon = { Icon(Icons.Outlined.LocationOn, null) },
                onClick = { menu = false; cities.pickHome() },
            )
        }
    }
}

private fun cityIcon(home: Boolean) = if (home) Icons.Outlined.LocationOn else io.github.arcm111.dhikra.ui.components.GlobeIcon

/**
 * The time now in [city] ([nowMinutes], on its own clock) and the day there, facing where it is:
 * its name with its mark (the user's own city, [home], or another) over its country. On the header, in [color].
 */
@Composable
internal fun CityClockCard(city: PrayerCity, nowMinutes: Int, home: Boolean, color: Color, modifier: Modifier = Modifier) {
    val soft = Color.White.copy(alpha = 0.72f)
    val language = io.github.arcm111.dhikra.ui.AppLanguage.current
    // The day there, turning with its own clock at midnight.
    val date = remember(city.timeZone, language, nowMinutes) {
        runCatching {
            val locale = if (language == io.github.arcm111.dhikra.ui.AppLanguage.AR) "ar" else "en"
            android.icu.text.DateFormat.getInstanceForSkeleton("EEEEdMMMM", android.icu.util.ULocale(locale))
                .apply { city.timeZone?.let { timeZone = android.icu.util.TimeZone.getTimeZone(it) } }
                .format(java.util.Date())
        }.map(::uiDigits).getOrDefault("")
    }
    Surface(shape = MaterialTheme.shapes.large, color = color, contentColor = Color.White, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(cityIcon(home), null, tint = io.github.arcm111.dhikra.ui.theme.MustardLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(city.shownName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(city.shownCountry, style = MaterialTheme.typography.labelMedium, color = soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatClock(nowMinutes),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(date, style = MaterialTheme.typography.labelMedium, color = soft, maxLines = 1)
            }
        }
    }
}

/** After the cities' cards: an empty one, a large «+» on it, that adds a city ([minHeight]: as tall as theirs). On the header, in [color]. */
@Composable
internal fun AddCityCard(onClick: () -> Unit, color: Color, minHeight: Dp, modifier: Modifier = Modifier) {
    val gold = io.github.arcm111.dhikra.ui.theme.MustardLight
    val shape = MaterialTheme.shapes.large
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(color)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(56.dp).background(gold.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, tint = gold, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.prayer_city_add), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(stringResource(R.string.prayer_city_add_note), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f), textAlign = TextAlign.Center)
    }
}

/** The qibla compass, the whole screen in the app's dark green, for the user's own city; until there is one, it asks for it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(city: PrayerCity?, source: PrayerTimesSource, onSelectCity: (String) -> Unit, onBack: () -> Unit) {
    val latitude = city?.latitude
    val longitude = city?.longitude
    if (latitude == null || longitude == null) {
        var picking by rememberSaveable { mutableStateOf(false) }
        Scaffold(
            topBar = { PageHeader(title = stringResource(R.string.qibla_title), onBack = onBack) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding -> NoCity(onPick = { picking = true }, modifier = Modifier.padding(padding)) }
        if (picking) {
            CityPickerSheet(source = source, selectedId = city?.id, onSelect = { onSelectCity(it.id); picking = false }, onDismiss = { picking = false })
        }
        return
    }
    val palette = LocalDhikraPalette.current
    // Light icons on both system bars, over the green.
    LightStatusBarIcons()
    BarIcons.Ask(BarIcons.navigation, dark = false)
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
            .starLattice(Color.White.copy(alpha = 0.05f))
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopAppBar(
            title = {
                Text(
                    stringResource(R.string.qibla_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = headerAppBarColors(),
        )
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).widthIn(max = MaxWidth)) {
            val room = maxHeight
            Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                io.github.arcm111.dhikra.ui.qibla.QiblaCompass(
                    latitude = latitude,
                    longitude = longitude,
                    timeZone = city.timeZone,
                    countryCode = city.countryCode,
                    // As tall as the room under the title: its parts spread down it.
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = (room - 24.dp).coerceAtLeast(0.dp)),
                )
            }
        }
    }
}

/**
 * The day's six times in one card, a slim row each under the table's headings; the one going on is
 * highlighted (the latest begun; before الفجر, still العشاء) and those passed are dimmed. With [prayed], the prayers begun say how they stand, and a tap on one tells when it was
 * prayed.
 */
@Composable
internal fun DayTimes(timetable: PrayerTimetable, nowMinutes: Int, alerts: Map<Prayer, PrayerAlert>, prayed: PrayedMarks? = null) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    // Before الفجر the night's العشاء is still going on: nothing of the new day has passed.
    val begun = Prayer.entries.lastOrNull { timetable.at(it) <= nowMinutes }
    val current = begun ?: Prayer.ISHA
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(4.dp)) {
            DayTimesHeadings(withPrayed = prayed != null)
            Prayer.entries.forEachIndexed { index, prayer ->
                val isCurrent = prayer == current
                val passed = timetable.at(prayer) <= nowMinutes
                val mark = prayed?.marks?.get(prayer)
                if (index > 0 && !isCurrent && Prayer.entries[index - 1] != current) {
                    HorizontalDivider(
                        color = scheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (isCurrent) scheme.primaryContainer else Color.Transparent)
                        .then(
                            if (mark == null) Modifier
                            else Modifier.clickable(onClickLabel = stringResource(R.string.prayed_edit), role = Role.Button) { prayed.onPrayer(prayer) },
                        )
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = prayer.icon,
                        contentDescription = null,
                        tint = if (isCurrent) scheme.primary else palette.ornamentText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(prayer.label),
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            isCurrent -> scheme.onPrimaryContainer
                            passed -> scheme.onSurfaceVariant
                            else -> scheme.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (mark != null) {
                        PrayedPill(mark)
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        text = formatClock(timetable.at(prayer)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else null,
                        color = when {
                            isCurrent -> scheme.primary
                            passed -> scheme.onSurfaceVariant
                            else -> scheme.onSurface
                        },
                        textAlign = TextAlign.End,
                        // The hours in line, whatever their digits.
                        modifier = Modifier.width(TimeColumn),
                    )
                    // Whether this prayer's alert is set: a bell, or a bell struck through.
                    Spacer(Modifier.width(ColumnGap))
                    Box(Modifier.width(AlertColumn), contentAlignment = Alignment.Center) {
                    if (prayer.isPrayer) {
                        val on = alerts[prayer]?.enabled == true
                        Icon(
                            imageVector = if (on) Icons.Filled.Notifications else BellOffIcon,
                            contentDescription = stringResource(if (on) R.string.prayer_alert_on else R.string.prayer_alert_off),
                            tint = if (on) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    }
                }
            }
        }
    }
}

/** The table's columns, in line under their headings. */
private val TimeColumn = 56.dp
private val AlertColumn = 44.dp
private val ColumnGap = 6.dp

/** The headings of [DayTimes]: the prayer, whether it was prayed (today's, in the user's own city), its time and its alert. */
@Composable
private fun DayTimesHeadings(withPrayed: Boolean) {
    val scheme = MaterialTheme.colorScheme
    @Composable
    fun heading(text: Int, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) = Text(
        stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = scheme.onSurfaceVariant,
        textAlign = align,
        maxLines = 1,
        modifier = modifier,
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        heading(R.string.times_prayer, Modifier.weight(1f))
        if (withPrayed) heading(R.string.times_prayed, Modifier.padding(end = 12.dp))
        heading(R.string.times_time, Modifier.width(TimeColumn), TextAlign.End)
        Spacer(Modifier.width(ColumnGap))
        heading(R.string.times_alert, Modifier.width(AlertColumn), TextAlign.Center)
    }
    HorizontalDivider(color = scheme.outlineVariant, modifier = Modifier.padding(horizontal = 6.dp).padding(bottom = 2.dp))
}

/** How a prayer stands: when it was prayed, missed or made up; or, its time going on, asking. */
@Composable
private fun PrayedPill(mark: PrayedMark) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (mark == PrayedMark.Missed) scheme.error else scheme.primary
    val done = mark is PrayedMark.Prayed || mark == PrayedMark.MadeUp
    Surface(
        shape = CircleShape,
        color = if (mark == PrayedMark.Now) Color.Transparent else ink.copy(alpha = 0.10f),
        border = if (mark == PrayedMark.Now) BorderStroke(1.dp, ink.copy(alpha = 0.6f)) else null,
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (done) Icon(Icons.Filled.Check, stringResource(R.string.third_prayed), tint = ink, modifier = Modifier.size(14.dp))
            val text = when (mark) {
                is PrayedMark.Prayed -> mark.at?.let { formatClock(it) }
                PrayedMark.MadeUp -> stringResource(R.string.prayed_qada)
                PrayedMark.Missed -> stringResource(R.string.prayer_missed)
                PrayedMark.Now -> stringResource(R.string.prayed_ask)
            }
            if (text != null) Text(text, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, modifier = Modifier.padding(start = if (done) 4.dp else 0.dp))
        }
    }
}

/**
 * The five prayers' alerts: one sound for all of them («الافتراضي» until another is chosen; the
 * azan is one of the choices), then a switch for each prayer. Turning one on asks for the
 * notification permission when it was not granted yet.
 */
@Composable
private fun PrayerAlertsCard(alerts: Map<Prayer, PrayerAlert>, onChange: (Prayer, PrayerAlert) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalDhikraPalette.current
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var choosingSound by rememberSaveable { mutableStateOf(false) }
    val prayers = Prayer.entries.filter { it.isPrayer }
    // The prayers share one sound: the one of an alert that is on, else the first prayer's.
    val sound = (prayers.mapNotNull { alerts[it] }.firstOrNull { it.enabled } ?: alerts[prayers.first()])?.sound
        ?: ReminderSound.Default
    // Without the exact-alarm permission Android may deliver an alert minutes late: say so while
    // an alert is on, and re-check when the user comes back from the system setting.
    var exact by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }
    LifecycleResumeEffect(Unit) {
        exact = ReminderScheduler.canScheduleExactAlarms(context)
        onPauseOrDispose { }
    }
    if (!exact && alerts.values.any { it.enabled } && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = scheme.tertiaryContainer,
            contentColor = scheme.onTertiaryContainer,
            modifier = Modifier.widthIn(max = MaxWidth).fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.exact_alarm_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
                    )
                }) { Text(stringResource(R.string.exact_alarm_allow)) }
            }
        }
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        modifier = Modifier.widthIn(max = MaxWidth).fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            // The one sound of every prayer's alert.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { choosingSound = true }
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Notifications, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.prayer_alerts_sound_all), style = MaterialTheme.typography.titleMedium)
                    Text(reminderSoundLabel(sound), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.ArrowDropDown, null, tint = scheme.onSurfaceVariant)
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 12.dp))
            prayers.forEachIndexed { index, prayer ->
                val alert = alerts[prayer] ?: PrayerAlert()
                val toggle = { on: Boolean ->
                    if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderScheduler.hasNotificationPermission(context)
                    ) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onChange(prayer, alert.copy(enabled = on))
                }
                if (index > 0) {
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 12.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = alert.enabled, role = Role.Switch, onValueChange = toggle)
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(palette.ornament.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(prayer.icon, null, tint = palette.ornamentText, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(prayer.label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = alert.enabled, onCheckedChange = null)
                }
            }
        }
    }
    if (choosingSound) {
        ReminderSoundDialog(
            current = sound,
            allowAzan = true,
            title = stringResource(R.string.prayer_alerts_sound_title),
            onSelect = { chosen ->
                // Every prayer's alert takes the sound; each stays on or off as it was.
                prayers.forEach { prayer -> onChange(prayer, (alerts[prayer] ?: PrayerAlert()).copy(sound = chosen)) }
                choosingSound = false
            },
            onDismiss = { choosingSound = false },
        )
    }
}

/**
 * The prayer times' settings, a page of its own (from the prayer tab's gear, and the app's
 * settings): the user's city, the five prayers' alerts, the reminder before a prayer's time ends,
 * then how the times are calculated.
 */
@Composable
fun PrayerSettingsScreen(
    /** The user's own city, which the times, the alerts and the day follow; null until one is chosen. */
    city: PrayerCity?,
    source: PrayerTimesSource,
    onSelectCity: (String) -> Unit,
    onBack: () -> Unit,
    alerts: Map<Prayer, PrayerAlert>,
    onAlertChange: (Prayer, PrayerAlert) -> Unit,
    settings: PrayerSettings,
    onSettingsChange: (PrayerSettings) -> Unit,
    /** The reminder before a prayer's time ends while its sections are unfinished, and its sound. */
    prayerEnd: Boolean,
    onPrayerEnd: (Boolean) -> Unit,
    prayerEndSound: ReminderSound,
    onPrayerEndSound: (ReminderSound) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        CityPickerSheet(source = source, selectedId = city?.id, onSelect = { onSelectCity(it.id); picking = false }, onDismiss = { picking = false })
    }
    Scaffold(
        topBar = { PageHeader(title = stringResource(R.string.prayer_settings), onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (city == null) {
            NoCity(onPick = { picking = true }, modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val direction = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction) + 16.dp,
                end = padding.calculateEndPadding(direction) + 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { SettingsHeading(stringResource(R.string.prayer_city_setting), stringResource(R.string.prayer_city_setting_note)) }
            item {
                val scheme = MaterialTheme.colorScheme
                Surface(
                    onClick = { picking = true },
                    shape = MaterialTheme.shapes.large,
                    color = scheme.surfaceContainerLowest,
                    modifier = Modifier.widthIn(max = MaxWidth).fillMaxWidth(),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, null, tint = scheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            city.shownName + stringResource(R.string.list_separator) + city.shownCountry,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(stringResource(R.string.prayer_change_city), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    }
                }
            }
            item { SettingsHeading(stringResource(R.string.prayer_alerts), stringResource(R.string.prayer_alerts_note)) }
            item { PrayerAlertsCard(alerts, onAlertChange) }
            item { SettingsHeading(stringResource(R.string.prayer_end_setting), stringResource(R.string.prayer_end_setting_hint)) }
            item { PrayerEndCard(prayerEnd, onPrayerEnd, prayerEndSound, onPrayerEndSound) }
            item { SettingsHeading(stringResource(R.string.prayer_calculation), stringResource(R.string.prayer_calculation_note)) }
            item { CalculationCard(city.countryCode, settings, onSettingsChange) }
        }
    }
}

/** The reminder before a prayer's time ends: on or off, and its own sound. */
@Composable
private fun PrayerEndCard(enabled: Boolean, onEnabled: (Boolean) -> Unit, sound: ReminderSound, onSound: (ReminderSound) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) {
        ReminderSoundDialog(
            current = sound,
            allowAzan = false,
            title = stringResource(R.string.prayer_end_sound),
            onSelect = { onSound(it); choosing = false },
            onDismiss = { choosing = false },
        )
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        modifier = Modifier.widthIn(max = MaxWidth).fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = enabled, role = Role.Switch, onValueChange = onEnabled)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Notifications, null, tint = scheme.primary)
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.prayer_end_switch), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = null)
            }
            if (enabled) {
                HorizontalDivider(color = scheme.outlineVariant)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { choosing = true }
                        .padding(start = 54.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.prayer_end_sound), style = MaterialTheme.typography.bodyLarge)
                        Text(reminderSoundLabel(sound), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A part of the settings: its title, and a line on what it does. */
@Composable
private fun SettingsHeading(title: String, note: String) {
    Column(Modifier.widthIn(max = MaxWidth).fillMaxWidth().padding(start = 8.dp, top = 20.dp, bottom = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val PrayerMethod.label: Int
    get() = when (this) {
        PrayerMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_mwl
        PrayerMethod.UMM_AL_QURA -> R.string.method_umm_al_qura
        PrayerMethod.EGYPTIAN -> R.string.method_egyptian
        PrayerMethod.KARACHI -> R.string.method_karachi
        PrayerMethod.DUBAI -> R.string.method_dubai
        PrayerMethod.KUWAIT -> R.string.method_kuwait
        PrayerMethod.QATAR -> R.string.method_qatar
        PrayerMethod.TURKEY -> R.string.method_turkey
        PrayerMethod.SINGAPORE -> R.string.method_singapore
        PrayerMethod.NORTH_AMERICA -> R.string.method_north_america
        PrayerMethod.MOON_SIGHTING_COMMITTEE -> R.string.method_moonsighting
        PrayerMethod.MOROCCO -> R.string.method_morocco
    }

private val AsrMadhab.label: Int
    get() = if (this == AsrMadhab.HANAFI) R.string.madhab_hanafi else R.string.madhab_shafi

private enum class CalculationDialog { Method, Madhab, Adjust }

/**
 * How the times are calculated: the method (by default the Moonsighting Committee's) and the Asr
 * school (by default the city's country's, [countryCode]) and the minutes added to or taken from each time. Each row opens its
 * choices.
 */
@Composable
private fun CalculationCard(countryCode: String, settings: PrayerSettings, onChange: (PrayerSettings) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var dialog by rememberSaveable { mutableStateOf<CalculationDialog?>(null) }
    val defaultMethod = PrayerDefaults.method(countryCode)
    val defaultMadhab = PrayerDefaults.madhab(countryCode)

    @Composable
    fun row(title: Int, value: String, onClick: () -> Unit) {
        Surface(onClick = onClick, color = Color.Transparent) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                    Text(value, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.ArrowDropDown, null, tint = scheme.onSurfaceVariant)
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        modifier = Modifier.widthIn(max = MaxWidth).fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            row(
                R.string.prayer_method,
                settings.method?.let { stringResource(it.label) }
                    ?: stringResource(R.string.prayer_auto, stringResource(defaultMethod.label)),
            ) { dialog = CalculationDialog.Method }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 12.dp))
            row(
                R.string.prayer_madhab,
                settings.madhab?.let { stringResource(it.label) }
                    ?: stringResource(R.string.prayer_auto, stringResource(defaultMadhab.label)),
            ) { dialog = CalculationDialog.Madhab }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 12.dp))
            val adjusted = Prayer.entries.filter { settings.adjustment(it) != 0 }
            row(
                R.string.prayer_adjust,
                if (adjusted.isEmpty()) stringResource(R.string.prayer_adjust_none)
                else adjusted.map { prayer -> stringResource(R.string.prayer_adjust_value, stringResource(prayer.label), signedMinutes(settings.adjustment(prayer))) }
                    .joinToString("، "),
            ) { dialog = CalculationDialog.Adjust }
        }
    }

    when (dialog) {
        CalculationDialog.Method -> ChoiceDialog(
            title = stringResource(R.string.prayer_method),
            options = listOf<PrayerMethod?>(null) + PrayerMethod.entries,
            selected = settings.method,
            label = { it?.let { method -> stringResource(method.label) } ?: stringResource(R.string.prayer_auto, stringResource(defaultMethod.label)) },
            // The default method is the same everywhere (لجنة رؤية الهلال), not the country's.
            note = { null },
            onSelect = { onChange(settings.copy(method = it)); dialog = null },
            onDismiss = { dialog = null },
        )
        CalculationDialog.Madhab -> ChoiceDialog(
            title = stringResource(R.string.prayer_madhab),
            options = listOf<AsrMadhab?>(null) + AsrMadhab.entries,
            selected = settings.madhab,
            label = { it?.let { madhab -> stringResource(madhab.label) } ?: stringResource(R.string.prayer_auto, stringResource(defaultMadhab.label)) },
            note = { if (it == null) stringResource(R.string.prayer_auto_note) else null },
            onSelect = { onChange(settings.copy(madhab = it)); dialog = null },
            onDismiss = { dialog = null },
        )
        CalculationDialog.Adjust -> AdjustDialog(settings, onChange, onDismiss = { dialog = null })
        null -> Unit
    }
}

/** "+٢" / "−٣": minutes added to or taken from a time. */
private fun signedMinutes(minutes: Int): String =
    (if (minutes > 0) "+" else "−") + uiDigits(kotlin.math.abs(minutes))

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    note: @Composable (T) -> String?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.selectableGroup().heightIn(max = 460.dp)) {
                items(options) { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = option == selected, onClick = { onSelect(option) }, role = Role.RadioButton)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(label(option), style = MaterialTheme.typography.bodyLarge)
                            note(option)?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Moves each time by whole minutes, up to [PrayerSettings.MAX_ADJUSTMENT] either way. */
@Composable
private fun AdjustDialog(settings: PrayerSettings, onChange: (PrayerSettings) -> Unit, onDismiss: () -> Unit) {
    var adjustments by remember { mutableStateOf(settings.adjustments) }
    val limit = PrayerSettings.MAX_ADJUSTMENT
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.prayer_adjust)) },
        text = {
            Column {
                Prayer.entries.forEach { prayer ->
                    val value = adjustments[prayer] ?: 0
                    fun set(minutes: Int) {
                        adjustments = (adjustments + (prayer to minutes.coerceIn(-limit, limit))).filterValues { it != 0 }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(prayer.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        val earlier = stringResource(R.string.prayer_minus_minute)
                        IconButton(
                            onClick = { set(value - 1) },
                            enabled = value > -limit,
                            modifier = Modifier.semantics { contentDescription = earlier },
                        ) {
                            Text("−", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = if (value == 0) uiDigits(0) else signedMinutes(value),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(44.dp),
                        )
                        IconButton(onClick = { set(value + 1) }, enabled = value < limit) {
                            Icon(Icons.Filled.Add, stringResource(R.string.prayer_plus_minute))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onChange(settings.copy(adjustments = adjustments)); onDismiss() }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { adjustments = emptyMap() }) { Text(stringResource(R.string.prayer_reset)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Before a city is picked: what the screen shows and the button that opens the city list. */
@Composable
private fun NoCity(onPick: () -> Unit, modifier: Modifier) {
    val palette = LocalDhikraPalette.current
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(88.dp).clip(CircleShape).background(palette.ornament.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PrayerIcon, null, tint = palette.ornamentText, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.prayer_pick_city), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.prayer_pick_city_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPick, shape = CircleShape) {
            Icon(Icons.Outlined.LocationOn, null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.prayer_choose_city))
        }
    }
}

/**
 * The cities the prayer times are available for, with a search field: the user picks their city
 * here instead of granting the location permission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CityPickerSheet(
    source: PrayerTimesSource,
    selectedId: String?,
    onSelect: (PrayerCity) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    // The search reads the bundled database: off the main thread.
    val cities by produceState(initialValue = emptyList<PrayerCity>(), query, source) {
        value = withContext(Dispatchers.IO) { source.search(query) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(
            text = stringResource(R.string.prayer_pick_city),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp),
        )
        Text(
            text = stringResource(R.string.prayer_pick_city_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 12.dp),
        )
        io.github.arcm111.dhikra.ui.components.SearchBox(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.prayer_search_city),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.navigationBarsPadding().heightIn(max = 480.dp),
        ) {
            if (cities.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.prayer_no_city),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(cities, key = { it.id }) { city ->
                val selected = city.id == selectedId
                Surface(
                    onClick = { onSelect(city) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) scheme.secondaryContainer else Color.Transparent,
                    modifier = Modifier.fillMaxWidth().semantics { this.selected = selected },
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(city.shownName, style = MaterialTheme.typography.titleSmall)
                            // Many cities share a name: the state / province tells them apart.
                            Text(
                                text = listOf(city.shownRegion, city.shownCountry).filter { it.isNotBlank() }.distinct()
                                    .joinToString(stringResource(R.string.list_separator)),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        if (selected) Icon(Icons.Filled.Check, null, tint = scheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * The first launch: a welcome asking for the user's city, which the prayer times and the day's
 * schedule follow. «اختيار المدينة» opens the city list ([onPick] with the city chosen). It cannot
 * be put off: the app's day is built on the city's prayer times, so it stays until a city is chosen
 * (closing the list comes back to it).
 */
@Composable
fun FirstCityDialog(source: PrayerTimesSource, onPick: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        CityPickerSheet(
            source = source,
            selectedId = null,
            onSelect = { city -> onPick(city.id) },
            onDismiss = { picking = false },
        )
        return
    }
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Outlined.LocationOn, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(R.string.first_city_title), textAlign = TextAlign.Center) },
        text = {
            Text(
                text = stringResource(R.string.first_city_text),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            Button(onClick = { picking = true }) { Text(stringResource(R.string.first_city_pick)) }
        },
        // Neither a tap outside nor back dismisses it.
        properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    )
}
