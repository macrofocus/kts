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
package org.macrofocus.kts.operation.linemerge

import org.macrofocus.kts.geom.LineString
import org.macrofocus.kts.planargraph.Edge

/**
 * An edge of a [LineMergeGraph]. The `marked` field indicates
 * whether this Edge has been logically deleted from the graph.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class LineMergeEdge
/**
 * Constructs a LineMergeEdge with vertices given by the specified LineString.
 */(
    /**
     * Returns the LineString specifying the vertices of this edge.
     */
    val line: LineString
) : Edge()