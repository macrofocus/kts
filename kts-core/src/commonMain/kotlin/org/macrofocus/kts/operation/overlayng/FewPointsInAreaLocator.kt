/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.operation.overlayng

import org.macrofocus.kts.algorithm.RayCrossingCounter
import org.macrofocus.kts.algorithm.locate.IndexedPointInAreaLocator
import org.macrofocus.kts.algorithm.locate.PointOnGeometryLocator
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.LineString
import org.macrofocus.kts.geom.util.LinearComponentExtracter
import kotlin.concurrent.Volatile

/**
 * Determines the location of points relative to an areal geometry with the same results as
 * an [IndexedPointInAreaLocator], for operations which often locate only a few points in a geometry.
 * The first points are tested against all segments of the geometry,
 * which costs much less than building the index.
 * The index is built only if more points are located.
 *
 * Both ways count the same crossings:
 * the index only leaves out segments which do not span the Y ordinate of the point,
 * which a [RayCrossingCounter] ignores,
 * and the count does not depend on the order of the segments.
 *
 * Thread-safe, as is an [IndexedPointInAreaLocator]:
 * threads which locate points at the same time may at worst extract the rings or build the index twice,
 * or test a few more points against all segments.
 *
 * @author Luc Girardin
 */
internal class FewPointsInAreaLocator(private val geom: Geometry) : PointOnGeometryLocator {
    @Volatile
    private var index: IndexedPointInAreaLocator? = null

    @Volatile
    private var rings: List<Array<Coordinate>>? = null
    private var scanCount = 0

    override fun locate(p: Coordinate): Int {
        var locator = index
        if (locator == null) {
            if (scanCount < MAX_SCANS) {
                val scanRings = rings ?: extractRings(geom)
                if (scanRings != null) {
                    rings = scanRings
                    scanCount++
                    return scan(p, scanRings)
                }
            }
            locator = IndexedPointInAreaLocator(geom)
            index = locator
            rings = null
        }
        return locator.locate(p)
    }

    companion object {
        /**
         * The number of points to locate without an index.
         * Building the index costs as much as testing all segments for about 20 points.
         */
        private const val MAX_SCANS = 10

        private fun scan(p: Coordinate, rings: List<Array<Coordinate>>): Int {
            val counter = RayCrossingCounter(p)
            val y = p.y
            for (i in rings.indices) {
                val pts = rings[i]
                for (j in 1 until pts.size) {
                    val p0 = pts[j - 1]
                    val p1 = pts[j]
                    if (p0.y < y && p1.y < y || p0.y > y && p1.y > y) continue
                    counter.countSegment(p0, p1)
                    if (counter.isOnSegment) return counter.location
                }
            }
            return counter.location
        }

        /**
         * Extracts the rings which are indexed by an [IndexedPointInAreaLocator].
         *
         * @return the vertices of the rings, or null if some have an Y ordinate which is not finite
         * (for which the index may not find all segments, so it has to be used)
         */
        private fun extractRings(geom: Geometry): List<Array<Coordinate>>? {
            val rings: MutableList<Array<Coordinate>> = ArrayList()
            for (line in LinearComponentExtracter.getLines(geom)) {
                if (!(line as LineString).isClosed) continue
                val pts = line.coordinates
                for (p in pts) {
                    if (!p.y.isFinite()) return null
                }
                rings.add(pts)
            }
            return rings
        }
    }
}
