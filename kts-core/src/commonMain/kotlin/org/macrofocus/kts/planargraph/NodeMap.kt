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
package org.macrofocus.kts.planargraph

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.legacy.map.TreeMap


/**
 * A map of [Node]s, indexed by the coordinate of the node.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class NodeMap
/**
 * Constructs a NodeMap without any Nodes.
 */
{
    private val nodeMap: MutableMap<Coordinate, Any?> = TreeMap()

    /**
     * Adds a node to the map, replacing any that is already at that location.
     * @return the added node
     */
    fun add(n: Node): Node {
        nodeMap[n.coordinate!!] = n
        return n
    }

    /**
     * Removes the Node at the given location, and returns it (or null if no Node was there).
     */
    fun remove(pt: Coordinate?): Node? {
        return nodeMap.remove(pt) as Node?
    }

    /**
     * Returns the Node at the given location, or null if no Node was there.
     */
    fun find(coord: Coordinate?): Node? {
        return nodeMap[coord] as Node?
    }

    /**
     * Returns an Iterator over the Nodes in this NodeMap, sorted in ascending order
     * by angle with the positive x-axis.
     */
    operator fun iterator(): Iterator<*> {
        return nodeMap.values.iterator()
    }

    /**
     * Returns the Nodes in this NodeMap, sorted in ascending order
     * by angle with the positive x-axis.
     */
    fun values(): Collection<*> {
        return nodeMap.values
    }
}