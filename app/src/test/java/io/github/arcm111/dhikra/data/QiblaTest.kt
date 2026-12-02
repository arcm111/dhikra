package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class QiblaTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0): Long =
        Calendar.getInstance(utc).apply { clear(); set(y, mo - 1, d, h, mi, s) }.timeInMillis

    @Test
    fun bearings_ofKnownCities() {
        assertEquals(118.99, QiblaMath.bearing(51.5074, -0.1278), 0.1) // London
        assertEquals(58.48, QiblaMath.bearing(40.7128, -74.0060), 0.1) // New York
        assertEquals(295.15, QiblaMath.bearing(-6.2088, 106.8456), 0.2) // Jakarta
        assertEquals(118.46, QiblaMath.bearing(53.4808, -2.2426), 0.1) // Manchester
    }

    @Test
    fun sun_matchesNoaaReference() {
        // NOAA solar calculator, Greenwich, 2026-06-21 12:00 UTC: about 180° and 61.4° up.
        val noon = QiblaMath.sun(51.4769, 0.0, utcMillis(2026, 6, 21, 12, 0))
        assertEquals(180.0, noon.azimuth, 1.0)
        assertEquals(61.9, noon.elevation, 0.5)
        // Morning: in the east, low.
        val morning = QiblaMath.sun(51.4769, 0.0, utcMillis(2026, 6, 21, 6, 0))
        assertTrue(morning.azimuth in 70.0..90.0)
        assertTrue(morning.elevation in 15.0..25.0)
    }

    @Test
    fun sunOverTheKaaba_onItsDays() {
        // 2026-05-27 ~09:18 UTC: the sun almost straight over the Kaaba.
        val overhead = (0..120).map { utcMillis(2026, 5, 27, 8, 30) + it * 60_000L }
            .maxBy { QiblaMath.sun(QiblaMath.KAABA_LATITUDE, QiblaMath.KAABA_LONGITUDE, it).elevation }
        assertTrue(QiblaMath.sun(QiblaMath.KAABA_LATITUDE, QiblaMath.KAABA_LONGITUDE, overhead).elevation > 89.3)
        assertEquals(utcMillis(2026, 5, 27, 9, 18).toDouble(), overhead.toDouble(), 3 * 60_000.0)
        // Then, from far places in daylight, facing the sun is facing the qibla.
        val london = QiblaMath.sunAlignment(51.5074, -0.1278, "2026-05-27", utc)
        assertNotNull(london.toward)
        assertEquals(overhead.toDouble(), london.toward!!.toDouble(), 5 * 60_000.0)
        val cairo = QiblaMath.sunAlignment(30.0444, 31.2357, "2026-05-27", utc)
        assertEquals(overhead.toDouble(), cairo.toward!!.toDouble(), 5 * 60_000.0)
    }

    @Test
    fun alignments_lineTheSunUpWithTheQibla() {
        val lat = 53.4808
        val lon = -2.2426
        val london = TimeZone.getTimeZone("Europe/London")
        val qibla = QiblaMath.bearing(lat, lon)
        // Summer: the sun rises in the north-east, passes the qibla (118°) in the morning and its
        // opposite (298°) in the evening.
        val june = QiblaMath.sunAlignment(lat, lon, "2026-06-21", london)
        assertNotNull(june.toward)
        assertNotNull(june.shadow)
        assertTrue(abs(QiblaMath.signedDelta(QiblaMath.sun(lat, lon, june.toward!!).azimuth, qibla)) < 0.05)
        assertTrue(abs(QiblaMath.signedDelta(QiblaMath.sun(lat, lon, june.shadow!!).azimuth, qibla + 180)) < 0.05)
        assertTrue(june.toward!! < june.shadow!!)
        // Late November: the sun rises south of the qibla and sets before its opposite: neither.
        val november = QiblaMath.sunAlignment(lat, lon, "2026-11-29", london)
        assertNull(november.toward)
        assertNull(november.shadow)
    }

    @Test
    fun signedDelta_takesTheShortWay() {
        assertEquals(-20.0, QiblaMath.signedDelta(350.0, 10.0), 1e-9)
        assertEquals(20.0, QiblaMath.signedDelta(10.0, 350.0), 1e-9)
    }

    @Test
    fun theMap_putsTheKaabaAlongTheQibla() {
        // On the map from Manchester the Kaaba lies at the qibla's angle, about 5,025 km away.
        val makkah = QiblaMath.project(53.4808, -2.2426, QiblaMath.KAABA_LATITUDE, QiblaMath.KAABA_LONGITUDE)
        assertEquals(QiblaMath.bearing(53.4808, -2.2426), makkah.bearing, 0.1)
        assertEquals(5025.0, makkah.distanceKm, 10.0)
        // London to New York: about 5,570 km, setting out west-north-west.
        val newYork = QiblaMath.project(51.5074, -0.1278, 40.7128, -74.0060)
        assertEquals(5570.0, newYork.distanceKm, 30.0)
        assertEquals(288.3, newYork.bearing, 0.5)
        assertEquals(0.0, QiblaMath.project(10.0, 20.0, 10.0, 20.0).distanceKm, 1e-6)
    }

    @Test
    fun theWorldMap_reads() {
        val file = java.io.File("src/main/assets/world_map.bin")
        val map = file.inputStream().use(WorldMap::read)
        assertTrue(map.rings.count { it.land } > 100)
        assertTrue(map.rings.count { !it.land && !it.saudi } > 100)
        // Saudi Arabia, highlighted: around Makkah.
        val saudi = map.rings.filter { it.saudi }
        assertTrue(saudi.isNotEmpty())
        assertTrue(saudi.any { r -> r.latitudes.min() < 21.4f && r.latitudes.max() > 21.4f && r.longitudes.min() < 39.8f && r.longitudes.max() > 39.8f })
        // Great Britain is there: a coast reaching north of 58°N near 3°W.
        assertTrue(map.rings.any { r -> r.land && r.latitudes.indices.any { r.latitudes[it] > 58f && r.longitudes[it] in -6f..-2f } })
    }
}
