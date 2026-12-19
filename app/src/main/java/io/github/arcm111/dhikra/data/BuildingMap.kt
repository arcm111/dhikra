package io.github.arcm111.dhikra.data

import androidx.annotation.WorkerThread
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A point on the Earth (degrees). */
data class LatLon(val latitude: Double, val longitude: Double)

/** A street near the user: its [name], its line, and its [kind] (OpenStreetMap's highway: "residential" …; "" unknown). */
data class Street(val name: String, val points: List<LatLon>, val kind: String = "")

/** The buildings around [center] (each its outline, closed) and the named streets among them. */
data class BuildingArea(val center: LatLon, val buildings: List<List<LatLon>>, val streets: List<Street>)

/**
 * Finding the user's building, to read a wall's direction from it: a postcode or address to a point
 * (postcodes.io for UK postcodes, OpenStreetMap's Nominatim elsewhere), then the building outlines
 * and streets around it (OpenStreetMap, through Overpass). Online, only while a place is set up;
 * the requests name the app (as the services ask), nothing of the user beyond what was typed.
 */
object BuildingMap {
    private const val USER_AGENT = "Dhikra/1.1 (+https://github.com/arcm111/dhikra)"

    /** How far round the point the buildings are fetched (m), and the streets. */
    const val BUILDINGS_RADIUS_M = 150
    private const val STREETS_RADIUS_M = 220

    /**
     * Where [query] (a postcode, or an address) is, in [countryCode]'s country (ISO, e.g. "GB"),
     * or null when nothing is found. Throws [IOException] without a connection.
     */
    @WorkerThread
    fun locate(query: String, countryCode: String?): LatLon? {
        val text = query.trim()
        if (text.isEmpty()) return null
        if (countryCode.equals("GB", ignoreCase = true) && UK_POSTCODE.matches(text)) {
            runCatching { parsePostcodesIo(get("https://api.postcodes.io/postcodes/" + enc(text.replace(" ", "")))) }
                .getOrNull()?.let { return it }
        }
        val country = countryCode?.takeIf { it.isNotBlank() }?.let { "&countrycodes=" + enc(it.lowercase()) }.orEmpty()
        return parseNominatim(get("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=" + enc(text) + country))
    }

    /** The public Overpass servers, tried in turn (the main one is often full). */
    private val OVERPASS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
    )

    /** Every Overpass server answered, but none could take the request now (busy). */
    class BusyException : IOException("map servers busy")

    /**
     * The buildings and streets round [center], from the first Overpass server to answer with data.
     * Throws [BusyException] when they all answered but were full, [IOException] without a connection.
     */
    @WorkerThread
    fun around(center: LatLon): BuildingArea {
        val at = "${center.latitude},${center.longitude}"
        val query = "[out:json][timeout:25];(" +
            "way[\"building\"](around:$BUILDINGS_RADIUS_M,$at);" +
            "way[\"highway\"][\"name\"](around:$STREETS_RADIUS_M,$at););out geom;"
        return parseOverpass(overpass(query), center)
    }

    /**
     * Every road round [center] (within [radiusM]), named or not — not paths or tracks: their lines,
     * a name where they have one. Throws [IOException] without a connection, [BusyException].
     */
    @WorkerThread
    fun roadsAround(center: LatLon, radiusM: Int = ROADS_RADIUS_M): List<Street> {
        val at = "${center.latitude},${center.longitude}"
        val kinds = "motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service|road|pedestrian"
        val query = "[out:json][timeout:25];way[\"highway\"~\"^($kinds)(_link)?$\"](around:$radiusM,$at);out geom;"
        val elements = JSONObject(overpass(query)).optJSONArray("elements") ?: JSONArray()
        val roads = mutableListOf<Street>()
        for (i in 0 until elements.length()) {
            val e = elements.getJSONObject(i)
            if (e.optString("type") != "way") continue
            val geometry = e.optJSONArray("geometry") ?: continue
            val points = List(geometry.length()) { j -> geometry.getJSONObject(j).let { LatLon(it.getDouble("lat"), it.getDouble("lon")) } }
            val tags = e.optJSONObject("tags")
            if (points.size >= 2) roads += Street(tags?.optString("name").orEmpty(), points, tags?.optString("highway").orEmpty())
        }
        return roads
    }

    /** How far round the user the roads are fetched for the indoor compass's map (m). */
    const val ROADS_RADIUS_M = 300

    /**
     * The buildings and roads round [center] (within [radiusM]) in one request, for the indoor
     * compass's map: the buildings' outlines, and every road (as [roadsAround]). Throws
     * [IOException] without a connection, [BusyException].
     */
    @WorkerThread
    fun areaAround(center: LatLon, radiusM: Int = AREA_RADIUS_M): BuildingArea {
        val at = "${center.latitude},${center.longitude}"
        val kinds = "motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service|road|pedestrian"
        val query = "[out:json][timeout:25];(" +
            "way[\"highway\"~\"^($kinds)(_link)?$\"](around:$radiusM,$at);" +
            "way[\"building\"](around:$radiusM,$at););out geom;"
        val elements = JSONObject(overpass(query)).optJSONArray("elements") ?: JSONArray()
        val buildings = mutableListOf<List<LatLon>>()
        val roads = mutableListOf<Street>()
        for (i in 0 until elements.length()) {
            val e = elements.getJSONObject(i)
            if (e.optString("type") != "way") continue
            val geometry = e.optJSONArray("geometry") ?: continue
            val points = List(geometry.length()) { j -> geometry.getJSONObject(j).let { LatLon(it.getDouble("lat"), it.getDouble("lon")) } }
            val tags = e.optJSONObject("tags")
            when {
                tags?.has("building") == true -> if (points.size >= 3) buildings += points
                points.size >= 2 -> roads += Street(tags?.optString("name").orEmpty(), points, tags?.optString("highway").orEmpty())
            }
        }
        return BuildingArea(center, buildings, roads)
    }

    /** How far round the user the indoor compass's map is fetched (m): past its edge at its widest. */
    const val AREA_RADIUS_M = 350

    /** An Overpass [query]'s answer (JSON), from the first server that gives one. */
    private fun overpass(query: String): String {
        // The servers in turn, but not waiting on a slow one: one that has not answered within
        // [HEDGE_MS] has the next asked beside it (a full one, at once); the first data wins.
        var answered = false
        var last: IOException? = null
        val pool = java.util.concurrent.Executors.newFixedThreadPool(OVERPASS.size)
        val replies = java.util.concurrent.ExecutorCompletionService<String>(pool)
        try {
            var started = 0
            var finished = 0
            while (finished < OVERPASS.size) {
                if (started < OVERPASS.size) {
                    val server = OVERPASS[started++]
                    replies.submit { post(server, "data=" + enc(query)) }
                }
                val reply = if (started < OVERPASS.size) {
                    replies.poll(HEDGE_MS, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                } else {
                    replies.take()
                }
                finished++
                try {
                    val body = reply.get()
                    answered = true
                    // A full server answers with a page of text, not data: on to the next.
                    if (body.trimStart().startsWith("{")) return body
                } catch (e: java.util.concurrent.ExecutionException) {
                    (e.cause as? IOException)?.let { last = it }
                }
            }
        } finally {
            pool.shutdownNow()
        }
        throw if (answered) BusyException() else last ?: IOException("no server")
    }

    /** How long a server is waited on alone before the next is asked too (ms). */
    private const val HEDGE_MS = 6_000L

    /** A UK postcode, with or without its space ("M1 1AE", "SW1A1AA"). */
    private val UK_POSTCODE = Regex("^[A-Za-z]{1,2}\\d[A-Za-z\\d]?\\s*\\d[A-Za-z]{2}$")

    fun parsePostcodesIo(json: String): LatLon? {
        val result = JSONObject(json).optJSONObject("result") ?: return null
        if (result.isNull("latitude") || result.isNull("longitude")) return null
        return LatLon(result.getDouble("latitude"), result.getDouble("longitude"))
    }

    fun parseNominatim(json: String): LatLon? {
        val first = JSONArray(json).optJSONObject(0) ?: return null
        return LatLon(first.getString("lat").toDouble(), first.getString("lon").toDouble())
    }

    fun parseOverpass(json: String, center: LatLon): BuildingArea {
        val elements = JSONObject(json).optJSONArray("elements") ?: JSONArray()
        val buildings = mutableListOf<List<LatLon>>()
        val streets = mutableListOf<Street>()
        for (i in 0 until elements.length()) {
            val e = elements.getJSONObject(i)
            if (e.optString("type") != "way") continue
            val geometry = e.optJSONArray("geometry") ?: continue
            val points = List(geometry.length()) { j ->
                geometry.getJSONObject(j).let { LatLon(it.getDouble("lat"), it.getDouble("lon")) }
            }
            if (points.size < 2) continue
            val tags = e.optJSONObject("tags")
            when {
                tags?.has("building") == true && points.size >= 3 -> buildings += points
                tags?.has("highway") == true -> tags.optString("name").takeIf { it.isNotBlank() }?.let { streets += Street(it, points) }
            }
        }
        return BuildingArea(center, buildings, streets)
    }

    /** The bearing along a wall from [from] to [to] (degrees from true north). */
    fun wallBearing(from: LatLon, to: LatLon): Double =
        QiblaMath.project(from.latitude, from.longitude, to.latitude, to.longitude).bearing

    /** The point [metres] from [from] along [bearing] (degrees from true north), the short way. */
    fun destination(from: LatLon, bearing: Double, metres: Double): LatLon {
        val d = metres / (QiblaMath.EARTH_RADIUS_KM * 1000)
        val t = Math.toRadians(bearing)
        val lat1 = Math.toRadians(from.latitude)
        val lon1 = Math.toRadians(from.longitude)
        val lat2 = kotlin.math.asin(kotlin.math.sin(lat1) * kotlin.math.cos(d) + kotlin.math.cos(lat1) * kotlin.math.sin(d) * kotlin.math.cos(t))
        val lon2 = lon1 + kotlin.math.atan2(
            kotlin.math.sin(t) * kotlin.math.sin(d) * kotlin.math.cos(lat1),
            kotlin.math.cos(d) - kotlin.math.sin(lat1) * kotlin.math.sin(lat2),
        )
        return LatLon(Math.toDegrees(lat2), Math.toDegrees(lon2))
    }

    /** A wall's length (m). */
    fun wallLength(from: LatLon, to: LatLon): Double =
        QiblaMath.project(from.latitude, from.longitude, to.latitude, to.longitude).distanceKm * 1000

    private fun enc(text: String): String = URLEncoder.encode(text, "UTF-8")

    private fun get(url: String): String = request(url, null)

    private fun post(url: String, form: String): String = request(url, form)

    private fun request(url: String, form: String?): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            // A server that cannot be reached is passed over quickly; one that answers may take a
            // while over a whole neighbourhood.
            connection.connectTimeout = 8_000
            connection.readTimeout = 45_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            if (form != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(form.toByteArray()) }
            }
            val code = connection.responseCode
            // A postcode unknown to postcodes.io answers 404 with JSON: read it all the same (a busy
            // Overpass server's 502/429 page too — told apart by not being data).
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream ?: throw IOException("HTTP $code")
            return stream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
