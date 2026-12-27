/*
 * Copyright (c) 2020 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.noding.snap

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.index.kdtree.KdTree

/**
 * An index providing fast creation and lookup of snap points.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
class SnappingPointIndex(
    /**
     * Gets the snapping tolerance value for the index.
     *
     * @return the snapping tolerance value
     */
    val tolerance: Double
) {

    /**
     * Since points are added incrementally, this index needs to be dynamic.
     * This class also makes use of the KdTree support for a tolerance distance
     * for point equality.
     */
    private val snapPointIndex: KdTree = KdTree(tolerance)

    /**
     * Snaps a coordinate to an existing snap point,
     * if it is within the snap tolerance distance.
     * Otherwise adds the coordinate to the snap point index.
     *
     * @param p the point to snap
     * @return the point it snapped to, or the input point
     */
    fun snap(p: Coordinate?): Coordinate {
        /**
         * Inserting the coordinate snaps it to any existing
         * one within tolerance, or adds it if not.
         */
        val node = snapPointIndex.insert(p!!)
        return node.coordinate!!
    }

    /**
     * Computes the depth of the index tree.
     *
     * @return the depth of the index tree
     */
    fun depth(): Int {
        return snapPointIndex.depth()
    }
}