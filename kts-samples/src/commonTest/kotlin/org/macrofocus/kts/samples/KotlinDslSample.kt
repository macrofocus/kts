package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Polygon
import org.macrofocus.kts.CoordinateStorage
import org.macrofocus.kts.EndCap
import org.macrofocus.kts.Join
import org.macrofocus.kts.and
import org.macrofocus.kts.buffer
import org.macrofocus.kts.build
import org.macrofocus.kts.envelope
import org.macrofocus.kts.extract
import org.macrofocus.kts.forEachXY
import org.macrofocus.kts.geometry
import org.macrofocus.kts.geometryFactory
import org.macrofocus.kts.holes
import org.macrofocus.kts.minus
import org.macrofocus.kts.parts
import org.macrofocus.kts.plus
import org.macrofocus.kts.rotated
import org.macrofocus.kts.simplify
import org.macrofocus.kts.toWkt
import org.macrofocus.kts.transformCoordinates
import org.macrofocus.kts.translated
import org.macrofocus.kts.unionAll
import org.macrofocus.kts.wkt
import org.macrofocus.kts.xor
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinDslSample {
    @Test
    fun dsl() {
        // tag::dsl[]
        // kts-kotlin: a factory with named arguments, here storing the vertices of each sequence in one DoubleArray
        val factory = geometryFactory(srid = 2056, storage = CoordinateStorage.PackedDouble)
        val building = factory.build {
            polygon {
                xy(0, 0); xy(20, 0); xy(20, 12); xy(0, 12)   // the ring is closed for you
                hole { xy(8, 4); xy(12, 4); xy(12, 8); xy(8, 8) }
            }
        }
        println(building.area)              // 224.0
        println(building.holes.size)        // 1

        // Collections and the shortcuts box and circle
        val site = geometry {
            multiPolygon {
                box(0.0, 0.0, 10.0, 10.0)
                circle(20.0, 5.0, radius = 3.0, segments = 32)
            }
        }
        println(site.parts.size)            // 2
        // end::dsl[]
        assertEquals(224.0, building.area)
        assertEquals(1, building.holes.size)
        assertEquals(2, site.parts.size)
    }

    @Test
    fun operators() {
        // tag::operators[]
        val a = wkt("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val b = wkt("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")
        println((a + b).area)     // 175.0  union
        println((a - b).area)     // 75.0   difference
        println((a and b).area)   // 25.0   intersection
        println((a xor b).area)   // 150.0  symmetric difference

        // Buffers with named parameters
        val wall = wkt("LINESTRING (0 0, 10 0, 10 10)").buffer(0.5) {
            endCap = EndCap.Flat
            join = Join.Mitre
        }
        println(wall.area)        // 20.0

        // Transformations, simplification, union of many
        val moved = a.translated(100.0, 0.0).rotated(PI / 2)
        println(moved.envelopeInternal)                       // Env[-9.999999999999995 : 6.735557395310443E-15, 100.0 : 110.0]: in floating point
        println(listOf(a, b).unionAll()!!.area)                // 175.0
        println(a.simplify(1.0).toWkt())                       // POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))
        // end::operators[]
        assertEquals(175.0, (a + b).area)
        assertEquals(75.0, (a - b).area)
        assertEquals(25.0, (a and b).area)
        assertEquals(150.0, (a xor b).area)
        assertEquals(20.0, wall.area, 1e-9)
    }

    @Test
    fun traversal() {
        // tag::traversal[]
        val shapes = wkt("GEOMETRYCOLLECTION (POINT (1 1), POLYGON ((0 0, 4 0, 4 4, 0 0)), LINESTRING (0 0, 5 5))")
        val polygons: List<Polygon> = shapes.extract<Polygon>()
        println(polygons.size)                   // 1

        // The vertices without a Coordinate object per vertex
        var sumX = 0.0
        shapes.forEachXY { x, _ -> sumX += x }
        println(sumX)                            // 14.0

        // A copy with every vertex transformed in place, e.g. a projection
        val doubled = shapes.transformCoordinates { x *= 2; y *= 2 }
        println(doubled.envelopeInternal == envelope(0.0, 0.0, 10.0, 10.0)) // true
        // end::traversal[]
        assertEquals(1, polygons.size)
        assertEquals(14.0, sumX)
    }
}
