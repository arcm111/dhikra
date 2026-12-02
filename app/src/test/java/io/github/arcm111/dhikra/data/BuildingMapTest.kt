package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Reading the postcode and building services' answers, and a wall's direction. */
class BuildingMapTest {

    @Test
    fun aUkPostcode_isItsPoint() {
        val json = """{"status":200,"result":{"postcode":"M60 2LA","latitude":53.479251,"longitude":-2.244826}}"""
        assertEquals(LatLon(53.479251, -2.244826), BuildingMap.parsePostcodesIo(json))
        assertNull(BuildingMap.parsePostcodesIo("""{"status":404,"error":"Invalid postcode"}"""))
    }

    @Test
    fun anAddress_isNominatimsFirstHit() {
        val json = """[{"lat":"48.8583701","lon":"2.2944813","display_name":"Tour Eiffel"}]"""
        assertEquals(LatLon(48.8583701, 2.2944813), BuildingMap.parseNominatim(json))
        assertNull(BuildingMap.parseNominatim("[]"))
    }

    @Test
    fun overpass_givesBuildingsAndNamedStreets() {
        val json = """
            {"elements":[
              {"type":"way","id":1,"tags":{"building":"yes"},"geometry":[
                {"lat":53.0,"lon":-2.0},{"lat":53.0001,"lon":-2.0},{"lat":53.0001,"lon":-1.9998},{"lat":53.0,"lon":-2.0}]},
              {"type":"way","id":2,"tags":{"highway":"residential","name":"Oak Street"},"geometry":[
                {"lat":53.0002,"lon":-2.001},{"lat":53.0002,"lon":-1.999}]},
              {"type":"way","id":3,"tags":{"highway":"footway"},"geometry":[{"lat":1.0,"lon":1.0},{"lat":1.1,"lon":1.1}]},
              {"type":"node","id":4,"lat":53.0,"lon":-2.0}
            ]}
        """.trimIndent()
        val area = BuildingMap.parseOverpass(json, LatLon(53.0, -2.0))
        assertEquals(1, area.buildings.size)
        assertEquals(4, area.buildings[0].size)
        assertEquals(listOf("Oak Street"), area.streets.map { it.name })
    }

    @Test
    fun aWall_runningNorthOrEast() {
        assertEquals(0.0, BuildingMap.wallBearing(LatLon(53.0, -2.0), LatLon(53.0001, -2.0)), 0.01)
        assertEquals(90.0, BuildingMap.wallBearing(LatLon(53.0, -2.0), LatLon(53.0, -1.9998)), 0.01)
        assertEquals(270.0, BuildingMap.wallBearing(LatLon(53.0, -1.9998), LatLon(53.0, -2.0)), 0.01)
        // 0.0001° of latitude: about 11 m.
        assertEquals(11.1, BuildingMap.wallLength(LatLon(53.0, -2.0), LatLon(53.0001, -2.0)), 0.1)
    }

    @Test
    fun aPointAlongABearing_andBack() {
        val start = LatLon(53.48, -2.24)
        val there = BuildingMap.destination(start, 118.0, 300.0)
        assertEquals(118.0, BuildingMap.wallBearing(start, there), 0.05)
        assertEquals(300.0, BuildingMap.wallLength(start, there), 0.5)
    }
}
