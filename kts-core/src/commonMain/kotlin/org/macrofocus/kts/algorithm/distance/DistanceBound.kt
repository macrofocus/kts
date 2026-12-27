/*
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.algorithm.distance

import org.macrofocus.kts.algorithm.Distance
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.math.MathUtil.min
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Bounds on squared distances, which tell most distances that are only computed to be compared from one another
 * without computing them (`hypot` is an order of magnitude slower than the squared distance).
 * The bounds leave a margin around the distance, inside of which they tell nothing and the distance has to be computed:
 * far wider than the rounding errors of the squares and of `hypot` (a few ulps, 1e-15) on all platforms,
 * and with an absolute part above the squares which underflow. So they never contradict a comparison of the distances.
 * They tell nothing either (all comparisons are false) if an ordinate or the distance is NaN, nor if a square overflows
 * in a way that could matter.
 *
 * @author Luc Girardin
 */
internal object DistanceBound {
    private const val MARGIN = 1e-12
    private const val UNDERFLOW_MARGIN = 1e-300

    /**
     * Computes a bound such that `dx * dx + dy * dy > upper(distance)` implies `hypot(dx, dy) > distance`.
     *
     * @param distance a distance (zero or positive, or NaN)
     * @return the upper bound of the squared distance
     */
    fun upper(distance: Double): Double {
        return upperOfSquare(distance * distance)
    }

    /**
     * Computes the bound of [upper] from the squared distance, if the distance itself is not needed.
     *
     * @param squaredDistance the squared distance, computed as `dx * dx + dy * dy`
     * @return the upper bound of the squared distance
     */
    fun upperOfSquare(squaredDistance: Double): Double {
        return squaredDistance * (1 + MARGIN) + UNDERFLOW_MARGIN
    }

    /**
     * Computes a bound such that `dx * dx + dy * dy < lower(distance)` implies `hypot(dx, dy) < distance`.
     *
     * @param distance a distance (zero or positive, or NaN)
     * @return the lower bound of the squared distance (negative or NaN if there is none)
     */
    fun lower(distance: Double): Double {
        val lower = distance * distance * (1 - MARGIN) - UNDERFLOW_MARGIN
        return if (lower < Double.POSITIVE_INFINITY) lower else Double.NaN
    }

    /**
     * Computes the distance from a point to a line segment exactly as [Distance.pointToSegment],
     * unless a squared distance tells that it is greater than a distance.
     *
     * @param p the point
     * @param A a point of the segment
     * @param B another point of the segment
     * @param upper the upper bound of the squared distance
     * @return the distance, or [Double.POSITIVE_INFINITY] if it is greater than the distance of the bound
     */
    fun pointToSegment(p: Coordinate, A: Coordinate, B: Coordinate, upper: Double): Double {
        val abx = B.x - A.x
        val aby = B.y - A.y
        // if start = end, then just compute distance to one of the endpoints
        if (A.x == B.x && A.y == B.y) return pointToPoint(p, A, upper)

        val len2 = abx * abx + aby * aby
        val r = ((p.x - A.x) * abx + (p.y - A.y) * aby) / len2
        if (r <= 0.0) return pointToPoint(p, A, upper)
        if (r >= 1.0) return pointToPoint(p, B, upper)

        val s = ((A.y - p.y) * abx - (A.x - p.x) * aby) / len2
        return abs(s) * sqrt(len2)
    }

    /**
     * Computes the distance between two line segments exactly as [Distance.segmentToSegment],
     * unless the squared distances tell that it is greater than a distance.
     *
     * @param A a point of one segment
     * @param B another point of one segment
     * @param C a point of the other segment
     * @param D another point of the other segment
     * @param upper the upper bound of the squared distance
     * @return the distance, or [Double.POSITIVE_INFINITY] if it is greater than the distance of the bound
     */
    fun segmentToSegment(A: Coordinate, B: Coordinate, C: Coordinate, D: Coordinate, upper: Double): Double {
        // check for zero-length segments
        if (A == B) return pointToSegment(A, C, D, upper)
        if (C == D) return pointToSegment(D, A, B, upper)

        // AB and CD are line segments
        if (Envelope.intersects(A, B, C, D)) {
            val denom = (B.x - A.x) * (D.y - C.y) - (B.y - A.y) * (D.x - C.x)
            if (denom != 0.0) {
                val r_num = (A.y - C.y) * (D.x - C.x) - (A.x - C.x) * (D.y - C.y)
                val s_num = (A.y - C.y) * (B.x - A.x) - (A.x - C.x) * (B.y - A.y)
                val s = s_num / denom
                val r = r_num / denom
                // segments intersect
                if (!(r < 0 || r > 1 || s < 0 || s > 1)) return 0.0
            }
        }
        // infinite if they all are too large, else the ones which are do not matter
        return min(
            pointToSegment(A, C, D, upper),
            pointToSegment(B, C, D, upper),
            pointToSegment(C, A, B, upper),
            pointToSegment(D, A, B, upper)
        )
    }

    /**
     * Tests whether the closest point of a line segment to a point, as computed by [LineSegment.closestPoint],
     * is farther from the point than a distance, as far as the squared distance can tell.
     *
     * @param p0 a point of the segment
     * @param p1 another point of the segment
     * @param p the point
     * @param upper the upper bound of the squared distance
     * @return true if the distance is greater, false if it is not or if this is not known
     */
    fun isFarther(p0: Coordinate, p1: Coordinate, p: Coordinate, upper: Double): Boolean {
        val dx = p1.x - p0.x
        val dy = p1.y - p0.y
        // NaN or infinite for a zero-length segment, whose closest point is an endpoint
        val r = ((p.x - p0.x) * dx + (p.y - p0.y) * dy) / (dx * dx + dy * dy)
        if (r > 0 && r < 1) {
            return squaredDistance(p0.x + r * dx, p0.y + r * dy, p) > upper
        }
        return squaredDistance(p0.x, p0.y, p) > upper && squaredDistance(p1.x, p1.y, p) > upper
    }

    private fun squaredDistance(x: Double, y: Double, p: Coordinate): Double {
        val dx = x - p.x
        val dy = y - p.y
        return dx * dx + dy * dy
    }

    private fun pointToPoint(p: Coordinate, q: Coordinate, upper: Double): Double {
        val dx = p.x - q.x
        val dy = p.y - q.y
        if (dx * dx + dy * dy > upper) return Double.POSITIVE_INFINITY
        return p.distance(q)
    }
}
