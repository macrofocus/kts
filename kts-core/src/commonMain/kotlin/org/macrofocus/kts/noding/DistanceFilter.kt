/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.noding

import org.macrofocus.kts.geom.Coordinate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Fast tests which tell that a point is too far from a point or a segment for the distance
 * computed by [Coordinate.distance] or [org.macrofocus.kts.algorithm.Distance.pointToSegment]
 * to be below (or equal to) a tolerance, to avoid computing it.
 * They are conservative: they take the rounding of the computed distance into account,
 * and they are false for NaN, so that the outcome is always the one of comparing the computed distance.
 *
 * They only compare the difference in X and in Y with the tolerance.
 * The difference is computed with a relative error of `u = 2^-53`, and
 * `hypot(dx, dy)` is at least `max(|dx|, |dy|)` but for an error of a few `u`,
 * which is much less than the slack of [maxDelta].
 *
 * The distance to a segment of length `d`, not beyond its endpoints, is computed from a cross product divided by `d`,
 * the terms of which are at most `(h + d) * d` for a point at the distance `h` from the line.
 * With their rounding, and the one of the projection (which can take a point slightly beyond an endpoint for
 * one which is not), the result is at least `g * (1 - 30u) - 30u * d` for a point
 * at the distance `g` from the envelope of the segment. The slack of [maxDelta] covers the first error,
 * the one in proportion to the size of the envelope the second one.
 * Overflow gives an infinite or NaN margin (never far) or distance (never below a tolerance,
 * but note that a NaN distance is not above it either),
 * underflow is excluded by [isTiny].
 *
 * @author Luc Girardin
 */
internal object DistanceFilter {
    /** The slack of the difference in X or Y, in proportion to the size of the envelope of the segment. */
    private const val SIZE_SLACK = 1e-14

    /** The size below which the products of two differences in X or Y do not overflow. */
    private const val MAX_SIZE = 1e150

    /**
     * The difference in X or Y above which a distance is not below the tolerance.
     */
    fun maxDelta(tolerance: Double): Double {
        return tolerance * (1 + 1e-12)
    }

    /**
     * Tests whether the points are so far from each other that they are not equal
     * and the computed distance is not below the tolerance.
     */
    fun isFar(p: Coordinate, q: Coordinate, maxDelta: Double): Boolean {
        return abs(p.x - q.x) > maxDelta || abs(p.y - q.y) > maxDelta
    }

    /**
     * Tests whether a point is so far from a segment that it is not equal to an endpoint
     * and the computed distance to the segment is not below the tolerance.
     */
    fun isFar(p: Coordinate, p0: Coordinate, p1: Coordinate, maxDelta: Double): Boolean {
        val isX = p0.x < p1.x
        val isY = p0.y < p1.y
        val minX = if (isX) p0.x else p1.x
        val minY = if (isY) p0.y else p1.y
        val maxX = if (isX) p1.x else p0.x
        val maxY = if (isY) p1.y else p0.y
        return isFar(p, minX, minY, maxX, maxY, maxDelta) && !isTiny(p0, p1)
    }

    /**
     * Tests whether two segments are so far from each other that the endpoints
     * of each of them are far (see above) from the other one, with a computed distance which is
     * above the tolerance. That excludes the sizes for which the distance can be NaN by overflow.
     */
    fun isFar(p0: Coordinate, p1: Coordinate, q0: Coordinate, q1: Coordinate, maxDelta: Double): Boolean {
        val minPX = min(p0.x, p1.x)
        val maxPX = max(p0.x, p1.x)
        val minPY = min(p0.y, p1.y)
        val maxPY = max(p0.y, p1.y)
        val minQX = min(q0.x, q1.x)
        val maxQX = max(q0.x, q1.x)
        val minQY = min(q0.y, q1.y)
        val maxQY = max(q0.y, q1.y)
        val margin = margin(minPX, minPY, maxPX, maxPY, margin(minQX, minQY, maxQX, maxQY, maxDelta))
        return (minPX - maxQX > margin || minQX - maxPX > margin || minPY - maxQY > margin || minQY - maxPY > margin)
                && !isTiny(p0, p1) && !isTiny(q0, q1)
                && max(maxPX, maxQX) - min(minPX, minQX) < MAX_SIZE && max(maxPY, maxQY) - min(minPY, minQY) < MAX_SIZE
    }

    /**
     * Tests whether a point is so far from an envelope that it is far (see above)
     * from all the segments in the envelope, except the [isTiny] ones.
     */
    fun isFar(p: Coordinate, minX: Double, minY: Double, maxX: Double, maxY: Double, maxDelta: Double): Boolean {
        val margin = margin(minX, minY, maxX, maxY, maxDelta)
        return p.x - maxX > margin || minX - p.x > margin || p.y - maxY > margin || minY - p.y > margin
    }

    /**
     * The distance in X or Y from an envelope above which a point is far from it.
     */
    fun margin(minX: Double, minY: Double, maxX: Double, maxY: Double, maxDelta: Double): Double {
        return maxDelta + ((maxX - minX) + (maxY - minY)) * SIZE_SLACK
    }

    /**
     * Tests whether a segment is so short (but not of length zero) that the square of its length,
     * used to compute the distance to it, loses precision by underflow.
     */
    fun isTiny(p0: Coordinate, p1: Coordinate): Boolean {
        val dx = abs(p1.x - p0.x)
        val dy = abs(p1.y - p0.y)
        return dx < 1e-140 && dy < 1e-140 && (dx > 0.0 || dy > 0.0)
    }
}
