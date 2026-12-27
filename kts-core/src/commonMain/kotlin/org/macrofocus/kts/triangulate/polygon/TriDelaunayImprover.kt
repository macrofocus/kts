/*
 * Copyright (c) 2021 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.triangulate.polygon

import org.macrofocus.kts.algorithm.Orientation
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.triangulate.quadedge.TrianglePredicate
import org.macrofocus.kts.triangulate.tri.Tri
import kotlin.math.max

/**
 * Improves the quality of a triangulation of [Tri]s via
 * iterated Delaunay flipping.
 * This produces a Constrained Delaunay Triangulation
 * with the constraints being the boundary of the input triangulation.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
internal class TriDelaunayImprover private constructor(triList: List<Tri>) {
    private val triList: List<Tri>

    // the number of flips done when each tri was last changed by one, and when its last scan started (-1 if there was none)
    private val changed: IntArray = IntArray(triList.size)
    private val scanned: IntArray = IntArray(triList.size) { -1 }
    private var flipCount = 0

    init {
        this.triList = triList
        for (i in triList.indices) triList[i].index = i
    }

    private fun improve() {
        for (i in 0 until MAX_ITERATION) {
            val improveCount = improveScan(triList)
            //System.out.println("improve #" + i + " - count = " + improveCount);
            if (improveCount == 0) {
                return
            }
        }
    }

    /**
     * Improves a triangulation by examining pairs of adjacent triangles
     * (forming a quadrilateral) and testing if flipping the diagonal of
     * the quadrilateral would produce two new triangles with larger minimum
     * interior angles.
     *
     * @return the number of flips that were made
     */
    private fun improveScan(triList: List<Tri>): Int {
        var improveCount = 0
        for (i in 0 until triList.size - 1) {
            val tri: Tri = triList[i]
            val startFlipCount = flipCount
            for (j in 0..2) {
                //Tri neighb = tri.getAdjacent(j);
                //tri.validateAdjacent(j);
                if (improveNonDelaunay(tri, j)) {
                    improveCount++
                }
            }
            scanned[i] = startFlipCount
        }
        return improveCount
    }

    /**
     * Does a flip of the common edge of two Tris if the Delaunay condition is not met.
     *
     * @param tri0 a Tri
     * @param tri1 a Tri
     * @return true if the triangles were flipped
     */
    private fun improveNonDelaunay(tri: Tri?, index: Int): Boolean {
        if (tri == null) {
            return false
        }
        val tri1: Tri = tri.getAdjacent(index) ?: return false
        //tri0.validate();
        //tri1.validate();
        val index1: Int = tri1.getIndex(tri)
        if (isScanned(tri, index, tri1, index1)) return false
        val adj0: Coordinate = tri.getCoordinate(index)
        val adj1: Coordinate = tri.getCoordinate(Tri.next(index))
        val opp0: Coordinate = tri.getCoordinate(Tri.oppVertex(index))
        val opp1: Coordinate = tri1.getCoordinate(Tri.oppVertex(index1))
        /**
         * Check to see if the flipping criteria is met. The flipping criteria is to flip
         * if the two triangles are not Delaunay (i.e. one of the opposite vertices is in
         * the circumcircle of the other triangle).
         * Both this and the next condition are required. This one comes first,
         * since it is the faster one and mostly not met.
         */
        if (isDelaunay(adj0, adj1, opp0, opp1)) {
            return false
        }
        /**
         * The candidate new edge is opp0 - opp1.
         * Check if it is inside the quadrilateral formed by the two triangles.
         * This is the case if the quadrilateral is convex.
         */
        if (isConvex(adj0, adj1, opp0, opp1)) {
            tri.flip(index)
            flipCount++
            changed[tri.index] = flipCount
            if (isListed(tri1)) changed[tri1.index] = flipCount
            return true
        }
        return false
    }

    /**
     * Tests whether a Tri is in the list. The adjacent Tris may not be if the list is a part of a triangulation.
     */
    private fun isListed(tri: Tri): Boolean {
        return tri.index < triList.size && triList[tri.index] === tri
    }

    /**
     * Tests whether the common edge of two Tris has been scanned without being flipped and neither of the Tris
     * has changed since then, so that scanning it again would not flip it either. The result of the scan
     * only depends on the vertices of the two Tris, and is the same from one Tri as from the other one:
     * the same orientations and circles are tested, in another order.
     *
     * @param tri a Tri
     * @param index the index of the edge in the Tri
     * @param tri1 the adjacent Tri
     * @param index1 the index of the edge in the adjacent Tri
     * @return true if the edge does not have to be scanned
     */
    private fun isScanned(tri: Tri, index: Int, tri1: Tri, index1: Int): Boolean {
        if (!isListed(tri1)) return false
        val lastChange = max(changed[tri.index], changed[tri1.index])
        if (lastChange <= scanned[tri.index]) return true
        // scanned from the adjacent Tri, provided that the links and vertices match (the triangulation of invalid input may be inconsistent)
        return lastChange <= scanned[tri1.index]
                && index1 >= 0 && tri.getIndex(tri1) == index
                && tri1.getCoordinate(index1).equals2D(tri.getCoordinate(Tri.next(index)))
                && tri1.getCoordinate(Tri.next(index1)).equals2D(tri.getCoordinate(index))
    }

    companion object {
        /**
         * Improves the quality of a triangulation of [Tri]s via
         * iterated Delaunay flipping.
         * The Tris are assumed to be linked into a Triangulation
         * (e.g. via [TriangulationBuilder]).
         *
         * @param triList the list of Tris to flip.
         */
        fun improve(triList: List<Tri>) {
            val improver = TriDelaunayImprover(triList)
            improver.improve()
        }

        private const val MAX_ITERATION = 200

        /**
         * Tests if the quadrilateral formed by two adjacent triangles is convex.
         * opp0-adj0-adj1 and opp1-adj1-adj0 are the triangle corners
         * and hence are known to be convex.
         * The quadrilateral is convex if the other corners opp0-adj0-opp1
         * and opp1-adj1-opp0 have the same orientation (since at least one must be convex).
         *
         * @param adj0 adjacent edge vertex 0
         * @param adj1 adjacent edge vertex 1
         * @param opp0 corner vertex of triangle 0
         * @param opp1 corner vertex of triangle 1
         * @return true if the quadrilateral is convex
         */
        private fun isConvex(
            adj0: Coordinate,
            adj1: Coordinate,
            opp0: Coordinate,
            opp1: Coordinate
        ): Boolean {
            val dir0 = Orientation.index(opp0, adj0, opp1)
            val dir1 = Orientation.index(opp1, adj1, opp0)
            return dir0 == dir1
        }

        /**
         * Tests if either of a pair of adjacent triangles satisfy the Delaunay condition.
         * The triangles are opp0-adj0-adj1 and opp1-adj1-adj0.
         * The Delaunay condition is not met if one opposite vertex
         * lies is in the circumcircle of the other triangle.
         *
         * @param adj0 adjacent edge vertex 0
         * @param adj1 adjacent edge vertex 1
         * @param opp0 corner vertex of triangle 0
         * @param opp1 corner vertex of triangle 1
         * @return true if the triangles are Delaunay
         */
        private fun isDelaunay(adj0: Coordinate, adj1: Coordinate, opp0: Coordinate, opp1: Coordinate): Boolean {
            if (isInCircle(adj0, adj1, opp0, opp1)) return false
            return !isInCircle(adj1, adj0, opp1, opp0)
        }

        /**
         * Tests whether a point p is in the circumcircle of a triangle abc
         * (oriented clockwise).
         * @param a a vertex of the triangle
         * @param b a vertex of the triangle
         * @param c a vertex of the triangle
         * @param p the point
         *
         * @return true if the point is in the circumcircle
         */
        private fun isInCircle(a: Coordinate, b: Coordinate, c: Coordinate, p: Coordinate): Boolean {
            return TrianglePredicate.isInCircleRobust(a, c, b, p)
        }
    }
}