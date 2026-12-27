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

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geomgraph.DirectedEdgeStar
import org.macrofocus.kts.geomgraph.Node
import org.macrofocus.kts.geomgraph.NodeFactory

/**
 * @version 1.7
 */
/**
 * Creates nodes for use in the [PlanarGraph]s constructed during
 * overlay operations.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class OverlayNodeFactory : NodeFactory() {
    override fun createNode(coord: Coordinate?): Node {
        return Node(coord, DirectedEdgeStar())
    }
}