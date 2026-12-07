package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Location
import org.locationtech.jts.geom.Geometry
import org.macrofocus.kts.PackedRTree
import org.macrofocus.kts.PointLocator
import org.macrofocus.kts.RegionLocator
import org.macrofocus.kts.envelope
import org.macrofocus.kts.geometry
import org.macrofocus.kts.toPackedRTree
import org.macrofocus.kts.wkt
import kotlin.test.Test
import kotlin.test.assertEquals

class FastStructuresSample {
    private val cells: List<Geometry> = (0 until 100).map { i -> geometry { box(i % 10 * 10.0, i / 10 * 10.0, i % 10 * 10.0 + 10, i / 10 * 10.0 + 10) } }

    @Test
    fun packedRTree() {
        // tag::packed-rtree[]
        // A static, Hilbert-packed R-tree (after Flatbush): built in one go, then queried without allocating
        val tree: PackedRTree<Geometry> = cells.toPackedRTree()
        var count = 0
        tree.query(15.0, 15.0, 35.0, 25.0) { count++ }
        println(count)                                   // 6
        println(tree.query(envelope(0.0, 0.0, 5.0, 5.0)).size) // 1

        // The k nearest items by the distance to their box
        val nearest = tree.neighbors(55.0, 55.0, maxResults = 3)
        println(nearest.size)                            // 3
        // end::packed-rtree[]
        assertEquals(6, count)
        assertEquals(3, nearest.size)
    }

    @Test
    fun pointLocator() {
        // tag::point-locator[]
        // Which side of a polygon points fall on, with no allocation per point
        val lake = wkt("POLYGON ((0 0, 100 0, 100 100, 50 60, 0 100, 0 0), (20 20, 30 20, 30 30, 20 30, 20 20))")
        val locator = PointLocator(lake)
        println(locator.locate(50.0, 10.0) == Location.INTERIOR) // true
        println(locator.locate(25.0, 25.0) == Location.EXTERIOR) // true: in the hole
        println(locator.covers(100.0, 50.0))                     // true: on the boundary
        // end::point-locator[]
        assertEquals(Location.INTERIOR, locator.locate(50.0, 10.0))
        assertEquals(Location.EXTERIOR, locator.locate(25.0, 25.0))
    }

    @Test
    fun regionLocator() {
        // tag::region-locator[]
        // Hit testing on a map: which region is under the mouse, with a tolerance for lines and points
        data class Region(val name: String, val shape: Geometry)
        val regions = listOf(
            Region("river", wkt("LINESTRING (0 50, 100 50)")),
            Region("park", wkt("POLYGON ((0 0, 100 0, 100 100, 0 100, 0 0))")),
        )
        val locator = RegionLocator(regions) { it.shape }
        // The first match in the order given: lines and points before the areas under them
        println(locator.locate(30.0, 51.0, tolerance = 2.0)?.name)  // river
        println(locator.locate(30.0, 80.0, tolerance = 2.0)?.name)  // park
        println(locator.locate(300.0, 80.0))                        // null
        // end::region-locator[]
        assertEquals("river", locator.locate(30.0, 51.0, tolerance = 2.0)?.name)
        assertEquals("park", locator.locate(30.0, 80.0, tolerance = 2.0)?.name)
    }
}
