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
package org.macrofocus.kts.index.kdtree

/**
 * A visitor for [KdNode]s in a [KdTree] index.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
interface KdNodeVisitor {
    /**
     * Visits a node.
     *
     * @param node the node to visit
     */
    fun visit(node: KdNode?)
}