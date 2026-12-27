package io.github.arcm111.dhikra.ui.components

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.data.ItemType

/**
 * Line icons drawn on the same 24dp grid and with the same stroke weight as the Material icons,
 * so every glyph in the app (menus, buttons, badges) looks like one family.
 */
private fun lineIcon(name: String, vararg pathData: String, autoMirror: Boolean = false): ImageVector {
    // Same 24dp viewport as the Material icons; paths are stroked instead of filled.
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    )
    pathData.forEach { data ->
        builder.addPath(
            pathData = addPathNodes(data),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

/** Three rays above the horizon: a morning (Fajr) section. */
val FajrIcon: ImageVector = lineIcon(
    "DhikraFajr",
    "M3,19.5h18",
    "M7,19.5a5,5 0 0 1 10,0",
    "M12,6.2v2.4",
    "M5.6,9.1l1.7,1.7",
    "M18.4,9.1l-1.7,1.7",
    "M6,22h2.5",
    "M15.5,22H18",
)

/** Prayer niche with a hanging lamp. */
val PrayerIcon: ImageVector = lineIcon(
    "DhikraPrayer",
    "M5,21V11.5a7,7 0 0 1 14,0V21",
    "M3.2,21h17.6",
    "M12,5.6v1.9",
    "M9.9,7.5h4.2l-0.7,3.2h-2.8z",
    "M10.8,10.7v4.1",
)

/** Sun: daytime sections such as Duha. */
val SunIcon: ImageVector = lineIcon(
    "DhikraSun",
    "M12,16.4a4.4,4.4 0 1 0 0,-8.8 4.4,4.4 0 0 0 0,8.8z",
    "M12,2.4v2",
    "M12,19.6v2",
    "M2.4,12h2",
    "M19.6,12h2",
    "M5.2,5.2l1.4,1.4",
    "M17.4,17.4l1.4,1.4",
    "M5.2,18.8l1.4,-1.4",
    "M17.4,6.6l1.4,-1.4",
)

/** Mosque dome with a door, used for the default section badge. */
val MosqueIcon: ImageVector = lineIcon(
    "DhikraMosque",
    "M6,12.5a6,6 0 0 1 12,0",
    "M12,3.2v3.3",
    "M12,3.2a0.9,0.9 0 1 1 0.1,0",
    "M6,12.5V21",
    "M18,12.5V21",
    "M3.2,21h17.6",
    "M10,21v-4.2a2,2 0 0 1 4,0V21",
)

/** Kaaba silhouette: the pilgrimage section, and the qibla. */
val KaabaIcon: ImageVector = lineIcon(
    "DhikraKaaba",
    "M4.6,8.6L12,5l7.4,3.6v9.8L12,22l-7.4,-3.6z",
    "M4.6,8.6L12,12.2l7.4,-3.6",
    "M12,12.2V22",
    "M4.6,13.6L12,17.2l7.4,-3.6",
)

/**
 * A compass: its ring and a needle across it, the north half filled — the qibla compass's button.
 */
val CompassIcon: ImageVector = run {
    val builder = ImageVector.Builder(
        name = "DhikraCompass",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    val ink = SolidColor(Color.Black)
    // The ring.
    builder.addPath(
        pathData = addPathNodes("M12,2.8a9.2,9.2 0 1 1 -0.01,0z"),
        fill = null, stroke = ink, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round,
    )
    // The needle, tilted as on a compass at rest: the north half filled, the south half drawn.
    builder.addPath(pathData = addPathNodes("M15.6,8.4L13.3,13.3L10.7,10.7z"), fill = ink)
    builder.addPath(
        pathData = addPathNodes("M8.4,15.6L10.7,10.7L13.3,13.3z"),
        fill = null, stroke = ink, strokeLineWidth = 1.4f, strokeLineJoin = StrokeJoin.Round,
    )
    builder.build()
}

/** Crescent moon: a generic section. */
val CrescentIcon: ImageVector = lineIcon(
    "DhikraCrescent",
    "M15.4,3.3a8.7,8.7 0 1 0 4.6,14.2A7.6,7.6 0 0 1 15.4,3.3z",
)


/** Filled eight-pointed star (Rub el Hizb), used as the app mark. */
val StarOrnamentIcon: ImageVector = materialIcon("DhikraStar") {
    materialPath {
        moveTo(12f, 2.2f)
        lineTo(15.2f, 8.8f)
        lineTo(21.8f, 12f)
        lineTo(15.2f, 15.2f)
        lineTo(12f, 21.8f)
        lineTo(8.8f, 15.2f)
        lineTo(2.2f, 12f)
        lineTo(8.8f, 8.8f)
        close()
    }
}

/** A drop of water: purity (wudu). */
val DropIcon: ImageVector = lineIcon("DhikraDrop", "M12,3.5c3,4 6,7.4 6,10.8a6,6 0 0 1 -12,0c0,-3.4 3,-6.8 6,-10.8z")

/** A bowl with steam: food. */
val BowlIcon: ImageVector = lineIcon("DhikraBowl", "M4,12.5h16a8,8 0 0 1 -16,0z", "M9.5,4.5v4", "M14.5,4.5v4", "M12,3.5v4")

/** A shield: protection. */
val ShieldIcon: ImageVector = lineIcon("DhikraShield", "M12,3.2l7.5,3v5.6c0,4.6 -3.2,7.9 -7.5,9.6c-4.3,-1.7 -7.5,-5 -7.5,-9.6v-5.6z")

/** A cloud with rain: rain and nature. */
val RainIcon: ImageVector = lineIcon(
    "DhikraRain",
    "M7,15a4,4 0 1 1 0.9,-7.9a5,5 0 0 1 9.6,1.4a3.3,3.3 0 1 1 -0.5,6.5z",
    "M8.5,18l-1,2.5", "M12.5,18l-1,2.5", "M16.5,18l-1,2.5",
)

/** A cross of care: illness. */
val CareIcon: ImageVector = lineIcon("DhikraCare", "M9.5,4h5v5.5h5.5v5h-5.5v5.5h-5v-5.5h-5.5v-5h5.5z")

/** Two people: company and dealings. */
val PeopleIcon: ImageVector = lineIcon(
    "DhikraPeople",
    "M9,5.5a3,3 0 1 1 0,6a3,3 0 1 1 0,-6z",
    "M3.5,19.5c0.6,-3.4 2.8,-5.5 5.5,-5.5s4.9,2.1 5.5,5.5",
    "M16,6.5a2.5,2.5 0 1 1 0,5",
    "M17,14.3c2,0.6 3.2,2.5 3.5,5.2",
)

/** A road into the distance: travel. */
val RoadIcon: ImageVector = lineIcon("DhikraRoad", "M9,3.5l-4.5,17", "M15,3.5l4.5,17", "M12,5v2.5", "M12,10.5v3", "M12,16.5v3.5")

/** A house: the home. */
val HouseIcon: ImageVector = lineIcon("DhikraHouse", "M4,11l8,-6.5 8,6.5", "M6,9.5v10h12v-10", "M10.5,19.5v-5h3v5")

/** A family (a larger and a smaller figure, a heart above): family and occasions. */
val FamilyIcon: ImageVector = lineIcon(
    "DhikraFamily",
    "M8,8.5a2.5,2.5 0 1 1 0,5a2.5,2.5 0 1 1 0,-5z",
    "M3.5,20c0.5,-2.9 2.3,-4.6 4.5,-4.6s4,1.7 4.5,4.6",
    "M16.5,11.5a2,2 0 1 1 0,4a2,2 0 1 1 0,-4z",
    "M13.8,20c0.4,-1.9 1.5,-3 2.7,-3s2.3,1.1 2.7,3",
    "M16.5,8.8c-1.6,-1.2 -2.6,-2.1 -2.6,-3.2a1.3,1.3 0 0 1 2.6,-0.4a1.3,1.3 0 0 1 2.6,0.4c0,1.1 -1,2 -2.6,3.2z",
)

/** A bookmark ribbon, outlined: bookmark this page. */
val BookmarkIcon: ImageVector = lineIcon(
    "DhikraBookmark",
    "M7,3.5h10a1.2,1.2 0 0 1 1.2,1.2v15.8l-6.2,-4.2 -6.2,4.2v-15.8a1.2,1.2 0 0 1 1.2,-1.2z",
)

/** A bookmark ribbon, filled: this page is bookmarked. */
val BookmarkFilledIcon: ImageVector = materialIcon("DhikraBookmarkFilled") {
    materialPath {
        moveTo(7f, 3.5f)
        lineTo(17f, 3.5f)
        lineTo(18.2f, 4.7f)
        lineTo(18.2f, 20.5f)
        lineTo(12f, 16.3f)
        lineTo(5.8f, 20.5f)
        lineTo(5.8f, 4.7f)
        close()
    }
}

/** Ribbons stacked: the bookmarks. */
val BookmarksIcon: ImageVector = lineIcon(
    "DhikraBookmarks",
    "M8.5,6.5h9a1,1 0 0 1 1,1v13l-5.5,-3.7 -5.5,3.7v-13a1,1 0 0 1 1,-1z",
    "M5.5,16.5v-12a1,1 0 0 1 1,-1h8.5",
)

/** A sound's waves: listening to the recitation another app plays. */
val ListenIcon: ImageVector = lineIcon(
    "DhikraListen",
    "M4,10v4",
    "M8,7v10",
    "M12,4v16",
    "M16,7v10",
    "M20,10v4",
)

/** An index's lines: the surahs' list. */
val IndexIcon: ImageVector = lineIcon(
    "DhikraIndex",
    "M9,6.5h11",
    "M9,12h11",
    "M9,17.5h11",
    "M4.5,6.5h0.5",
    "M4.5,12h0.5",
    "M4.5,17.5h0.5",
    autoMirror = true,
)

/** Filled rounded square: stops a sound being played. */
val StopIcon: ImageVector = materialIcon("DhikraStop") {
    materialPath {
        moveTo(8f, 6f)
        horizontalLineTo(16f)
        quadTo(18f, 6f, 18f, 8f)
        verticalLineTo(16f)
        quadTo(18f, 18f, 16f, 18f)
        horizontalLineTo(8f)
        quadTo(6f, 18f, 6f, 16f)
        verticalLineTo(8f)
        quadTo(6f, 6f, 8f, 6f)
        close()
    }
}

/** Open mushaf with ayah marks. */
val QuranIcon: ImageVector = lineIcon(
    "DhikraQuran",
    "M12,6.4C10,4.9 7.4,4.4 4.4,4.7V18c3,-0.3 5.6,0.2 7.6,1.7 2,-1.5 4.6,-2 7.6,-1.7V4.7C16.6,4.4 14,4.9 12,6.4z",
    "M12,6.4V19.7",
    "M6.6,8.6h2.4",
    "M6.6,12.2h2.4",
    "M15,8.6h2.4",
    "M15,12.2h2.4",
)

/** Two cupped hands raised in supplication. */
val PrayingHandsIcon: ImageVector = lineIcon(
    "DhikraDua",
    "M12,21c-3.2,0 -5.6,-2.6 -5.6,-5.8V10a1.4,1.4 0 0 1 2.8,0v4",
    "M12,21c3.2,0 5.6,-2.6 5.6,-5.8V10a1.4,1.4 0 0 0 -2.8,0v4",
    "M9.2,10.6V5.4a1.4,1.4 0 0 1 2.8,0v5",
    "M12,10.4V4.6a1.4,1.4 0 0 1 2.8,0v6",
)

/** Rolled parchment scroll. */
val ScrollIcon: ImageVector = lineIcon(
    "DhikraScroll",
    "M6.4,4.4h9.6a2,2 0 0 1 2,2v11.8a1.6,1.6 0 0 0 3.2,0V7",
    "M6.4,4.4a2,2 0 0 0 -2,2v12.4a1.6,1.6 0 0 0 1.6,1.6h11.2",
    "M8.4,9h6.4",
    "M8.4,12.4h6.4",
    "M8.4,15.8h4",
)

/** Loop of a misbaha (prayer beads). */
val BeadsIcon: ImageVector = lineIcon(
    "DhikraBeads",
    "M12,3.6a8.4,8.4 0 1 0 0.1,0",
    "M12,20.4v2.2",
    "M12,1.4a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0,-2.4",
    "M6.2,5.2a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0,-2.4",
    "M17.8,5.2a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0,-2.4",
    "M3.4,12a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0,-2.4",
    "M20.6,12a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0,-2.4",
)

/** Books side by side, the last one leaning: the library of texts. */
/** A calendar page with today marked: the day view's «اليوم» tab. */
val TodayIcon: ImageVector = lineIcon(
    "DhikraToday",
    "M5.5,5.5h13a2,2 0 0 1 2,2v11a2,2 0 0 1 -2,2h-13a2,2 0 0 1 -2,-2v-11a2,2 0 0 1 2,-2z",
    "M8,3.5v4",
    "M16,3.5v4",
    "M3.5,10.5h17",
    "M12,13.6a1.9,1.9 0 1 1 0,3.8a1.9,1.9 0 1 1 0,-3.8z",
)

/** A checklist, two steps ticked and one to go: the program and its sections. */
val ProgramIcon: ImageVector = lineIcon(
    "DhikraProgram",
    "M3.8,6.6l1.6,1.6 2.8,-2.9",
    "M11,7h9",
    "M3.8,12.6l1.6,1.6 2.8,-2.9",
    "M11,13h9",
    "M6,17.7a1.3,1.3 0 1 1 0,2.6a1.3,1.3 0 1 1 0,-2.6z",
    "M11,19h9",
    autoMirror = true,
)

/** A digital tasbih — a round counter with its screen and button: the daily counter's tab. */
val CounterIcon: ImageVector = lineIcon(
    "DhikraCounter",
    "M12,4.8a7.6,7.6 0 1 1 0,15.2a7.6,7.6 0 1 1 0,-15.2z",
    "M12,2.4v2.4",
    "M8.8,8.6h6.4a0.8,0.8 0 0 1 0.8,0.8v2.2a0.8,0.8 0 0 1 -0.8,0.8h-6.4a0.8,0.8 0 0 1 -0.8,-0.8v-2.2a0.8,0.8 0 0 1 0.8,-0.8z",
    "M12,15a1.3,1.3 0 1 1 0,2.6a1.3,1.3 0 1 1 0,-2.6z",
)

private const val HEART = "M12,20.2s-7.6,-4.6 -7.6,-10.3a4.3,4.3 0 0 1 7.6,-2.7a4.3,4.3 0 0 1 7.6,2.7c0,5.7 -7.6,10.3 -7.6,10.3z"

/** A heart: the favourites' tab, and a text not marked yet. */
val FavouriteIcon: ImageVector = lineIcon("DhikraFavourite", HEART)

/** A filled heart: a text or group marked as a favourite. */
val FavouriteFilledIcon: ImageVector = ImageVector.Builder(
    name = "DhikraFavouriteFilled",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(HEART),
    fill = SolidColor(Color.Black),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 1.8f,
    strokeLineJoin = StrokeJoin.Round,
).build()

/** A clipboard with its to-do lines: a task step (something to do rather than read). */
/**
 * A section of the program: a card with its title bar and its steps on a little timeline, the way
 * a section opens.
 */
val SectionIcon: ImageVector = lineIcon(
    "DhikraSection",
    "M5.5,3.8h13a2,2 0 0 1 2,2v12.4a2,2 0 0 1 -2,2h-13a2,2 0 0 1 -2,-2v-12.4a2,2 0 0 1 2,-2z",
    "M3.5,8.4h17",
    "M7.6,12.2v4.2",
    "M7.6,11.9v0.1",
    "M7.6,16.6v0.1",
    "M10.6,12h6.8",
    "M10.6,16.6h4.6",
    autoMirror = true,
)

/** A house: the home tab, what to do now. */
val HomeIcon: ImageVector = lineIcon(
    "DhikraHome",
    "M3.8,10.8l8.2,-6.8 8.2,6.8",
    "M6,9.2v9.8a1,1 0 0 0 1,1h3.4v-5.2h3.2v5.2h3.4a1,1 0 0 0 1,-1v-9.8",
)

/** A bell struck through: no alert set. */
val BellOffIcon: ImageVector = lineIcon(
    "DhikraBellOff",
    "M12,4.2a5,5 0 0 1 5,5v3.6l1.6,2.6h-13.2l1.6,-2.6v-3.6a5,5 0 0 1 5,-5z",
    "M10.2,18.4a1.9,1.9 0 0 0 3.6,0",
    "M4.6,4.6l14.8,14.8",
)

/** Lines of falling length with an arrow down beside them: the order a list is in. */
val SortIcon: ImageVector = lineIcon(
    "DhikraSort",
    "M4,6h9",
    "M4,12h6",
    "M4,18h3",
    "M17,5v14",
    "M14,16l3,3 3,-3",
)

/** A page laid out in empty blocks, a title over two columns: the templates new sections start from. */
val TemplatesIcon: ImageVector = lineIcon(
    "DhikraTemplates",
    "M5,4h14a1,1 0 0 1 1,1v2.8a1,1 0 0 1 -1,1h-14a1,1 0 0 1 -1,-1v-2.8a1,1 0 0 1 1,-1z",
    "M5,12.2h5a1,1 0 0 1 1,1v5.8a1,1 0 0 1 -1,1h-5a1,1 0 0 1 -1,-1v-5.8a1,1 0 0 1 1,-1z",
    "M14.6,13h5.4",
    "M14.6,16.1h5.4",
    "M14.6,19.2h3.2",
    autoMirror = true,
)

/** A funnel: choosing which items a list shows. */
val FilterIcon: ImageVector = lineIcon("DhikraFilter", "M4,5h16l-6.2,7.4v6.1l-3.6,-2.2v-3.9z")

/** A microphone on its stand: listening to what is said around the phone. */
val MicIcon: ImageVector = lineIcon(
    "DhikraMic",
    "M12,3a3,3 0 0 1 3,3v5a3,3 0 0 1 -6,0v-5a3,3 0 0 1 3,-3z",
    "M6,11a6,6 0 0 0 12,0",
    "M12,17v4",
    "M9,21h6",
)

/** A bell with a small star beside it: a reminder of the random reminders (an ayah sent now and then). */
val ReminderIcon: ImageVector = lineIcon(
    "DhikraReminder",
    "M11,5a5,5 0 0 1 5,5v3.5l1.6,2.6h-13.2l1.6,-2.6v-3.5a5,5 0 0 1 5,-5z",
    "M9,18.6a2,2 0 0 0 4,0",
    "M11,3.2v1.8",
    "M19,2.8l0.7,1.5 1.5,0.7 -1.5,0.7 -0.7,1.5 -0.7,-1.5 -1.5,-0.7 1.5,-0.7z",
)

/** One card with its lines: a single text, as opposed to a group of them. */
val SingleItemIcon: ImageVector = lineIcon(
    "DhikraSingleItem",
    "M7,3.5h10a2,2 0 0 1 2,2v13a2,2 0 0 1 -2,2h-10a2,2 0 0 1 -2,-2v-13a2,2 0 0 1 2,-2z",
    "M8.5,8.5h7",
    "M8.5,12h7",
    "M8.5,15.5h4",
)

val TaskIcon: ImageVector = lineIcon(
    "DhikraTask",
    "M7.8,4.6h8.4a1.6,1.6 0 0 1 1.6,1.6v12.9a1.6,1.6 0 0 1 -1.6,1.6h-8.4a1.6,1.6 0 0 1 -1.6,-1.6v-12.9a1.6,1.6 0 0 1 1.6,-1.6z",
    "M9.6,3.2h4.8v2.8h-4.8z",
    "M9.4,10.4h5.2",
    "M9.4,13.8h5.2",
    "M9.4,17.2h3.2",
)

/** A triangle with an exclamation mark: a section's warning. */
val WarningIcon: ImageVector = lineIcon(
    "DhikraWarning",
    "M10.6,4.6a1.6,1.6 0 0 1 2.8,0l7.4,13a1.6,1.6 0 0 1 -1.4,2.4h-14.8a1.6,1.6 0 0 1 -1.4,-2.4z",
    "M12,9.6v4.4",
    "M12,16.9v0.1",
)

/** A circle with an exclamation mark: something important in a section. */
val ImportantIcon: ImageVector = lineIcon(
    "DhikraImportant",
    "M12,3.5a8.5,8.5 0 1 1 0,17a8.5,8.5 0 1 1 0,-17z",
    "M12,7.6v5.6",
    "M12,16.2v0.1",
)

/** A circle with an "i": something to know in a section. */
val InfoIcon: ImageVector = lineIcon(
    "DhikraInfo",
    "M12,3.5a8.5,8.5 0 1 1 0,17a8.5,8.5 0 1 1 0,-17z",
    "M12,10.8v5.6",
    "M12,7.7v0.1",
)

val LibraryIcon: ImageVector = lineIcon(
    "DhikraLibrary",
    "M4.4,4.5h3.6V20H4.4z",
    "M10,6.5h3.6V20H10z",
    "M15.6,8.1l3.4,-0.9 3,11.6 -3.4,0.9z",
    "M4.4,8.2H8",
    "M10,10H13.6",
)

/** Circle with a check mark: a task. */
val CheckCircleIcon: ImageVector = lineIcon(
    "DhikraCheckCircle",
    "M21,12a9,9 0 1 1 -18,0 9,9 0 0 1 18,0z",
    "M7.8,12.2l2.8,2.8 5.6,-5.6",
)

/** Sparkles, used for celebrations ("تقبّل الله منك"). */
val SparkleIcon: ImageVector = lineIcon(
    "DhikraSparkle",
    "M12,3l1.9,5.1 5.1,1.9 -5.1,1.9 -1.9,5.1 -1.9,-5.1 -5.1,-1.9 5.1,-1.9z",
    "M18.6,15.4l0.7,1.9 1.9,0.7 -1.9,0.7 -0.7,1.9 -0.7,-1.9 -1.9,-0.7 1.9,-0.7z",
)

/** Four outward arrows: expand to full screen. */
val ExpandIcon: ImageVector = lineIcon(
    "DhikraExpand",
    "M9,4H4v5",
    "M4,4l6,6",
    "M15,4h5v5",
    "M20,4l-6,6",
    "M9,20H4v-5",
    "M4,20l6,-6",
    "M15,20h5v-5",
    "M20,20l-6,-6",
)

/** Curved arrow going back one step; mirrored in right-to-left layouts. */
val UndoIcon: ImageVector = lineIcon(
    "DhikraUndo",
    "M8.5,14.5L4,10l4.5,-4.5",
    "M4,10h10a5.5,5.5 0 0 1 0,11h-3",
    autoMirror = true,
)

/** A tag/note glyph, used next to user notes. */
val NoteIcon: ImageVector = lineIcon(
    "DhikraNote",
    "M4,5.2A1.6,1.6 0 0 1 5.6,3.6h12.8A1.6,1.6 0 0 1 20,5.2v8.8a1.6,1.6 0 0 1 -1.6,1.6H9.4L4.8,20.2a0.6,0.6 0 0 1 -0.8,-0.5z",
    "M8,8.4h8",
    "M8,11.6h5",
)

/** Icon representing what kind of content an item holds. */
val ItemType.icon: ImageVector
    get() = when (this) {
        ItemType.QURAN -> QuranIcon
        ItemType.DUA -> PrayingHandsIcon
        ItemType.DHIKR -> BeadsIcon
        ItemType.TASK -> TaskIcon
        ItemType.HEADING -> StarOrnamentIcon
        ItemType.NOTICE -> InfoIcon
    }

/**
 * Maps the emoji a user picked for a section (stored in the program file, so it stays portable)
 * onto the matching line icon. Unknown emoji fall back to the mosque mark.
 */
fun sectionIcon(emoji: String): ImageVector = when (emoji) {
    "🌙" -> CrescentIcon
    "☀️", "🌕" -> SunIcon
    "🕌", "🏠", "🛐" -> MosqueIcon
    "🕋" -> KaabaIcon
    "📖" -> QuranIcon
    "📿" -> BeadsIcon
    "🤲" -> PrayingHandsIcon
    "📜" -> ScrollIcon
    "✅" -> CheckCircleIcon
    "🌅", "🌄" -> FajrIcon
    "⭐", "🌟", "✨", "۞" -> CrescentIcon
    else -> MosqueIcon
}

/** Icons offered by the section editor. The emoji key is what gets saved in the program file. */
val SectionIconChoices: List<Pair<String, ImageVector>> = listOf(
    "🕌" to MosqueIcon,
    "🌅" to FajrIcon,
    "🌙" to CrescentIcon,
    "☀️" to SunIcon,
    "📖" to QuranIcon,
    "📿" to BeadsIcon,
    "🤲" to PrayingHandsIcon,
    "📜" to ScrollIcon,
    "🕋" to KaabaIcon,
    "✅" to CheckCircleIcon,
)

/** A globe: its rim, a meridian, the equator and two parallels — another place in the world. */
val GlobeIcon: ImageVector = run {
    val builder = ImageVector.Builder(
        name = "DhikraGlobe",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    val ink = SolidColor(Color.Black)
    builder.addPath(
        pathData = addPathNodes("M12,2.8a9.2,9.2 0 1 1 -0.01,0z"),
        fill = null, stroke = ink, strokeLineWidth = 1.7f, strokeLineJoin = StrokeJoin.Round,
    )
    builder.addPath(
        pathData = addPathNodes("M12,2.8C8.4,5.8 8.4,18.2 12,21.2C15.6,18.2 15.6,5.8 12,2.8z"),
        fill = null, stroke = ink, strokeLineWidth = 1.4f, strokeLineJoin = StrokeJoin.Round,
    )
    builder.addPath(pathData = addPathNodes("M2.8,12H21.2"), fill = null, stroke = ink, strokeLineWidth = 1.4f)
    builder.addPath(pathData = addPathNodes("M4.3,7.6H19.7M4.3,16.4H19.7"), fill = null, stroke = ink, strokeLineWidth = 1.2f)
    builder.build()
}

/** A road running away from the eye: its two edges closing in, and its middle line in dashes — aligning on the streets. */
val StreetIcon: ImageVector = run {
    val builder = ImageVector.Builder(
        name = "DhikraStreet",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    val ink = SolidColor(Color.Black)
    builder.addPath(
        pathData = addPathNodes("M4.5,21.5L9.6,2.5M19.5,21.5L14.4,2.5"),
        fill = null, stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round,
    )
    builder.addPath(
        pathData = addPathNodes("M12,3.5V6M12,9V12.5M12,15.8V20.5"),
        fill = null, stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round,
    )
    builder.build()
}
