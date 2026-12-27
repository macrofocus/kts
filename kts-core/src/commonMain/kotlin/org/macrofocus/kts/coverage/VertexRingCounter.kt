/*
 * Copyright (c) 2022 Martin Davis.
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.coverage

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.CoordinateSequence
import org.macrofocus.kts.geom.CoordinateSequenceFilter
import org.macrofocus.kts.geom.CoordinateSequences
import org.macrofocus.kts.geom.Geometry
import kotlin.jvm.JvmStatic

/**
 * Counts the number of rings containing each vertex.
 * Vertices which are contained by 3 or more rings are nodes in the coverage topology
 * (although not the only ones -
 * boundary vertices with 3 or more incident edges are also nodes).
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
class VertexRingCounter(private val vertexRingCount: MutableMap<Coordinate, Int>) : CoordinateSequenceFilter {

    override fun filter(seq: CoordinateSequence?, i: Int) {
        //-- for rings don't double-count duplicate endpoint
        if (i == 0 && CoordinateSequences.isRing(seq!!)) return
        val v = seq!!.getCoordinate(i)
        var count = vertexRingCount[v] ?: 0
        count++
        vertexRingCount[v] = count
    }

    override val isDone: Boolean
        get() = false

    override val isGeometryChanged: Boolean
        get() = false

    companion object {
        @JvmStatic
        fun count(geoms: Array<Geometry>): MutableMap<Coordinate, Int> {
            val vertexRingCount: MutableMap<Coordinate, Int> = HashMap()
            val counter = VertexRingCounter(vertexRingCount)
            for (geom in geoms) {
                geom.apply(counter)
            }
            return vertexRingCount
        }
    }
}
