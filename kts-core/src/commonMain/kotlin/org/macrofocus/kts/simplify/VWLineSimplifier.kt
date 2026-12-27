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
import org.macrofocus.kts.geom.CoordinateList
import org.macrofocus.kts.geom.Triangle
import org.macrofocus.kts.legacy.Math.abs

/**
 * Simplifies a linestring (sequence of points) using the
 * Visvalingam-Whyatt algorithm.
 * The Visvalingam-Whyatt algorithm simplifies geometry
 * by removing vertices while trying to minimize the area changed.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
internal class VWLineSimplifier(private val pts: Array<Coordinate>, distanceTolerance: Double) {
    private val tolerance: Double

    init {
        tolerance = distanceTolerance * distanceTolerance
    }

    fun simplify(): Array<Coordinate> {
        val vwLine = VWVertex.buildLine(
            pts
        )
        val areas = AreaTree(vwLine!!, pts.size)
        var minArea = tolerance
        do {
            minArea = simplifyVertex(vwLine, areas)
        } while (minArea < tolerance)
        val simp = vwLine.coordinates
        // ensure computed value is a valid line
        return if (simp.size < 2) {
            arrayOf(
                simp[0],
                Coordinate(simp[0])
            )
        } else simp
    }

    private fun simplifyVertex(vwLine: VWVertex, areas: AreaTree): Double {
        /**
         * Remove the vertex in line with smallest effective area
         * (the first one, if several have the same area).
         */
        val minArea = areas.minArea
        if (minArea < VWVertex.MAX_AREA && minArea < tolerance) {
            val minVertex = areas.minVertex
            minVertex.remove()
            areas.remove(minVertex)
        }
        return if (!vwLine.isLive) (-1).toDouble() else minArea
    }

    /**
     * Finds the vertex with smallest effective area without scanning the line.
     * The areas are the leaves of a complete binary tree in line order
     * whose nodes hold the smallest area below them.
     * Going down to the first of two equal areas finds the same vertex as a scan of the line,
     * which keeps the first vertex with an area strictly smaller than the ones before.
     * Vertices which such a scan never finds
     * (endpoints and vertices with an area which is not smaller than MAX_AREA, or is NaN)
     * have the area MAX_AREA in the tree, as do removed ones.
     */
    private class AreaTree(vwLine: VWVertex, size: Int) {
        private val vertices: Array<VWVertex>
        private val firstLeaf: Int
        private val areas: DoubleArray

        init {
            var next: VWVertex? = vwLine
            vertices = Array(size) {
                val v = next!!
                next = v.next
                v
            }
            var leafCount = 1
            while (leafCount < size) leafCount *= 2
            firstLeaf = leafCount
            areas = DoubleArray(2 * leafCount)
            areas.fill(VWVertex.MAX_AREA)
            for (i in 0 until size) {
                areas[firstLeaf + i] = areaOf(vertices[i])
            }
            for (i in firstLeaf - 1 downTo 1) {
                areas[i] = minBelow(i)
            }
        }

        val minArea: Double
            get() = areas[1]

        val minVertex: VWVertex
            get() {
                var i = 1
                while (i < firstLeaf) {
                    i *= 2
                    if (areas[i + 1] < areas[i]) i++
                }
                return vertices[i - firstLeaf]
            }

        /**
         * Updates the tree after a vertex is removed from the line,
         * which changes the area of the vertices next to it as well.
         */
        fun remove(v: VWVertex) {
            update(v.index, VWVertex.MAX_AREA)
            v.prev?.let { update(it.index, areaOf(it)) }
            v.next?.let { update(it.index, areaOf(it)) }
        }

        private fun update(index: Int, area: Double) {
            var i = firstLeaf + index
            areas[i] = area
            while (i > 1) {
                i = i shr 1
                val min = minBelow(i)
                if (areas[i] == min) return
                areas[i] = min
            }
        }

        private fun minBelow(i: Int): Double {
            val left = areas[2 * i]
            val right = areas[2 * i + 1]
            return if (right < left) right else left
        }

        private fun areaOf(v: VWVertex): Double {
            return if (v.area < VWVertex.MAX_AREA) v.area else VWVertex.MAX_AREA
        }
    }

    internal class VWVertex(private val pt: Coordinate, val index: Int) {
        var prev: VWVertex? = null
        var next: VWVertex? = null
        var area = MAX_AREA
            private set
        var isLive = true
            private set

        fun updateArea() {
            if (prev == null || next == null) {
                area = MAX_AREA
                return
            }
            area = abs(Triangle.area(prev!!.pt, pt, next!!.pt))
        }

        fun remove(): VWVertex? {
            val tmpPrev = prev
            val tmpNext = next
            var result: VWVertex? = null
            if (prev != null) {
                prev!!.next = tmpNext
                prev!!.updateArea()
                result = prev
            }
            if (next != null) {
                next!!.prev = tmpPrev
                next!!.updateArea()
                if (result == null) result = next
            }
            isLive = false
            return result
        }

        val coordinates: Array<Coordinate>
            get() {
                val coords = CoordinateList()
                var curr: VWVertex? = this
                do {
                    coords.add(curr!!.pt, false)
                    curr = curr.next
                } while (curr != null)
                return coords.toCoordinateArray()
            }

        companion object {
            fun buildLine(pts: Array<Coordinate>): VWVertex? {
                var first: VWVertex? = null
                var prev: VWVertex? = null
                for (i in pts.indices) {
                    val v = VWVertex(pts[i], i)
                    if (first == null) first = v
                    v.prev = prev
                    if (prev != null) {
                        prev.next = v
                        prev.updateArea()
                    }
                    prev = v
                }
                return first
            }

            var MAX_AREA = Double.MAX_VALUE
        }
    }

    companion object {
        fun simplify(pts: Array<Coordinate>, distanceTolerance: Double): Array<Coordinate> {
            val simp = VWLineSimplifier(pts, distanceTolerance)
            return simp.simplify()
        }
    }
}