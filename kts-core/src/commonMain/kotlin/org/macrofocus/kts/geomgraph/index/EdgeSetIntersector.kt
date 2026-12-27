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

import org.macrofocus.kts.geomgraph.Edge

/**
 * @version 1.7
 */
/**
 * An EdgeSetIntersector computes all the intersections between the
 * edges in the set.  It adds the computed intersections to each edge
 * they are found on.  It may be used in two scenarios:
 *
 *  * determining the internal intersections between a single set of edges
 *  * determining the mutual intersections between two different sets of edges
 *
 * It uses a [SegmentIntersector] to compute the intersections between
 * segments and to record statistics about what kinds of intersections were found.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
abstract class EdgeSetIntersector {
    /**
     * Computes all self-intersections between edges in a set of edges,
     * allowing client to choose whether self-intersections are computed.
     *
     * @param edges a list of edges to test for intersections
     * @param si the SegmentIntersector to use
     * @param testAllSegments true if self-intersections are to be tested as well
     */
    abstract fun computeIntersections(
        edges: MutableList<Edge>,
        si: SegmentIntersector,
        testAllSegments: Boolean
    )

    /**
     * Computes all mutual intersections between two sets of edges.
     * @param edges0 set of edges
     * @param edges1 set of edges
     * @param si segment intersector
     */
    abstract fun computeIntersections(
        edges0: MutableList<Edge>,
        edges1: MutableList<Edge>,
        si: SegmentIntersector
    )
}