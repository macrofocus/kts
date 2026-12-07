package org.macrofocus.kts.samples

import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.io.WKBReader
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.io.WKTWriter
import org.macrofocus.kts.Feature
import org.macrofocus.kts.GeoJson
import org.macrofocus.kts.toGeoJson
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingWritingSample {
    @Test
    fun wkt() {
        // tag::wkt[]
        val reader = WKTReader(GeometryFactory())
        val geometry = reader.read("MULTIPOLYGON (((0 0, 4 0, 4 4, 0 4, 0 0)), ((6 0, 8 0, 8 2, 6 0)))")

        println(WKTWriter().write(geometry))
        // MULTIPOLYGON (((0 0, 4 0, 4 4, 0 4, 0 0)), ((6 0, 8 0, 8 2, 6 0)))
        println(WKTWriter.toLineString(geometry.coordinates!![0], geometry.coordinates!![1]))
        // LINESTRING ( 0 0, 4 0 )

        // Z and M are read and written too
        val writer = WKTWriter(4)
        println(writer.write(reader.read("POINT ZM (1 2 3 4)"))) // POINT ZM(1 2 3 4)
        // end::wkt[]
        assertEquals("MULTIPOLYGON (((0 0, 4 0, 4 4, 0 4, 0 0)), ((6 0, 8 0, 8 2, 6 0)))", WKTWriter().write(geometry))
        assertEquals("POINT ZM(1 2 3 4)", writer.write(reader.read("POINT ZM (1 2 3 4)")))
    }

    @Test
    fun wkb() {
        // tag::wkb[]
        // Well-Known Binary, as databases (PostGIS, GeoPackage, GeoParquet) store geometries
        val bytes = WKBReader.hexToBytes("0101000000000000000000F03F0000000000000040")
        val point = WKBReader().read(bytes)!!
        println(point)                       // POINT (1 2)
        // end::wkb[]
        assertEquals("POINT (1 2)", point.toString())
    }

    @Test
    fun geoJson() {
        // tag::geojson[]
        // GeoJSON comes with kts-kotlin (org.macrofocus.kts.GeoJson), on every platform
        val text = """
            {"type": "FeatureCollection", "features": [
              {"type": "Feature", "id": "zh", "properties": {"name": "Zurich", "population": 1605508},
               "geometry": {"type": "Point", "coordinates": [8.54, 47.37]}}
            ]}
        """.trimIndent()
        val features: List<Feature> = GeoJson.readFeatures(text)
        val zurich = features.single()
        println(zurich.properties["name"])  // Zurich
        println(zurich.geometry)            // POINT (8.54 47.37)

        // Back to GeoJSON: a geometry, a feature or a whole collection
        println(zurich.geometry!!.toGeoJson()) // {"type":"Point","coordinates":[8.54,47.37]}
        // end::geojson[]
        assertEquals("Zurich", zurich.properties["name"])
        assertEquals("POINT (8.54 47.37)", zurich.geometry.toString())
        assertEquals("""{"type":"Point","coordinates":[8.54,47.37]}""", zurich.geometry!!.toGeoJson())
    }
}
