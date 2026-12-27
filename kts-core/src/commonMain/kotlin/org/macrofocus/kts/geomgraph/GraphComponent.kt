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
package org.macrofocus.kts.geomgraph

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.IntersectionMatrix
import org.macrofocus.kts.util.Assert
import kotlin.jvm.JvmField

/**
 * A GraphComponent is the parent class for the objects'
 * that form a graph.  Each GraphComponent can carry a
 * Label.
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
abstract class GraphComponent {
    @JvmField
    var label: Label? = null

    open fun getLabel(): Label? = label

    open fun setLabel(label: Label?) {
        this.label = label
    }

    /**
     * isInResult indicates if this component has already been included in the result
     */
    var isInResult = false
    var isCovered = false
        set(value) {
            field = value
            isCoveredSet = true
        }
    var isCoveredSet = false
        private set
    var isVisited = false

    constructor()
    constructor(label: Label?) {
        this.label = label
    }

    /**
     * @return a coordinate in this component (or null, if there are none)
     */
    abstract fun getCoordinate(): Coordinate?

    /**
     * Compute the contribution to an IM for this component.
     *
     * @param im Intersection matrix
     */
    protected abstract fun computeIM(im: IntersectionMatrix)

    /**
     * An isolated component is one that does not intersect or touch any other
     * component.  This is the case if the label has valid locations for
     * only a single Geometry.
     *
     * @return true if this component is isolated
     */
    abstract val isIsolated: Boolean

    /**
     * Update the IM with the contribution for this component.
     * A component only contributes if it has a labelling for both parent geometries
     * @param im Intersection matrix
     */
    fun updateIM(im: IntersectionMatrix) {
        Assert.isTrue(label!!.getGeometryCount() >= 2, "found partial label")
        computeIM(im)
    }
}