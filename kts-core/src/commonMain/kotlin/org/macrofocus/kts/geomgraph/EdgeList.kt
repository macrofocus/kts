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
package org.macrofocus.kts.geomgraph

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.CoordinateArrays
import org.macrofocus.kts.legacy.map.TreeMap
import org.macrofocus.kts.noding.OrientedCoordinateArray
import kotlin.math.min

/**
 * A EdgeList is a list of Edges.  It supports locating edges
 * that are pointwise equals to a target edge.
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class EdgeList {
    private val edges: MutableList<Edge> = ArrayList()

    /**
     * An index of the edges, for fast lookup.
     * It finds the same edges as a map ordered by [OrientedCoordinateArray],
     * as the arrays which compare as equal are the ones with equal points in the direction of their orientation.
     */
    private val edgeMap: MutableMap<EdgeKey, Edge> = HashMap()

    /**
     * The keys of the edges in the order they were added, to create [ocaMap].
     */
    private val keys: MutableList<EdgeKey> = ArrayList()

    /**
     * The index used instead of [edgeMap] once there is an edge with a NaN ordinate (or without points).
     * NaN compares as equal to any ordinate, so what is found then depends on the comparisons made by the tree.
     */
    private var ocaMap: MutableMap<OrientedCoordinateArray, Any?>? = null

    /**
     * Insert an edge unless it is already in the list
     *
     * @param e Edge
     */
    fun add(e: Edge) {
        edges.add(e)
        addToIndex(EdgeKey(e.getCoordinates()), e)
    }

    /**
     * Inserts an edge unless there is an equal edge already in the list, which is returned.
     *
     * @param e Edge
     * @return the equal edge already in the list, or null if the edge was added
     */
    internal fun addIfAbsent(e: Edge): Edge? {
        val key = EdgeKey(e.getCoordinates())
        val equalEdge = findEqualEdge(key)
        if (equalEdge == null) {
            edges.add(e)
            addToIndex(key, e)
        }
        return equalEdge
    }

    private fun addToIndex(key: EdgeKey, e: Edge) {
        val ocaMap = getOcaMap(key)
        if (ocaMap != null) {
            ocaMap[OrientedCoordinateArray(key.pts)] = e
        } else {
            edgeMap[key] = e
            keys.add(key)
        }
    }

    private fun findEqualEdge(key: EdgeKey): Edge? {
        val ocaMap = getOcaMap(key)
        // will return null if no edge matches
        return if (ocaMap != null) ocaMap[OrientedCoordinateArray(key.pts)] as Edge? else edgeMap[key]
    }

    /**
     * Gets the ordered index if it must be used, creating it for the first key which can not be hashed.
     */
    private fun getOcaMap(key: EdgeKey): MutableMap<OrientedCoordinateArray, Any?>? {
        if (ocaMap == null && !key.isHashable) {
            val map: MutableMap<OrientedCoordinateArray, Any?> = TreeMap()
            for (k in keys) {
                map[OrientedCoordinateArray(k.pts)] = edgeMap[k]
            }
            ocaMap = map
        }
        return ocaMap
    }

    fun addAll(edgeColl: Collection<*>) {
        val i = edgeColl.iterator()
        while (i.hasNext()) {
            add(i.next() as Edge)
        }
    }

    fun getEdges(): List<Edge> {
        return edges
    }

    /**
     * If there is an edge equal to e already in the list, return it.
     * Otherwise return null.
     * @param e Edge
     * @return  equal edge, if there is one already in the list
     * null otherwise
     */
    fun findEqualEdge(e: Edge): Edge? {
        return findEqualEdge(EdgeKey(e.getCoordinates()))
    }

    operator fun iterator(): MutableListIterator<Edge> {
        return edges.listIterator()
    }

    operator fun get(i: Int): Edge {
        return edges[i]
    }

    /**
     * If the edge e is already in the list, return its index.
     * @param e Edge
     * @return  index, if e is already in the list
     * -1 otherwise
     */
    fun findEdgeIndex(e: Edge): Int {
        for (i in edges.indices) {
            if (edges[i] == e) return i
        }
        return -1
    }

//    fun print(out: java.io.PrintStream) {
//        out.print("MULTILINESTRING ( ")
//        for (j in edges.indices) {
//            if (j > 0) out.print(",")
//            out.print("(")
//            val pts: Array<Coordinate?> = edges.get(j).getCoordinates()
//            for (i in pts.indices) {
//                if (i > 0) out.print(",")
//                out.print(pts[i]!!.x.toString() + " " + pts[i]!!.y)
//            }
//            out.println(")")
//        }
//        out.print(")  ")
//    }

    /**
     * The points of an edge, equal if they are pointwise equal in the direction of their orientation
     * (as defined by [OrientedCoordinateArray]).
     */
    private class EdgeKey(val pts: Array<Coordinate>) {
        private val isForward = CoordinateArrays.increasingDirection(pts) == 1
        private val hash: Int

        /** Whether equality is the one of the order, which is not the case for NaN. */
        val isHashable: Boolean

        init {
            var isHashable = pts.isNotEmpty()
            for (p in pts) {
                if (p.x.isNaN() || p.y.isNaN()) isHashable = false
            }
            this.isHashable = isHashable
            hash = if (isHashable) computeHash() else 0
        }

        /** Gets a point in the direction of the orientation. */
        private fun get(i: Int): Coordinate {
            return if (isForward) pts[i] else pts[pts.size - 1 - i]
        }

        /** The first two points and the number of points are enough to tell apart most edges. */
        private fun computeHash(): Int {
            var h = pts.size
            for (i in 0 until min(2, pts.size)) {
                val p = get(i)
                // adding 0.0 makes -0.0 the equal 0.0
                h = 31 * h + (p.x + 0.0).hashCode()
                h = 31 * h + (p.y + 0.0).hashCode()
            }
            // the low bits of round ordinates are zero
            h *= -1640531527
            return h xor (h ushr 15)
        }

        override fun hashCode(): Int {
            return hash
        }

        override fun equals(other: Any?): Boolean {
            if (other !is EdgeKey || hash != other.hash || pts.size != other.pts.size) return false
            for (i in pts.indices) {
                if (!get(i).equals2D(other.get(i))) return false
            }
            return true
        }
    }
}
