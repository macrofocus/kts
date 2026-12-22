/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2022 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.operation.overlay.snap

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.CoordinateList
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.geom.LineString
import org.macrofocus.kts.noding.DistanceFilter
import kotlin.math.sqrt

/**
 * Snaps the vertices and segments of a [LineString]
 * to a set of target snap vertices.
 * A snap distance tolerance is used to control where snapping is performed.
 *
 * The implementation handles empty geometry and empty snap vertex sets.
 *
 * @author Martin Davis
 * @author Luc Girardin
 * @version 1.7
 */
class LineStringSnapper(private val srcPts: Array<Coordinate>, private val snapTolerance: Double) {
    private val seg = LineSegment() // for reuse during snapping
    private var allowSnappingToSourceVertices = false
    private var isClosed = false

    private val maxDelta = DistanceFilter.maxDelta(snapTolerance)

    /**
     * Creates a new snapper using the points in the given [LineString]
     * as source snap points.
     *
     * @param srcLine a LineString to snap (may be empty)
     * @param snapTolerance the snap tolerance to use
     */
    constructor(srcLine: LineString, snapTolerance: Double) : this(srcLine.coordinates, snapTolerance)

    fun setAllowSnappingToSourceVertices(allowSnappingToSourceVertices: Boolean) {
        this.allowSnappingToSourceVertices = allowSnappingToSourceVertices
    }

    /**
     * Snaps the vertices and segments of the source LineString
     * to the given set of snap vertices.
     *
     * @param snapPts the vertices to snap to
     * @return a list of the snapped points
     */
    fun snapTo(snapPts: Array<Coordinate>): Array<Coordinate> {
        return snapTo(snapPts, isSortedByX(snapPts))
    }

    /**
     * Snaps the vertices and segments of the source LineString
     * to the given set of snap vertices.
     *
     * @param snapPts the vertices to snap to
     * @param isSnapSorted the result of [isSortedByX] for the snap vertices
     * (if true, only the ones with a nearby X are checked)
     * @return a list of the snapped points
     */
    internal fun snapTo(snapPts: Array<Coordinate>, isSnapSorted: Boolean): Array<Coordinate> {
        val coordList = CoordinateList(srcPts)
        snapVertices(coordList, snapPts, isSnapSorted)
        snapSegments(coordList, snapPts, isSnapSorted)
        return coordList.toCoordinateArray()
    }

    /**
     * Snap source vertices to vertices in the target.
     *
     * @param srcCoords the points to snap
     * @param snapPts the points to snap to
     * @param isSnapSorted whether the points to snap to are sorted by X
     */
    private fun snapVertices(srcCoords: CoordinateList, snapPts: Array<Coordinate>, isSnapSorted: Boolean) {
        // try snapping vertices
        // if src is a ring then don't snap final vertex
        val end = if (isClosed) srcCoords.size - 1 else srcCoords.size
        for (i in 0 until end) {
            val snapVert = findSnapForVertex(srcCoords[i], snapPts, isSnapSorted)
            if (snapVert != null) {
                // update src with snap pt
                srcCoords[i] = Coordinate(snapVert)
                // keep final closing point in synch (rings only)
                if (i == 0 && isClosed) srcCoords[srcCoords.size - 1] = Coordinate(snapVert)
            }
        }
    }

    private fun findSnapForVertex(pt: Coordinate, snapPts: Array<Coordinate>, isSnapSorted: Boolean): Coordinate? {
        // if sorted, the points before the first and after the break are too far in X
        val first = if (isSnapSorted) firstSnapIndex(snapPts, pt.x, maxDelta) else 0
        for (i in first until snapPts.size) {
            val snapPt = snapPts[i]
            if (isSnapSorted && snapPt.x - pt.x > maxDelta) break
            // neither equal nor within the tolerance
            if (DistanceFilter.isFar(pt, snapPt, maxDelta)) continue
            // if point is already equal to a src pt, don't snap
            if (pt.equals2D(snapPt)) return null
            if (pt.distance(snapPt) < snapTolerance) return snapPt
        }
        return null
    }

    /**
     * Snap segments of the source to nearby snap vertices.
     * Source segments are "cracked" at a snap vertex.
     * A single input segment may be snapped several times
     * to different snap vertices.
     *
     * For each distinct snap vertex, at most one source segment
     * is snapped to.  This prevents "cracking" multiple segments
     * at the same point, which would likely cause
     * topology collapse when being used on polygonal linework.
     *
     * @param srcCoords the coordinates of the source linestring to be snapped
     * @param snapPts the target snap vertices
     * @param isSnapSorted whether the target snap vertices are sorted by X
     */
    private fun snapSegments(srcCoords: CoordinateList, snapPts: Array<Coordinate>, isSnapSorted: Boolean) {
        // guard against empty input
        if (snapPts.isEmpty()) return
        var distinctPtCount = snapPts.size

        // check for duplicate snap pts when they are sourced from a linear ring.  
        // TODO: Need to do this better - need to check *all* snap points for dups (using a Set?)
        if (snapPts[0].equals2D(snapPts[snapPts.size - 1])) distinctPtCount = snapPts.size - 1
        val blocks = SegmentBlocks(srcCoords)
        // if sorted, the points before the first and after the break are too far in X from all segments
        val first = if (isSnapSorted) blocks.firstSnapIndex(snapPts) else 0
        for (i in first until distinctPtCount) {
            val snapPt = snapPts[i]
            if (isSnapSorted && blocks.isAllLeftOf(snapPt)) break
            if (blocks.isAllFar(snapPt)) continue
            val index = findSegmentIndexToSnap(snapPt, srcCoords, blocks)
            /*
       * If a segment to snap to was found, "crack" it at the snap pt.
       * The new pt is inserted immediately into the src segment list,
       * so that subsequent snapping will take place on the modified segments.
       * Duplicate points are not added.
       */if (index >= 0) {
                srcCoords.add(index + 1, Coordinate(snapPt), false)
                blocks.segmentSplit(index)
            }
        }
    }

    /**
     * Finds a src segment which snaps to (is close to) the given snap point.
     *
     * Only a single segment is selected for snapping.
     * This prevents multiple segments snapping to the same snap vertex,
     * which would almost certainly cause invalid geometry
     * to be created.
     * (The heuristic approach to snapping used here
     * is really only appropriate when
     * snap pts snap to a unique spot on the src geometry.)
     *
     * Also, if the snap vertex occurs as a vertex in the src coordinate list,
     * no snapping is performed.
     *
     * @param snapPt the point to snap to
     * @param srcCoords the source segment coordinates
     * @param blocks the blocks of the source segments
     * @return the index of the snapped segment
     * or -1 if no segment snaps to the snap point
     */
    private fun findSegmentIndexToSnap(snapPt: Coordinate, srcCoords: CoordinateList, blocks: SegmentBlocks): Int {
        var minDist = Double.MAX_VALUE
        var snapIndex = -1
        var end = 0
        for (block in blocks.segCount.indices) {
            val start = end
            end += blocks.segCount[block]
            // skip segments which have not the snap pt as an endpoint and are not within the tolerance
            if (blocks.isFar(snapPt, block)) continue
            for (i in start until end) {
                val p0 = srcCoords[i]
                val p1 = srcCoords[i + 1]
                if (DistanceFilter.isFar(snapPt, p0, p1, maxDelta)) continue
                seg.p0 = p0
                seg.p1 = p1
                /**
                 * Check if the snap pt is equal to one of the segment endpoints.
                 *
                 * If the snap pt is already in the src list, don't snap at all.
                 */
                if (seg.p0.equals2D(snapPt) || seg.p1.equals2D(snapPt)) {
                    if (allowSnappingToSourceVertices) continue else return -1
                }
                val dist = seg.distance(snapPt)
                if (dist < snapTolerance && dist < minDist) {
                    minDist = dist
                    snapIndex = i
                }
            }
        }
        return snapIndex
    }

    /**
     * The source segments in blocks of successive segments, with the envelopes of the blocks,
     * to skip most of the segments which are far from a snap point.
     */
    private inner class SegmentBlocks(private val srcCoords: CoordinateList) {
        /** The number of segments of each block. */
        val segCount: IntArray

        /** minX, minY, maxX, maxY of each block, then of all the segments. */
        private val env: DoubleArray

        init {
            val n = srcCoords.size - 1
            val blockSize = if (n > 64) sqrt(n.toDouble()).toInt() else 8
            segCount = IntArray(if (n > 0) (n - 1) / blockSize + 1 else 0)
            env = DoubleArray(4 * segCount.size + 4) { if (it % 4 < 2) Double.POSITIVE_INFINITY else Double.NEGATIVE_INFINITY }
            for (i in 0 until n) {
                segCount[i / blockSize]++
                expandToInclude(i / blockSize, i)
            }
        }

        /** Updates the blocks when a vertex has been inserted in a segment. */
        fun segmentSplit(index: Int) {
            var block = 0
            var end = segCount[0]
            while (index >= end) end += segCount[++block]
            segCount[block]++
            expandToInclude(block, index)
            expandToInclude(block, index + 1)
        }

        fun isFar(p: Coordinate, block: Int): Boolean {
            val e = 4 * block
            return DistanceFilter.isFar(p, env[e], env[e + 1], env[e + 2], env[e + 3], maxDelta)
        }

        /** Tests whether a point is far from all segments. */
        fun isAllFar(p: Coordinate): Boolean {
            return isFar(p, segCount.size)
        }

        /** Tests whether all segments are far to the left of a point, and so of the points with a larger X. */
        fun isAllLeftOf(p: Coordinate): Boolean {
            return p.x - env[env.size - 2] > margin()
        }

        /** Finds the first of the sorted snap points which is not far to the left of all segments. */
        fun firstSnapIndex(snapPts: Array<Coordinate>): Int {
            return firstSnapIndex(snapPts, env[env.size - 4], margin())
        }

        /** The margin of [isFar] for all segments. */
        private fun margin(): Double {
            val e = env.size - 4
            return DistanceFilter.margin(env[e], env[e + 1], env[e + 2], env[e + 3], maxDelta)
        }

        private fun expandToInclude(block: Int, segIndex: Int) {
            val p0 = srcCoords[segIndex]
            val p1 = srcCoords[segIndex + 1]
            expandToInclude(block, p0.x, p0.y)
            expandToInclude(block, p1.x, p1.y)
            if (DistanceFilter.isTiny(p0, p1)) {
                // no point is far from an infinite envelope
                expandToInclude(block, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY)
                expandToInclude(block, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY)
            }
        }

        private fun expandToInclude(block: Int, x: Double, y: Double) {
            expandEnvelope(4 * block, x, y)
            expandEnvelope(4 * segCount.size, x, y)
        }

        /** Expands an envelope. NaN is left out: no snap point is equal to it or at a distance from its segments. */
        private fun expandEnvelope(e: Int, x: Double, y: Double) {
            if (x < env[e]) env[e] = x
            if (y < env[e + 1]) env[e + 1] = y
            if (x > env[e + 2]) env[e + 2] = x
            if (y > env[e + 3]) env[e + 3] = y
        }
    }

    companion object {
        private fun isClosed(pts: Array<Coordinate>): Boolean {
            return if (pts.size <= 1) false else pts[0].equals2D(pts[pts.size - 1])
        }

        /**
         * Tests whether points are in ascending order of X (without NaN).
         */
        internal fun isSortedByX(pts: Array<Coordinate>): Boolean {
            for (i in 1 until pts.size) {
                if (!(pts[i - 1].x <= pts[i].x)) return false
            }
            return true
        }

        /**
         * Finds the first of the points sorted by X which is not to the left of the given X by more than the given delta
         * (a test which holds for all points before the ones for which it does not, as rounding keeps the order).
         */
        private fun firstSnapIndex(snapPts: Array<Coordinate>, x: Double, maxDelta: Double): Int {
            var low = 0
            var high = snapPts.size
            while (low < high) {
                val mid = (low + high) ushr 1
                if (x - snapPts[mid].x > maxDelta) low = mid + 1 else high = mid
            }
            return low
        }

    }

    /**
     * Creates a new snapper using the given points
     * as source points to be snapped.
     *
     * @param srcPts the points to snap
     * @param snapTolerance the snap tolerance to use
     */
    init {
        isClosed = isClosed(srcPts)
    }
}