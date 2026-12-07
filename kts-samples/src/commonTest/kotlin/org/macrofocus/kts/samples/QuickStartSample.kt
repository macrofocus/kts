package org.macrofocus.kts.samples

// tag::imports[]
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.io.WKTReader
// end::imports[]
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The first steps of the guide (Getting started), the same code as on the home page of kts.macrofocus.com. */
class QuickStartSample {
    @Test
    fun quickStart() {
        // tag::quick-start[]
        val factory = GeometryFactory()
        val reader = WKTReader(factory)

        // Two overlapping squares, read from Well-Known Text
        val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")

        // Spatial predicates
        println(a.intersects(b))                 // true
        println(a.contains(b))                   // false

        // Overlay operations
        val shared = a.intersection(b)
        println(shared)                          // POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
        println(a.union(b).area)                 // 175.0

        // Buffer a point into a circle, measure the distance to a line
        val point = factory.createPoint(Coordinate(20.0, 0.0))
        val circle = point.buffer(2.0)
        println(circle.area)                     // 12.485780609032204 (a polygon of 32 segments)
        println(point.distance(a))               // 10.0
        // end::quick-start[]

        assertTrue(a.intersects(b))
        assertEquals(false, a.contains(b))
        assertEquals("POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))", shared.toString())
        assertEquals(175.0, a.union(b).area)
        assertTrue(abs(circle.area - 12.485780609032204) < 1e-12)
        assertEquals(10.0, point.distance(a))
    }
}
