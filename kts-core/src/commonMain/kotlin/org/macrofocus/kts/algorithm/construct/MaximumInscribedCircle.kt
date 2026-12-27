/*
 * Copyright (c) 2020 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.algorithm.construct

import org.macrofocus.kts.algorithm.InteriorPoint
import org.macrofocus.kts.algorithm.locate.IndexedPointInAreaLocator
import org.macrofocus.kts.geom.*
import org.macrofocus.kts.legacy.Math.max
import org.macrofocus.kts.legacy.queue.PriorityQueue
import org.macrofocus.kts.operation.distance.IndexedFacetDistance
import kotlin.jvm.JvmStatic

/**
 * Constructs the Maximum Inscribed Circle for a
 * polygonal [Geometry], up to a specified tolerance.
 * The Maximum Inscribed Circle is determined by a point in the interior of the area
 * which has the farthest distance from the area boundary,
 * along with a boundary point at that distance.
 *
 * In the context of geography the center of the Maximum Inscribed Circle
 * is known as the **Pole of Inaccessibility**.
 * A cartographic use case is to determine a suitable point
 * to place a map label within a polygon.
 *
 * The radius length of the Maximum Inscribed Circle is a
 * measure of how "narrow" a polygon is. It is the
 * distance at which the negative buffer becomes empty.
 *
 * The class supports polygons with holes and multipolygons.
 *
 * The implementation uses a successive-approximation technique
 * over a grid of square cells covering the area geometry.
 * The grid is refined using a branch-and-bound algorithm.
 * Point containment and distance are computed in a performant
 * way by using spatial indexes.
 *
 * <h3>Future Enhancements</h3>
 *
 *  * Support a polygonal constraint on placement of center
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 * @see LargestEmptyCircle
 *
 * @see InteriorPoint
 *
 * @see Centroid
 */
class MaximumInscribedCircle(polygonal: Geometry, tolerance: Double) {
    private val inputGeom: Geometry
    private val tolerance: Double
    private val factory: GeometryFactory
    private val ptLocater: IndexedPointInAreaLocator
    private val indexedDistance: IndexedFacetDistance
    private var centerCell: Cell? = null
    private var centerPt: Coordinate? = null
    private var radiusPt: Coordinate? = null
    private var centerPoint: Point? = null
    private var radiusPoint: Point? = null

    /**
     * Creates a new instance of a Maximum Inscribed Circle computation.
     *
     * @param polygonal an areal geometry
     * @param tolerance the distance tolerance for computing the centre point (must be positive)
     * @throws IllegalArgumentException if the tolerance is non-positive, or the input geometry is non-polygonal or empty.
     */
    init {
        if (tolerance <= 0) {
            throw IllegalArgumentException("Tolerance must be positive")
        }
        if (!(polygonal is Polygon || polygonal is MultiPolygon)) {
            throw IllegalArgumentException("Input geometry must be a Polygon or MultiPolygon")
        }
        if (polygonal.isEmpty) {
            throw IllegalArgumentException("Empty input geometry is not supported")
        }
        inputGeom = polygonal
        factory = polygonal.factory
        this.tolerance = tolerance
        ptLocater = IndexedPointInAreaLocator(polygonal)
        indexedDistance = IndexedFacetDistance(polygonal.boundary!!)
    }

    /**
     * Gets the center point of the maximum inscribed circle
     * (up to the tolerance distance).
     *
     * @return the center point of the maximum inscribed circle
     */
    val center: Point?
        get() {
            compute()
            return centerPoint
        }

    /**
     * Gets a point defining the radius of the Maximum Inscribed Circle.
     * This is a point on the boundary which is
     * nearest to the computed center of the Maximum Inscribed Circle.
     * The line segment from the center to this point
     * is a radius of the constructed circle, and this point
     * lies on the boundary of the circle.
     *
     * @return a point defining the radius of the Maximum Inscribed Circle
     */
    fun getRadiusPoint(): Point? {
        compute()
        return radiusPoint
    }

    /**
     * Gets a line representing a radius of the Largest Empty Circle.
     *
     * @return a line from the center of the circle to a point on the edge
     */
    val radiusLine: LineString
        get() {
            compute()
            return factory.createLineString(
                arrayOf(
                    centerPt!!.copy(), radiusPt!!.copy()
                )
            )
        }

    /**
     * Computes the signed distance from a point to the area boundary.
     * Points outside the polygon are assigned a negative distance.
     * Their containing cells will be last in the priority queue
     * (but may still end up being tested since they may need to be refined).
     *
     * @param p the point to compute the distance for
     * @return the signed distance to the area boundary (negative indicates outside the area)
     */
    private fun distanceToBoundary(p: Point): Double {
        val dist: Double = indexedDistance.distance(p)
        val isOutide = Location.EXTERIOR == ptLocater.locate(p.coordinate!!)
        return if (isOutide) -dist else dist
    }

    private fun distanceToBoundary(x: Double, y: Double): Double {
        val coord = Coordinate(x, y)
        val pt = factory.createPoint(coord)
        return distanceToBoundary(pt)
    }

    private fun compute() {
        // check if already computed
        if (centerCell != null) return

        // Priority queue of cells, ordered by maximum distance from boundary
        val cellQueue: PriorityQueue<Cell> = PriorityQueue()
        createInitialGrid(inputGeom.envelopeInternal, cellQueue)

        // initial candidate center point
        var farthestCell = createInterorPointCell(inputGeom)
        //int totalCells = cellQueue.size();
        /**
         * Carry out the branch-and-bound search
         * of the cell space
         */
        val maxIter = computeMaximumIterations(inputGeom, tolerance)
        var iter: Long = 0
        while (!cellQueue.isEmpty() && iter < maxIter) {
            iter++
            // pick the most promising cell from the queue
            val cell: Cell? = cellQueue.remove()

            //System.out.println(factory.toGeometry(cell.getEnvelope()));
            //System.out.println(iter + "] Dist: " + cell.getDistance() + " Max D: " + cell.getMaxDistance() + " size: " + cell.getHSide());
            //TestBuilderProxy.showIndicator(inputGeom.getFactory().toGeometry(cell.getEnvelope()));

            //-- if cell must be closer than furthest, terminate since all remaining cells in queue are even closer.
            if (cell!!.maxDistance < farthestCell.distance)
                break

            // update the circle center cell if the candidate is further from the boundary
            if (cell.distance > farthestCell.distance) {
                farthestCell = cell
            }
            /**
             * Refine this cell if the potential distance improvement
             * is greater than the required tolerance.
             * Otherwise the cell is pruned (not investigated further),
             * since no point in it is further than
             * the current farthest distance.
             */
            val potentialIncrease: Double = cell.maxDistance - farthestCell.distance
            if (potentialIncrease > tolerance) {
                // split the cell into four sub-cells
                val h2: Double = cell.hSide / 2
                cellQueue.add(createCell(cell.x - h2, cell.y - h2, h2))
                cellQueue.add(createCell(cell.x + h2, cell.y - h2, h2))
                cellQueue.add(createCell(cell.x - h2, cell.y + h2, h2))
                cellQueue.add(createCell(cell.x + h2, cell.y + h2, h2))
                //totalCells += 4;
            }
        }
        // the farthest cell is the best approximation to the MIC center
        centerCell = farthestCell
        centerPt = Coordinate(centerCell!!.x, centerCell!!.y)
        centerPoint = factory.createPoint(centerPt)
        // compute radius point
        val nearestPts: Array<Coordinate>? = indexedDistance.nearestPoints(centerPoint)
        radiusPt = nearestPts!![0].copy()
        radiusPoint = factory.createPoint(radiusPt)
    }

    /**
     * Initializes the queue with a cell covering
     * the extent of the area.
     *
     * @param env the area extent to cover
     * @param cellQueue the queue to initialize
     */
    private fun createInitialGrid(env: Envelope, cellQueue: PriorityQueue<Cell>) {
        val cellSize: Double = max(env.width, env.height)
        val hSide = cellSize / 2.0

        // Check for flat collapsed input and if so short-circuit
        // Result will just be centroid
        if (cellSize == 0.0) return

        val centre = env.centre()!!
        cellQueue.add(createCell(centre.x, centre.y, hSide))
    }

    private fun createCell(x: Double, y: Double, hSide: Double): Cell {
        return Cell(x, y, hSide, distanceToBoundary(x, y))
    }

    // create a cell at an interior point
    private fun createInterorPointCell(geom: Geometry): Cell {
        val p = geom.interiorPoint
        return Cell(p.x, p.y, 0.0, distanceToBoundary(p))
    }

    /**
     * A square grid cell centered on a given point,
     * with a given half-side size, and having a given distance
     * to the area boundary.
     * The maximum possible distance from any point in the cell to the
     * boundary can be computed, and is used
     * as the ordering and upper-bound function in
     * the branch-and-bound algorithm.
     *
     */
    private class Cell(val x: Double, val y: Double, val hSide: Double, val distance: Double) :
        Comparable<Cell?> {
        val maxDistance: Double = distance + hSide * SQRT2

        init {
            // cell center x
            // cell center y
            // half the cell size

            // the distance from cell center to area boundary

            // the maximum possible distance to area boundary for points in this cell
        }

        val envelope: Envelope
            get() = Envelope(x - hSide, x + hSide, y - hSide, y + hSide)

        /**
         * For maximum efficieny sort the PriorityQueue with largest maxDistance at front.
         * Since Java PQ sorts least-first, need to invert the comparison
         */
        override operator fun compareTo(o: Cell?): Int {
            return -maxDistance.compareTo(o!!.maxDistance)
        }

        companion object {
            private const val SQRT2 = 1.4142135623730951
        }
    }

    companion object {
        /**
         * Computes the center point of the Maximum Inscribed Circle
         * of a polygonal geometry, up to a given tolerance distance.
         *
         * @param polygonal a polygonal geometry
         * @param tolerance the distance tolerance for computing the center point
         * @return the center point of the maximum inscribed circle
         */
        @JvmStatic
        fun getCenter(polygonal: Geometry, tolerance: Double): Point? {
            val mic = MaximumInscribedCircle(polygonal, tolerance)
            return mic.center
        }

        /**
         * Computes a radius line of the Maximum Inscribed Circle
         * of a polygonal geometry, up to a given tolerance distance.
         *
         * @param polygonal a polygonal geometry
         * @param tolerance the distance tolerance for computing the center point
         * @return a line from the center to a point on the circle
         */
        @JvmStatic
        fun getRadiusLine(polygonal: Geometry, tolerance: Double): LineString {
            val mic = MaximumInscribedCircle(polygonal, tolerance)
            return mic.radiusLine
        }

        /**
         * Computes the maximum number of iterations allowed.
         * Uses a heuristic based on the size of the input geometry
         * and the tolerance distance.
         * A smaller tolerance distance allows more iterations.
         * This is a rough heuristic, intended
         * to prevent huge iterations for very thin geometries.
         *
         * @param geom the input geometry
         * @param toleranceDist the tolerance distance
         * @return the maximum number of iterations allowed
         */
        @JvmStatic
        fun computeMaximumIterations(geom: Geometry, toleranceDist: Double): Long {
            val diam = geom.envelopeInternal.diameter
            val ncells = diam / toleranceDist
            //-- Using log of ncells allows control over number of iterations
            var factor = kotlin.math.ln(ncells).toInt()
            if (factor < 1) factor = 1
            return (2000 + 2000 * factor).toLong()
        }
    }
}