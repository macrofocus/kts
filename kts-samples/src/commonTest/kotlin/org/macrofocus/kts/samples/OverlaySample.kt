package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.PrecisionModel
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.overlayng.OverlayNG
import org.locationtech.jts.operation.overlayng.OverlayNGRobust
import org.locationtech.jts.operation.union.UnaryUnionOp
import kotlin.test.Test
import kotlin.test.assertEquals

class OverlaySample {
    private val reader = WKTReader()

    @Test
    fun setOperations() {
        // tag::set-operations[]
        val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")

        println(a.intersection(b).area)   // 25.0
        println(a.union(b).area)          // 175.0
        println(a.difference(b).area)     // 75.0
        println(a.symDifference(b).area)  // 150.0
        // end::set-operations[]
        assertEquals(25.0, a.intersection(b).area)
        assertEquals(175.0, a.union(b).area)
        assertEquals(75.0, a.difference(b).area)
        assertEquals(150.0, a.symDifference(b).area)
    }

    @Test
    fun snapRounding() {
        // tag::snap-rounding[]
        // OverlayNG with a fixed precision model: the result is snap-rounded to a grid of 1 unit
        val a = reader.read("POLYGON ((0 0, 10.2 0, 10.2 10.4, 0 10.4, 0 0))")
        val b = reader.read("POLYGON ((5.3 5.1, 15 5.1, 15 15, 5.3 15, 5.3 5.1))")
        val rounded = OverlayNG.overlay(a, b, OverlayNG.INTERSECTION, PrecisionModel(1.0))
        println(rounded)   // POLYGON ((10 10, 10 5, 5 5, 5 10, 10 10))

        // OverlayNGRobust: floating precision, falling back to snapping when a result fails, as Geometry.intersection does
        println(OverlayNGRobust.overlay(a, b, OverlayNG.UNION)!!.area)  // 176.14
        // end::snap-rounding[]
        assertEquals("POLYGON ((10 10, 10 5, 5 5, 5 10, 10 10))", rounded.toString())
    }

    @Test
    fun unaryUnion() {
        // tag::unary-union[]
        // Union many geometries at once (cascaded): much faster than folding a.union(b)
        val cells: List<Geometry> = (0 until 10).flatMap { i ->
            (0 until 10).map { j -> reader.read("POLYGON (($i $j, ${i + 1} $j, ${i + 1} ${j + 1}, $i ${j + 1}, $i $j))") }
        }
        val all = UnaryUnionOp.union(cells)!!
        println(all)       // POLYGON ((1 0, 0 0, 0 1, … 2 0, 1 0)): a single square of 10 × 10
        println(all.area)  // 100.0
        // end::unary-union[]
        assertEquals(100.0, all.area)
        assertEquals("Polygon", all.geometryType)
    }
}
