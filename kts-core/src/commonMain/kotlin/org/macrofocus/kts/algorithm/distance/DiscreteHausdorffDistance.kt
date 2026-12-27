/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.algorithm.distance

import org.macrofocus.kts.geom.*
import org.macrofocus.kts.legacy.Math.round
import kotlin.jvm.JvmStatic

/**
 * An algorithm for computing a distance metric
 * which is an approximation to the Hausdorff Distance
 * based on a discretization of the input [Geometry].
 * The algorithm computes the Hausdorff distance restricted to discrete points
 * for one of the geometries.
 * The points can be either the vertices of the geometries (the default),
 * or the geometries with line segments densified by a given fraction.
 * Also determines two points of the Geometries which are separated by the computed distance.
 *
 *
 * This algorithm is an approximation to the standard Hausdorff distance.
 * Specifically,
 * <pre>
 * for all geometries a, b:    DHD(a, b) &lt;= HD(a, b)
</pre> *
 * The approximation can be made as close as needed by densifying the input geometries.
 * In the limit, this value will approach the true Hausdorff distance:
 * <pre>
 * DHD(A, B, densifyFactor) -&gt; HD(A, B) as densifyFactor -&gt; 0.0
</pre> *
 * The default approximation is exact or close enough for a large subset of useful cases.
 * Examples of these are:
 *
 *  * computing distance between Linestrings that are roughly parallel to each other,
 * and roughly equal in length.  This occurs in matching linear networks.
 *  * Testing similarity of geometries.
 *
 * An example where the default approximation is not close is:
 * <pre>
 * A = LINESTRING (0 0, 100 0, 10 100, 10 100)
 * B = LINESTRING (0 100, 0 10, 80 10)
 *
 * DHD(A, B) = 22.360679774997898
 * HD(A, B) ~= 47.8
</pre> *
 *
 * @author Luc Girardin (Kotlin port)
 */
class DiscreteHausdorffDistance(private val g0: Geometry, private val g1: Geometry) {
    private val ptDist = PointPairDistance()

    /**
     * Value of 0.0 indicates that no densification should take place
     */
    private var densifyFrac = 0.0

    /**
     * Sets the fraction by which to densify each segment.
     * Each segment will be (virtually) split into a number of equal-length
     * subsegments, whose fraction of the total length is closest
     * to the given fraction.
     *
     * @param densifyFrac
     */
    fun setDensifyFraction(densifyFrac: Double) {
        if (densifyFrac > 1.0
            || densifyFrac <= 0.0
        ) throw IllegalArgumentException("Fraction is not in range (0.0 - 1.0]")
        this.densifyFrac = densifyFrac
    }

    fun distance(): Double {
        compute(g0, g1)
        return ptDist.distance
    }

    fun orientedDistance(): Double {
        computeOrientedDistance(g0, g1, ptDist)
        return ptDist.distance
    }

    val coordinates: Array<Coordinate>
        get() = ptDist.coordinates

    private fun compute(g0: Geometry, g1: Geometry) {
        computeOrientedDistance(g0, g1, ptDist)
        computeOrientedDistance(g1, g0, ptDist)
    }

    private fun computeOrientedDistance(discreteGeom: Geometry, geom: Geometry, ptDist: PointPairDistance) {
        val nearSegments = NearSegments(geom)
        val distFilter = MaxPointDistanceFilter(geom)
        distFilter.nearSegments = nearSegments
        discreteGeom.apply(distFilter)
        ptDist.setMaximum(distFilter.maxPointDistance)
        if (densifyFrac > 0) {
            val fracFilter = MaxDensifiedByFractionDistanceFilter(geom, densifyFrac)
            fracFilter.nearSegments = nearSegments
            discreteGeom.apply(fracFilter)
            ptDist.setMaximum(fracFilter.maxPointDistance)
        }
    }

    class MaxPointDistanceFilter(private val geom: Geometry) : CoordinateFilter {
        val maxPointDistance = PointPairDistance()
        private val minPtDist = PointPairDistance()

        /**
         * The segments of the geometry, if it does not change while this filter is used.
         */
        internal var nearSegments: NearSegments? = null

        override fun filter(pt: Coordinate?) {
            if (nearSegments?.isNearer(pt!!.x, pt.y, maxPointDistance) == true) return
            minPtDist.initialize()
            DistanceToPoint.computeDistance(geom, pt!!, minPtDist)
            maxPointDistance.setMaximum(minPtDist)
        }
    }

    class MaxDensifiedByFractionDistanceFilter(private val geom: Geometry, fraction: Double) :
        CoordinateSequenceFilter {
        val maxPointDistance = PointPairDistance()
        private val minPtDist = PointPairDistance()

        /**
         * The segments of the geometry, if it does not change while this filter is used.
         */
        internal var nearSegments: NearSegments? = null

        private var numSubSegs = 0

        init {
            numSubSegs = round(1.0 / fraction).toInt()
        }

        override fun filter(seq: CoordinateSequence?, index: Int) {
            /**
             * This logic also handles skipping Point geometries
             */
            if (index == 0) return
            val p0 = seq!!.getCoordinate(index - 1)
            val p1 = seq.getCoordinate(index)
            val delx = (p1.x - p0.x) / numSubSegs
            val dely = (p1.y - p0.y) / numSubSegs
            for (i in 0 until numSubSegs) {
                val x = p0.x + i * delx
                val y = p0.y + i * dely
                if (nearSegments?.isNearer(x, y, maxPointDistance) == true) continue
                val pt = Coordinate(x, y)
                minPtDist.initialize()
                DistanceToPoint.computeDistance(geom, pt, minPtDist)
                maxPointDistance.setMaximum(minPtDist)
            }
        }

        override val isGeometryChanged: Boolean
            get() = false
        override val isDone: Boolean
            get() = false
    }

    /**
     * The segments (and points) of a geometry, to find out without computing the distance of a point to the geometry
     * that it cannot raise the maximum distance: if it is nearer to one of the segments, it is nearer to the geometry.
     * The search starts from the last segment found, since the next point is mostly near the same one.
     */
    internal class NearSegments(private val geom: Geometry) {
        // the ordinates x0, y0, x1, y1 of each segment
        private var ordinates: DoubleArray? = null
        private var size = 0
        private var last = 0

        /**
         * Tests whether the distance of a point to the geometry, as computed by [DistanceToPoint],
         * is less than a maximum distance.
         *
         * @return true if the distance is less, false if it is not or if this is not known
         */
        fun isNearer(x: Double, y: Double, maxDistance: PointPairDistance): Boolean {
            val lowerBound = maxDistance.lowerBound
            // no maximum yet, or none that a squared distance can tell to be greater
            if (!(lowerBound > 0)) return false
            if (ordinates == null) {
                ordinates = DoubleArray(4 * geom.numPoints)
                add(geom)
            }
            val ords = ordinates!!
            var up = last
            var down = last - 4
            while (up < size || down >= 0) {
                if (up < size) {
                    if (squaredDistance(ords, up, x, y) < lowerBound) {
                        last = up
                        return true
                    }
                    up += 4
                }
                if (down >= 0) {
                    if (squaredDistance(ords, down, x, y) < lowerBound) {
                        last = down
                        return true
                    }
                    down -= 4
                }
            }
            return false
        }

        private fun add(geom: Geometry) {
            if (geom is LineString) {
                val coords = geom.coordinates
                for (i in 0 until coords.size - 1) add(coords[i], coords[i + 1])
            } else if (geom is Polygon) {
                add(geom.exteriorRing!!)
                for (i in 0 until geom.getNumInteriorRing()) add(geom.getInteriorRingN(i))
            } else if (geom is GeometryCollection) {
                for (i in 0 until geom.numGeometries) add(geom.getGeometryN(i))
            } else { // a Point, as a segment of zero length
                val coord = geom.coordinate ?: return
                add(coord, coord)
            }
        }

        private fun add(p0: Coordinate, p1: Coordinate) {
            val ords = ordinates!!
            ords[size++] = p0.x
            ords[size++] = p0.y
            ords[size++] = p1.x
            ords[size++] = p1.y
        }

        companion object {
            /**
             * Computes the squared distance of a point to the closest point of a segment,
             * which is the one of [LineSegment.closestPoint] (NaN if this one is).
             */
            private fun squaredDistance(ords: DoubleArray, i: Int, x: Double, y: Double): Double {
                val x0 = ords[i]
                val y0 = ords[i + 1]
                val x1 = ords[i + 2]
                val y1 = ords[i + 3]
                val dx = x1 - x0
                val dy = y1 - y0
                // NaN or infinite for a zero-length segment, whose closest point is an endpoint
                val r = ((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy)
                if (r > 0 && r < 1) return squaredLength(x0 + r * dx - x, y0 + r * dy - y)
                val s0 = squaredLength(x0 - x, y0 - y)
                val s1 = squaredLength(x1 - x, y1 - y)
                return if (s0 < s1) s0 else s1
            }

            private fun squaredLength(dx: Double, dy: Double): Double {
                return dx * dx + dy * dy
            }
        }
    }

    companion object {
        @JvmStatic
        fun distance(g0: Geometry, g1: Geometry): Double {
            val dist = DiscreteHausdorffDistance(g0, g1)
            return dist.distance()
        }

        @JvmStatic
        fun distance(g0: Geometry, g1: Geometry, densifyFrac: Double): Double {
            val dist = DiscreteHausdorffDistance(g0, g1)
            dist.setDensifyFraction(densifyFrac)
            return dist.distance()
        }
    }
}