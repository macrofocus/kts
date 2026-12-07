package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.linearref.LengthIndexedLine
import org.locationtech.jts.operation.linemerge.LineMerger
import org.locationtech.jts.operation.polygonize.Polygonizer
import kotlin.test.Test
import kotlin.test.assertEquals

class LinearSample {
    private val reader = WKTReader()

    @Test
    fun linearReferencing() {
        // tag::linear-referencing[]
        val route = reader.read("LINESTRING (0 0, 100 0, 100 100)")
        val indexed = LengthIndexedLine(route)
        println(indexed.extractPoint(150.0))           // (100.0, 50.0, NaN)
        println(indexed.extractPoint(50.0, 10.0))      // (50.0, 10.0, NaN): 10 to the left
        println(indexed.extractLine(50.0, 150.0))      // LINESTRING (50 0, 100 0, 100 50)
        println(indexed.project(reader.read("POINT (120 80)").coordinate!!)) // 180.0
        // end::linear-referencing[]
        assertEquals("LINESTRING (50 0, 100 0, 100 50)", indexed.extractLine(50.0, 150.0).toString())
        assertEquals(180.0, indexed.project(reader.read("POINT (120 80)").coordinate!!))
    }

    @Test
    fun mergeAndPolygonize() {
        // tag::polygonize[]
        // Line work, e.g. edges digitised one by one
        val edges = listOf(
            "LINESTRING (0 0, 10 0)", "LINESTRING (10 0, 10 10)", "LINESTRING (10 10, 0 10)", "LINESTRING (0 10, 0 0)",
            "LINESTRING (10 0, 20 0, 20 10, 10 10)",
        ).map { reader.read(it) }

        // The polygons the lines enclose
        val polygonizer = Polygonizer().apply { add(edges) }
        val faces = polygonizer.polygons!!.map { it as Geometry }
        println(faces.size)                            // 2

        // Lines joined end to end where they meet at nodes of degree 2
        val merger = LineMerger().apply { add(edges) }
        println(merger.getMergedLineStrings()!!.size)  // 3
        // end::polygonize[]
        assertEquals(2, faces.size)
    }
}
