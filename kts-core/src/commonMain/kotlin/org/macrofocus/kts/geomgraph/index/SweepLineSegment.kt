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

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geomgraph.Edge

/**
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class SweepLineSegment(edge: Edge, ptIndex: Int) {
    var edge: Edge
    var pts: Array<Coordinate>
    var ptIndex: Int

    init {
        this.edge = edge
        this.ptIndex = ptIndex
        pts = edge.getCoordinates()
    }

    val minX: Double
        get() {
            val x1 = pts[ptIndex].x
            val x2 = pts[ptIndex + 1].x
            return if (x1 < x2) x1 else x2
        }
    val maxX: Double
        get() {
            val x1 = pts[ptIndex].x
            val x2 = pts[ptIndex + 1].x
            return if (x1 > x2) x1 else x2
        }

    fun computeIntersections(ss: SweepLineSegment?, si: SegmentIntersector) {
        si.addIntersections(edge, ptIndex, ss!!.edge, ss.ptIndex)
    }
}