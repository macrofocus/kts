/*
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.triangulate.quadedge

/**
 * A set of the edges of a subdivision, equivalent to a [HashSet] but looking them up by the index
 * which the subdivision gives to the edges it makes ([QuadEdge.index]) instead of by their identity hash code.
 * Edges without an index, or with the one of an edge of another subdivision, are kept in a [HashSet].
 *
 * @param indexCount the number of indexes given by the subdivision
 * @author Luc Girardin
 */
internal class QuadEdgeSet(indexCount: Int) {
    private val edges: Array<QuadEdge?> = arrayOfNulls(indexCount)
    private var others: MutableSet<QuadEdge>? = null

    fun contains(e: QuadEdge): Boolean {
        val index = e.index
        if (index > 0 && index < edges.size && edges[index] === e) return true
        return others != null && others!!.contains(e)
    }

    fun add(e: QuadEdge) {
        val index = e.index
        if (index > 0 && index < edges.size) {
            if (edges[index] == null) edges[index] = e
            if (edges[index] === e) return
        }
        if (others == null) others = HashSet()
        others!!.add(e)
    }
}
