package io.github.arcm111.dhikra.data

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Qibla
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * The qibla, worked out offline: its direction from a place (the great circle to the Kaaba), and
 * the sun's — to check a compass by, or to do without one.
 */
object QiblaMath {

    /** The Kaaba (degrees). */
    const val KAABA_LATITUDE = 21.4224779
    const val KAABA_LONGITUDE = 39.8251832

    /** The qibla from ([latitude], [longitude]): degrees clockwise from true north, 0 until 360. */
    fun bearing(latitude: Double, longitude: Double): Double =
        normalize(Qibla(Coordinates(latitude, longitude)).direction)

    /** The Earth's mean radius (km). */
    const val EARTH_RADIUS_KM = 6371.0088

    /**
     * Where ([latitude], [longitude]) lies seen from ([fromLatitude], [fromLongitude]): its
     * [bearing] (degrees clockwise from true north, the start of the shortest way there) and its
     * [distanceKm] along that way. Drawn from the centre at that angle and distance, the world is
     * the azimuthal equidistant map: every straight line from the centre the true way to a place.
     */
    data class Projected(val bearing: Double, val distanceKm: Double)

    fun project(fromLatitude: Double, fromLongitude: Double, latitude: Double, longitude: Double): Projected {
        val lat1 = rad(fromLatitude)
        val lat2 = rad(latitude)
        val dLon = rad(longitude - fromLongitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = normalize(deg(atan2(y, x)))
        // The angle between them at the Earth's centre (haversine: steady for small and large).
        val h = sin((lat2 - lat1) / 2).let { it * it } + cos(lat1) * cos(lat2) * sin(dLon / 2).let { it * it }
        val angle = 2 * asin(kotlin.math.sqrt(h.coerceIn(0.0, 1.0)))
        return Projected(bearing, angle * EARTH_RADIUS_KM)
    }

    /** How far the Kaaba is from ([latitude], [longitude]), the shortest way (km). */
    fun distanceToKaaba(latitude: Double, longitude: Double): Double =
        project(latitude, longitude, KAABA_LATITUDE, KAABA_LONGITUDE).distanceKm

    /** Where the sun is in the sky: [azimuth] clockwise from true north, [elevation] above the horizon (degrees). */
    data class SunPosition(val azimuth: Double, val elevation: Double)

    /**
     * The sun at ([latitude], [longitude]) at the moment [millis] (UTC epoch), by NOAA's solar
     * equations (within a tenth of a degree, refraction near the horizon aside).
     */
    fun sun(latitude: Double, longitude: Double, millis: Long): SunPosition {
        val julianDay = millis / 86_400_000.0 + 2_440_587.5
        val t = (julianDay - 2_451_545.0) / 36_525.0
        val meanLongitude = normalize(280.46646 + t * (36_000.76983 + t * 0.0003032))
        val meanAnomaly = 357.52911 + t * (35_999.05029 - 0.0001537 * t)
        val eccentricity = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val m = rad(meanAnomaly)
        val center = sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * m) * (0.019993 - 0.000101 * t) + sin(3 * m) * 0.000289
        val trueLongitude = meanLongitude + center
        val omega = 125.04 - 1934.136 * t
        val apparentLongitude = trueLongitude - 0.00569 - 0.00478 * sin(rad(omega))
        val meanObliquity = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliquity = meanObliquity + 0.00256 * cos(rad(omega))
        val declination = deg(asin(sin(rad(obliquity)) * sin(rad(apparentLongitude))))
        val y = tan(rad(obliquity / 2)).let { it * it }
        val l0 = rad(meanLongitude)
        // The equation of time (minutes).
        val equationOfTime = 4 * deg(
            y * sin(2 * l0) - 2 * eccentricity * sin(m) + 4 * eccentricity * y * sin(m) * cos(2 * l0) -
                0.5 * y * y * sin(4 * l0) - 1.25 * eccentricity * eccentricity * sin(2 * m)
        )
        val minutesUtc = Math.floorMod(millis, 86_400_000L) / 60_000.0
        val trueSolarTime = Math.floorMod((minutesUtc + equationOfTime + 4 * longitude).let { (it * 1000).toLong() }, 1_440_000L) / 1000.0
        val hourAngle = trueSolarTime / 4 - 180
        val lat = rad(latitude)
        val dec = rad(declination)
        val cosZenith = (sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(rad(hourAngle))).coerceIn(-1.0, 1.0)
        val zenith = acos(cosZenith)
        val azimuth = if (abs(sin(zenith)) < 1e-9) 0.0 else {
            val cosAzimuth = ((sin(lat) * cos(zenith) - sin(dec)) / (cos(lat) * sin(zenith))).coerceIn(-1.0, 1.0)
            val a = deg(acos(cosAzimuth))
            if (hourAngle > 0) normalize(a + 180) else normalize(540 - a)
        }
        return SunPosition(azimuth, 90 - deg(zenith))
    }

    /**
     * The moments of the day [day] (`yyyy-MM-dd` in [zone]) when the sun's direction lines up with
     * the qibla from ([latitude], [longitude]): [toward] — the sun straight ahead when facing the
     * qibla — and [shadow] — the sun behind, a standing thing's shadow pointing to it. Each only
     * while the sun is at least [minElevation] up; null when it does not come that day.
     */
    data class SunAlignment(val toward: Long?, val shadow: Long?)

    fun sunAlignment(latitude: Double, longitude: Double, day: String, zone: TimeZone, minElevation: Double = 5.0): SunAlignment {
        val (y, mo, d) = day.split("-").map(String::toInt)
        val start = Calendar.getInstance(zone).apply { clear(); set(y, mo - 1, d, 0, 0, 0) }.timeInMillis
        val qibla = bearing(latitude, longitude)
        return SunAlignment(
            toward = crossing(latitude, longitude, start, qibla, minElevation),
            shadow = crossing(latitude, longitude, start, normalize(qibla + 180), minElevation),
        )
    }

    /** When, in the day from [start], the sun's azimuth passes [target] with the sun up; to the second. */
    private fun crossing(latitude: Double, longitude: Double, start: Long, target: Double, minElevation: Double): Long? {
        fun gap(millis: Long) = signedDelta(sun(latitude, longitude, millis).azimuth, target)
        val step = 60_000L
        var previous = gap(start)
        var t = start
        while (t < start + 86_400_000L) {
            val next = t + step
            val g = gap(next)
            // A sign change by a small step (not the jump from +180 to −180 on the far side); the
            // sun's azimuth grows or, nearer the equator than the sun, may shrink.
            if ((previous <= 0) != (g <= 0) && abs(g - previous) < 90) {
                val rising = previous <= 0
                var lo = t
                var hi = next
                repeat(20) {
                    val mid = (lo + hi) / 2
                    if ((gap(mid) <= 0) == rising) lo = mid else hi = mid
                }
                if (sun(latitude, longitude, hi).elevation >= minElevation) return hi
            }
            previous = g
            t = next
        }
        return null
    }

    /** The turn from [from] to [to] (degrees), the short way round: −180 until 180. */
    fun signedDelta(from: Double, to: Double): Double = (normalize(from - to + 180) - 180)

    /** [degrees] put within 0 until 360. */
    fun normalize(degrees: Double): Double = ((degrees % 360) + 360) % 360

    private fun rad(degrees: Double) = degrees * PI / 180
    private fun deg(radians: Double) = radians * 180 / PI
}
