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
package org.macrofocus.kts.geomgraph.index

import org.macrofocus.kts.algorithm.LineIntersector
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geomgraph.Edge
import org.macrofocus.kts.geomgraph.Node
import org.macrofocus.kts.legacy.Math.abs
import kotlin.jvm.JvmStatic
import kotlin.jvm.JvmField

/**
 * Computes the intersection of line segments,
 * and adds the intersection to the edges containing the segments.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class SegmentIntersector(
    private val li: LineIntersector,
    private val includeProper: Boolean,
    private val recordIsolated: Boolean
) {
    /**
     * These variables keep track of what types of intersections were
     * found during ALL edges that have been intersected.
     */
    private var hasIntersection = false
    private var hasProper = false
    private var hasProperInterior = false

    /**
     * @return the proper intersection point, or `null` if none was found
     */
    // the proper intersection point found
    var properIntersectionPoint: Coordinate? = null
        private set
    private val isSelfIntersection = false

    //private boolean intersectionFound;
    private var numIntersections = 0

    // testing only
    @JvmField var numTests = 0
    private var bdyNodes: Array<Collection<*>>? = null
    fun setBoundaryNodes(
        bdyNodes0: Collection<*>,
        bdyNodes1: Collection<*>
    ) {
        bdyNodes = arrayOf(bdyNodes0, bdyNodes1)
    }

    val isDone: Boolean
        get() = false

    fun hasIntersection(): Boolean {
        return hasIntersection
    }

    /**
     * A proper intersection is an intersection which is interior to at least two
     * line segments.  Note that a proper intersection is not necessarily
     * in the interior of the entire Geometry, since another edge may have
     * an endpoint equal to the intersection, which according to SFS semantics
     * can result in the point being on the Boundary of the Geometry.
     *
     * @return indicates a proper intersection with an interior to at least two line segments
     */
    fun hasProperIntersection(): Boolean {
        return hasProper
    }

    /**
     * A proper interior intersection is a proper intersection which is **not**
     * contained in the set of boundary nodes set for this SegmentIntersector.
     *
     * @return indicates a proper interior intersection
     */
    fun hasProperInteriorIntersection(): Boolean {
        return hasProperInterior
    }

    /**
     * A trivial intersection is an apparent self-intersection which in fact
     * is simply the point shared by adjacent line segments.
     * Note that closed edges require a special check for the point shared by the beginning
     * and end segments.
     *
     * @oaram e0 edge 0
     * @param segIndex0 segment index 0
     * @param e1 edge 1
     * @param segIndex1 segment index 1
     * @return indicates a trivial intersection, a point shared by adjacent line segments
     */
    private fun isTrivialIntersection(e0: Edge, segIndex0: Int, e1: Edge, segIndex1: Int): Boolean {
        if (e0 === e1) {
            if (li.intersectionNum == 1) {
                if (isAdjacentSegments(segIndex0, segIndex1)) return true
                if (e0.isClosed()) {
                    val maxSegIndex: Int = e0.getNumPoints() - 1
                    if ((segIndex0 == 0 && segIndex1 == maxSegIndex)
                        ||  (segIndex1 == 0 && segIndex0 == maxSegIndex)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    /**
     * This method is called by clients of the EdgeIntersector class to test for and add
     * intersections for two segments of the edges being intersected.
     * Note that clients (such as MonotoneChainEdges) may choose not to intersect
     * certain pairs of segments for efficiency reasons.
     */
    fun addIntersections(
        e0: Edge, segIndex0: Int,
        e1: Edge, segIndex1: Int
    ) {
        if (e0 === e1 && segIndex0 == segIndex1) return
        numTests++
        val p00: Coordinate = e0.getCoordinate(segIndex0)
        val p01: Coordinate = e0.getCoordinate(segIndex0 + 1)
        val p10: Coordinate = e1.getCoordinate(segIndex1)
        val p11: Coordinate = e1.getCoordinate(segIndex1 + 1)
        li.computeIntersection(p00, p01, p10, p11)
        //if (li.hasIntersection() && li.isProper()) Debug.println(li);
        /**
         * Always record any non-proper intersections.
         * If includeProper is true, record any proper intersections as well.
         */
        if (li.hasIntersection()) {
            if (recordIsolated) {
                e0.isIsolated = false
                e1.isIsolated = false
            }
            //intersectionFound = true;
            numIntersections++
            // if the segments are adjacent they have at least one trivial intersection,
            // the shared endpoint.  Don't bother adding it if it is the
            // only intersection.
            if (!isTrivialIntersection(e0, segIndex0, e1, segIndex1)) {
                hasIntersection = true
                /**
                 * In certain cases two line segments test as having a proper intersection
                 * via the robust orientation check, but due to roundoff
                 * the computed intersection point is equal to an endpoint.
                 * If the endpoint is a boundary point
                 * the computed point must be included as a node.
                 * If it is not a boundary point the intersection
                 * is recorded as properInterior by logic below.
                 */
                val isBoundaryPt = isBoundaryPoint(li, bdyNodes)
                val isNotProper = !li.isProper() || isBoundaryPt
                if (includeProper || isNotProper) {
                    e0.addIntersections(li, segIndex0, 0)
                    e1.addIntersections(li, segIndex1, 1)
                }
                if (li.isProper()) {
                    properIntersectionPoint = li.getIntersection(0).copy()
                    hasProper = true
                    if (!isBoundaryPt) hasProperInterior = true
                }
            }
        }
    }

    private fun isBoundaryPoint(li: LineIntersector, bdyNodes: Array<Collection<*>>?): Boolean {
        if (bdyNodes == null) return false
        if (isBoundaryPointInternal(li, bdyNodes[0])) return true
        return isBoundaryPointInternal(li, bdyNodes[1])
    }

    private fun isBoundaryPointInternal(li: LineIntersector, bdyNodes: Collection<*>): Boolean {
        val i = bdyNodes.iterator()
        while (i.hasNext()) {
            val node: Node = i.next() as Node
            val pt: Coordinate? = node.getCoordinate()
            if (li.isIntersection(pt)) return true
        }
        return false
    }

    companion object {
        @JvmStatic
        fun isAdjacentSegments(i1: Int, i2: Int): Boolean {
            return abs(i1 - i2) == 1
        }
    }
}