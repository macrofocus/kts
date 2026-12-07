package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.prep.PreparedGeometryFactory
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.relateng.RelateNG
import org.locationtech.jts.operation.relateng.RelatePredicate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PredicatesSample {
    private val reader = WKTReader()

    @Test
    fun named() {
        // tag::named[]
        val lake = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val boat = reader.read("POINT (5 5)")
        val pier = reader.read("LINESTRING (10 5, 15 5)")
        val shore = lake.boundary!!

        println(lake.contains(boat))     // true
        println(lake.touches(pier))      // true: they meet on the boundary only
        println(lake.intersects(pier))   // true
        println(pier.crosses(lake))      // false
        println(shore.covers(reader.read("POINT (10 5)"))) // true
        println(lake.disjoint(reader.read("POINT (20 20)"))) // true
        // end::named[]
        assertTrue(lake.contains(boat))
        assertTrue(lake.touches(pier))
        assertTrue(lake.intersects(pier))
        assertEquals(false, pier.crosses(lake))
        assertTrue(lake.disjoint(reader.read("POINT (20 20)")))
    }

    @Test
    fun relate() {
        // tag::relate[]
        val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val b = reader.read("POLYGON ((10 0, 20 0, 20 10, 10 10, 10 0))")

        // The DE-9IM intersection matrix: interiors, boundaries and exteriors against each other
        val matrix = a.relate(b)
        println(matrix)                         // FF2F11212
        println(matrix.isTouches(a.dimension, b.dimension)) // true

        // A pattern: the interiors do not meet (F), the boundaries share a line (1)
        println(a.relate(b, "F***1****"))       // true
        // end::relate[]
        assertEquals("FF2F11212", matrix.toString())
        assertTrue(a.relate(b, "F***1****"))
    }

    @Test
    fun relateNg() {
        val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        // tag::relate-ng[]
        // RelateNG, the newer evaluation of predicates: prepared once, then many geometries tested against it
        val relate = RelateNG.prepare(a)
        println(relate.evaluate(reader.read("POINT (5 5)"), RelatePredicate.contains()))    // true
        println(relate.evaluate(reader.read("LINESTRING (5 5, 20 5)"), RelatePredicate.intersects())) // true
        // end::relate-ng[]
        assertTrue(relate.evaluate(reader.read("POINT (5 5)"), RelatePredicate.contains()))
    }

    @Test
    fun prepared() {
        // tag::prepared[]
        // A polygon tested against many points: prepare it once, which indexes its segments
        val factory = GeometryFactory()
        val area = reader.read("POLYGON ((0 0, 100 0, 100 100, 50 60, 0 100, 0 0))")
        val prepared = PreparedGeometryFactory.prepare(area)

        val random = Random(1)
        val inside = (1..100_000).count {
            val point = factory.createPoint(Coordinate(random.nextDouble(100.0), random.nextDouble(100.0)))
            prepared.contains(point)
        }
        println(inside)   // 79984
        // end::prepared[]
        assertEquals(79984, inside)
    }
}
