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
package org.macrofocus.kts.simplify

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.CoordinateArrays
import org.macrofocus.kts.geom.CoordinateList
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.legacy.Math.abs
import org.macrofocus.kts.legacy.Math.sqrt

/**
 * Simplifies a linestring (sequence of points) using
 * the standard Douglas-Peucker algorithm.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
internal class DouglasPeuckerLineSimplifier(private val pts: Array<Coordinate>) {
    private lateinit var usePt: BooleanArray
    private var distanceTolerance = 0.0
    private var isPreserveEndpoint = false

    /**
     * Sets the distance tolerance for the simplification.
     * All vertices in the simplified linestring will be within this
     * distance of the original linestring.
     *
     * @param distanceTolerance the approximation tolerance to use
     */
    fun setDistanceTolerance(distanceTolerance: Double) {
        this.distanceTolerance = distanceTolerance
    }

    private fun setPreserveEndpoint(isPreserveEndpoint: Boolean) {
        this.isPreserveEndpoint = isPreserveEndpoint
    }

    fun simplify(): Array<Coordinate> {
        usePt = BooleanArray(pts.size)
        for (i in pts.indices) {
            usePt[i] = true
        }
        simplifySection(0, pts.size - 1)
        val coordList = CoordinateList()
        for (i in pts.indices) {
            if (usePt[i]) coordList.add(Coordinate(pts[i]))
        }

        if (!isPreserveEndpoint && CoordinateArrays.isRing(pts)) {
            simplifyRingEndpoint(coordList)
        }

        return coordList.toCoordinateArray()
    }

    private fun simplifyRingEndpoint(pts: CoordinateList) {
        //-- avoid collapsing triangles
        if (pts.size < 4) return
        //-- base segment for endpoint
        seg.p0 = pts[1]
        seg.p1 = pts[pts.size - 2]
        val distance = seg.distance(pts[0])
        if (distance <= distanceTolerance) {
            pts.removeAt(0)
            pts.removeAt(pts.size - 1)
            pts.closeRing()
        }
    }

    private val seg = LineSegment()
    private val maxDistanceResult = DoubleArray(1)
    private fun simplifySection(i: Int, j: Int) {
        if (i + 1 == j) {
            return
        }
        val maxIndex = findFurthestPoint(pts, i, j, maxDistanceResult)
        val maxDistance = maxDistanceResult[0]
        if (maxDistance <= distanceTolerance) {
            for (k in i + 1 until j) {
                usePt[k] = false
            }
        } else {
            simplifySection(i, maxIndex)
            simplifySection(maxIndex, j)
        }
    }

    companion object {
        /**
         * Factor which makes the sum of the ordinate deltas an upper bound of a computed distance,
         * whatever the rounding errors of both.
         */
        private const val DISTANCE_BOUND_FACTOR = 1 + 1e-12

        /**
         * Finds the vertex of a section of a line which is furthest from the segment between the ends of the section
         * (the first one, if several are at the same distance).
         * The distances are computed as [org.macrofocus.kts.algorithm.Distance.pointToSegment] does, with the terms
         * which only depend on the segment computed once.
         *
         * @param pts the vertices of the line
         * @param i the start index of the section
         * @param j the end index of the section
         * @param maxDistance receives the distance of the furthest vertex, or -1 if there is none
         * @return the index of the furthest vertex, or i if there is none
         */
        internal fun findFurthestPoint(pts: Array<Coordinate>, i: Int, j: Int, maxDistance: DoubleArray): Int {
            val a = pts[i]
            val b = pts[j]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val isPoint = a.x == b.x && a.y == b.y
            val len2 = dx * dx + dy * dy
            val len = sqrt(len2)
            var maxDist = -1.0
            var maxIndex = i
            for (k in i + 1 until j) {
                val p = pts[k]
                val r = if (isPoint) 0.0 else ((p.x - a.x) * dx + (p.y - a.y) * dy) / len2
                val distance: Double
                if (r <= 0.0 || r >= 1.0) {
                    val end = if (r <= 0.0) a else b
                    //-- skip the costly distance if it can not be larger than the maximum
                    if ((abs(p.x - end.x) + abs(p.y - end.y)) * DISTANCE_BOUND_FACTOR < maxDist) continue
                    distance = p.distance(end)
                } else {
                    val s = ((a.y - p.y) * dx - (a.x - p.x) * dy) / len2
                    distance = abs(s) * len
                }
                if (distance > maxDist) {
                    maxDist = distance
                    maxIndex = k
                }
            }
            maxDistance[0] = maxDist
            return maxIndex
        }

        fun simplify(pts: Array<Coordinate>, distanceTolerance: Double, isPreserveEndpoint: Boolean): Array<Coordinate> {
            val simp = DouglasPeuckerLineSimplifier(pts)
            simp.setDistanceTolerance(distanceTolerance)
            simp.setPreserveEndpoint(isPreserveEndpoint)
            return simp.simplify()
        }
    }
}