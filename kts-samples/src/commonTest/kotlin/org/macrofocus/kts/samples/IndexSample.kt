package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.Envelope
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.index.hprtree.HPRtree
import org.locationtech.jts.index.kdtree.KdTree
import org.locationtech.jts.index.quadtree.Quadtree
import org.locationtech.jts.index.strtree.GeometryItemDistance
import org.locationtech.jts.index.strtree.STRtree
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class IndexSample {
    private val factory = GeometryFactory()
    private val random = Random(7)
    // 10,000 small squares scattered over 1,000 × 1,000
    private val squares: List<Geometry> = List(10_000) {
        val x = random.nextDouble(1000.0)
        val y = random.nextDouble(1000.0)
        factory.toGeometry(Envelope(x, x + 2, y, y + 2))
    }

    @Test
    fun strTree() {
        // tag::strtree[]
        val tree = STRtree()
        for (square in squares) tree.insert(square.envelopeInternal, square)
        tree.build() // optional: the first query builds it; no insertion afterwards

        // The candidates whose envelope meets the window, then the exact test
        val window = factory.toGeometry(Envelope(100.0, 150.0, 100.0, 150.0))
        val candidates = tree.query(window.envelopeInternal)!!.map { it as Geometry }
        val hits = candidates.filter { it.intersects(window) }
        println(hits.size)       // 25

        // The nearest square to a point
        val point = factory.createPoint(Coordinate(500.0, 500.0))
        val nearest = tree.nearestNeighbour(point.envelopeInternal, point, GeometryItemDistance()) as Geometry
        println(nearest.distance(point))   // 1.78080824096455
        // end::strtree[]
        assertEquals(hits.size, squares.count { it.intersects(window) })
        assertEquals(squares.minOf { it.distance(point) }, nearest.distance(point))
    }

    @Test
    fun otherIndexes() {
        val window = Envelope(100.0, 150.0, 100.0, 150.0)
        // tag::other-indexes[]
        // HPRtree: a packed Hilbert R-tree, faster to build than STRtree, static too
        val hpr = HPRtree()
        for (square in squares) hpr.insert(square.envelopeInternal, square)
        println(hpr.query(window).size)

        // Quadtree: dynamic, items can be removed
        val quadtree = Quadtree()
        for (square in squares) quadtree.insert(square.envelopeInternal, square)
        quadtree.remove(squares[0].envelopeInternal, squares[0])

        // KdTree: points, with snapping of near-duplicates within a tolerance
        val kd = KdTree(0.5)
        kd.insert(Coordinate(1.0, 1.0))
        val node = kd.insert(Coordinate(1.2, 1.1))   // within 0.5: the existing node
        println(node.count)                          // 2
        // end::other-indexes[]
        assertEquals(2, node.count)
    }
}
