package org.macrofocus.kts.samples

import org.macrofocus.kts.bufferMeters
import org.macrofocus.kts.geoEnvelopeAround
import org.macrofocus.kts.geodesicArea
import org.macrofocus.kts.geodesicLength
import org.macrofocus.kts.haversineDistance
import org.macrofocus.kts.splitAtAntimeridian
import org.macrofocus.kts.toWebMercator
import org.macrofocus.kts.wkt
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

class GeographySample {
    @Test
    fun geography() {
        // tag::geography[]
        // Longitude and latitude in degrees, distances in meters on a sphere of the Earth's mean radius
        val zurich = 8.5417 to 47.3769
        val geneva = 6.1432 to 46.2044
        println(haversineDistance(zurich.first, zurich.second, geneva.first, geneva.second).roundToInt()) // 224351

        val route = wkt("LINESTRING (8.5417 47.3769, 7.4474 46.948, 6.1432 46.2044)")
        println((route.geodesicLength() / 1000).roundToInt())         // 225 km
        val square = wkt("POLYGON ((0 0, 1 0, 1 1, 0 1, 0 0))")
        println((square.geodesicArea() / 1e6).roundToInt())           // 12364 km²

        // A buffer of 500 m around a point given in degrees, and the box to query an index with
        val zone = wkt("POINT (8.5417 47.3769)").bufferMeters(500.0)
        println(geoEnvelopeAround(8.5417, 47.3769, 500.0))

        // To Web Mercator (EPSG:3857) for a tiled map, and across the antimeridian
        println(wkt("POINT (8.5417 47.3769)").toWebMercator())
        println(wkt("LINESTRING (170 0, 190 0)").splitAtAntimeridian().numGeometries) // 2
        // end::geography[]
        assertEquals(2, wkt("LINESTRING (170 0, 190 0)").splitAtAntimeridian().numGeometries)
        assertEquals(true, zone.contains(wkt("POINT (8.5417 47.3769)")))
    }
}
