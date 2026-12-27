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
package org.macrofocus.kts.triangulate.tri

import org.macrofocus.kts.geom.Coordinate
import kotlin.jvm.JvmStatic

/**
 * Builds a triangulation from a set of [Tri]s
 * by populating the links to adjacent triangles.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
class TriangulationBuilder private constructor(triList: List<Tri>) {
    // a triangulation has about 1.5 edges per triangle
    private val triMap: HashMap<TriEdge, Tri> = HashMap(2 * triList.size)

    /**
     * Computes the triangulation of a set of [Tri]s.
     *
     * @param triList the list of Tris
     */
    init {
        for (tri in triList) {
            add(tri)
        }
    }

    private fun add(tri: Tri) {
        val p0: Coordinate = tri.getCoordinate(0)
        val p1: Coordinate = tri.getCoordinate(1)
        val p2: Coordinate = tri.getCoordinate(2)

        // get adjacent triangles, if any
        val e0 = TriEdge(p0, p1)
        val e1 = TriEdge(p1, p2)
        val e2 = TriEdge(p2, p0)
        val n0: Tri? = triMap[e0]
        val n1: Tri? = triMap[e1]
        val n2: Tri? = triMap[e2]
        tri.setAdjacent(n0, n1, n2)
        addAdjacent(tri, n0, e0, p1)
        addAdjacent(tri, n1, e1, p2)
        addAdjacent(tri, n2, e2, p0)
    }

    private fun addAdjacent(
        tri: Tri,
        adj: Tri?,
        edge: TriEdge,
        p1: Coordinate
    ) {
        /**
         * If adjacent is null, this tri is first one to be recorded for edge
         */
        if (adj == null) {
            triMap[edge] = tri
            return
        }
        adj.setAdjacent(p1, tri)
    }

    companion object {
        /**
         * Computes the triangulation of a set of [Tri]s.
         *
         * @param triList the list of Tris
         */
        @JvmStatic
        fun build(triList: List<Tri>) {
            TriangulationBuilder(triList)
        }
    }
}