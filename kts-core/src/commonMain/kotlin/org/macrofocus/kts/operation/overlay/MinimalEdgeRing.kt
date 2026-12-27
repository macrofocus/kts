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
package org.macrofocus.kts.operation.overlay

import org.macrofocus.kts.geom.GeometryFactory
import org.macrofocus.kts.geomgraph.DirectedEdge
import org.macrofocus.kts.geomgraph.EdgeRing

/**
 * A ring of [Edge]s with the property that no node
 * has degree greater than 2.  These are the form of rings required
 * to represent polygons under the OGC SFS spatial data model.
 *
 * @version 1.7
 * @see org.macrofocus.kts.operation.overlay.MaximalEdgeRing
 * @author Luc Girardin (Kotlin port)
 */
class MinimalEdgeRing(start: DirectedEdge?, geometryFactory: GeometryFactory?) : EdgeRing(start, geometryFactory!!) {
    override fun getNext(de: DirectedEdge): DirectedEdge? {
        return de.nextMin
    }

    override fun setEdgeRing(de: DirectedEdge, er: EdgeRing) {
        de.minEdgeRing = er
    }
}