package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.algorithm.MinimumAreaRectangle
import org.locationtech.jts.algorithm.MinimumBoundingCircle
import org.locationtech.jts.algorithm.Orientation
import org.locationtech.jts.algorithm.construct.LargestEmptyCircle
import org.locationtech.jts.algorithm.construct.MaximumInscribedCircle
import org.locationtech.jts.algorithm.hull.ConcaveHull
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.distance.DistanceOp
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

class MeasuresSample {
    private val reader = WKTReader()

    @Test
    fun measures() {
        // tag::measures[]
        val polygon = reader.read("POLYGON ((0 0, 12 0, 12 4, 4 4, 4 12, 0 12, 0 0))")
        println(polygon.area)            // 80.0
        println(polygon.length)          // 48.0 (the perimeter)
        println(polygon.centroid)        // POINT (4.4 4.4)
        println(polygon.interiorPoint)   // POINT (2 8): always inside, unlike the centroid
        println(Orientation.isCCW(polygon.coordinates!!)) // true
        // end::measures[]
        assertEquals(80.0, polygon.area)
        assertEquals(48.0, polygon.length)
        assertEquals("POINT (4.4 4.4)", polygon.centroid.toString())
    }

    @Test
    fun distance() {
        // tag::distance[]
        val building = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        val well = reader.read("POINT (13 14)")
        println(building.distance(well))                   // 5.0
        println(building.isWithinDistance(well, 6.0))      // true

        val op = DistanceOp(building, well)
        println(op.nearestPoints().joinToString())         // (10.0, 10.0, NaN), (13.0, 14.0, NaN)
        // end::distance[]
        assertEquals(5.0, building.distance(well))
        assertEquals(listOf(Coordinate(10.0, 10.0), Coordinate(13.0, 14.0)), op.nearestPoints().toList())
    }

    @Test
    fun hulls() {
        // tag::hulls[]
        val points = reader.read("MULTIPOINT ((0 0), (10 0), (10 10), (0 10), (5 2), (5 8), (2 5), (8 5), (5 5))")
        println(points.convexHull()!!.area)                                  // 100.0
        println(ConcaveHull.concaveHullByLengthRatio(points, 0.3).area)     // 60.0

        val outline = reader.read("POLYGON ((0 0, 30 0, 30 10, 0 10, 0 0))")
        println(MinimumBoundingCircle(outline).circle.area.roundToInt())    // 780
        println(MinimumAreaRectangle.getMinimumRectangle(outline).area)     // 300.0
        // The largest circle inside a polygon: where to put a label, a pole of inaccessibility
        println(MaximumInscribedCircle.getCenter(outline, 0.01))            // POINT (15 5)
        // The largest circle among obstacles
        println(LargestEmptyCircle.getRadiusLine(points, 0.01).length.roundToInt()) // 3
        // end::hulls[]
        assertEquals(100.0, points.convexHull()!!.area)
        assertEquals(300.0, MinimumAreaRectangle.getMinimumRectangle(outline).area)
        assertEquals("POINT (15 5)", MaximumInscribedCircle.getCenter(outline, 0.01).toString())
    }
}
