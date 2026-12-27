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
package org.macrofocus.kts.operation.relate

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.IntersectionMatrix
import org.macrofocus.kts.geomgraph.EdgeEndStar
import org.macrofocus.kts.geomgraph.Node

/**
 * Represents a node in the topological graph used to compute spatial relationships.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class RelateNode(coord: Coordinate?, edges: EdgeEndStar?) : Node(coord, edges) {
    /**
     * Update the IM with the contribution for this component.
     * A component only contributes if it has a labelling for both parent geometries
     */
    override fun computeIM(im: IntersectionMatrix) {
        im.setAtLeastIfValid(label!!.getLocation(0), label!!.getLocation(1), 0)
    }

    /**
     * Update the IM with the contribution for the EdgeEnds incident on this node.
     */
    fun updateIMFromEdges(im: IntersectionMatrix?) {
        (edges as EdgeEndBundleStar).updateIM(im)
    }
}