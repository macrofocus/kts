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
package org.macrofocus.kts.triangulate.quadedge

/**
 * An interface for algorithms which process the triangles in a [QuadEdgeSubdivision].
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 * @version 1.0
 */
interface TriangleVisitor {
    /**
     * Visits the [QuadEdge]s of a triangle.
     *
     * @param triEdges an array of the 3 quad edges in a triangle (in CCW order)
     */
    fun visit(triEdges: Array<QuadEdge>)
}