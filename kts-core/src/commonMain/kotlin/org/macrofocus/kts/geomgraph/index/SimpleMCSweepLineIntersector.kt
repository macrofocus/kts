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

/**
 * @version 1.7
 */
import org.macrofocus.kts.geomgraph.Edge

/**
 * Finds all intersections in one or two sets of edges,
 * using an x-axis sweepline algorithm in conjunction with Monotone Chains.
 * While still O(n^2) in the worst case, this algorithm
 * drastically improves the average-case time.
 * The use of MonotoneChains as the items in the index
 * seems to offer an improvement in performance over a sweep-line alone.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class SimpleMCSweepLineIntersector
/**
 * A SimpleMCSweepLineIntersector creates monotone chains from the edges
 * and compares them using a simple sweep-line along the x-axis.
 */
    : EdgeSetIntersector() {
    var events: MutableList<SweepLineEvent> = ArrayList()

    // statistics information
    var nOverlaps = 0
    override fun computeIntersections(
        edges: MutableList<Edge>,
        si: SegmentIntersector,
        testAllSegments: Boolean
    ) {
        if (testAllSegments) addEdges(edges, null) else addEdges(edges)
        computeIntersections(si)
    }

    override fun computeIntersections(
        edges0: MutableList<Edge>,
        edges1: MutableList<Edge>,
        si: SegmentIntersector
    ) {
        addEdges(edges0, edges0)
        addEdges(edges1, edges1)
        computeIntersections(si)
    }

    private fun addEdges(edges: MutableList<Edge>) {
        val i: Iterator<*> = edges.iterator()
        while (i.hasNext()) {
            val edge: Edge = i.next() as Edge
            // edge is its own group
            addEdge(edge, edge)
        }
    }

    private fun addEdges(edges: MutableList<Edge>, edgeSet: Any?) {
        val i: Iterator<*> = edges.iterator()
        while (i.hasNext()) {
            val edge: Edge = i.next() as Edge
            addEdge(edge, edgeSet)
        }
    }

    private fun addEdge(edge: Edge, edgeSet: Any?) {
        val mce: MonotoneChainEdge = edge.getMonotoneChainEdge()
        val startIndex: IntArray = mce.startIndexes
        for (i in 0 until startIndex.size - 1) {
            val mc = MonotoneChain(mce, i)
            val insertEvent: SweepLineEvent =
                SweepLineEvent(edgeSet, mce.getMinX(i), mc)
            events.add(insertEvent)
            events.add(SweepLineEvent(mce.getMaxX(i), insertEvent))
        }
    }

    /**
     * Because Delete Events have a link to their corresponding Insert event,
     * it is possible to compute exactly the range of events which must be
     * compared to a given Insert event object.
     */
    private fun prepareEvents() {
        events.sort()
        // set DELETE event indexes
        for (i in events.indices) {
            val ev: SweepLineEvent = events[i]
            if (ev.isDelete) {
                ev.insertEvent!!.deleteEventIndex = i
            }
        }
    }

    private fun computeIntersections(si: SegmentIntersector) {
        nOverlaps = 0
        prepareEvents()
        // the insert events in order, and the number of them before each event
        val inserts = arrayOfNulls<SweepLineEvent>(events.size)
        val insertIndex = IntArray(events.size)
        var insertCount = 0
        for (i in events.indices) {
            val ev: SweepLineEvent = events[i]
            insertIndex[i] = insertCount
            if (ev.isInsert) {
                inserts[insertCount++] = ev
            }
        }
        for (i in events.indices) {
            val ev: SweepLineEvent = events[i]
            if (ev.isInsert) {
                processOverlaps(insertIndex[i], insertIndex[ev.deleteEventIndex], ev, inserts, si)
            }
            if (si.isDone) {
                break
            }
        }
    }

    private fun processOverlaps(
        start: Int,
        end: Int,
        ev0: SweepLineEvent,
        inserts: Array<SweepLineEvent?>,
        si: SegmentIntersector
    ) {
        val mc0: MonotoneChain = ev0.`object` as MonotoneChain
        /**
         * Since we might need to test for self-intersections,
         * include current INSERT event object in list of event objects to test.
         */
        for (i in start until end) {
            val ev1: SweepLineEvent = inserts[i]!!
            // don't compare edges in same group, if labels are present
            if (!ev0.isSameLabel(ev1)) {
                val mc1: MonotoneChain = ev1.`object` as MonotoneChain
                mc0.computeIntersections(mc1, si)
                nOverlaps++
            }
        }
    }
}