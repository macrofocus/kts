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
package org.macrofocus.kts.operation

import org.macrofocus.kts.algorithm.BoundaryNodeRule
import org.macrofocus.kts.algorithm.LineIntersector
import org.macrofocus.kts.algorithm.RobustLineIntersector
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.PrecisionModel
import org.macrofocus.kts.geomgraph.GeometryGraph
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmField

/**
 * The base class for operations that require [GeometryGraph]s.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
open class GeometryGraphOperation {
    protected @JvmField val li: LineIntersector = RobustLineIntersector()
    protected @JvmField var resultPrecisionModel: PrecisionModel? = null

    /**
     * The operation args into an array so they can be accessed by index
     */
    protected @JvmField var arg // the arg(s) of the operation
            : Array<GeometryGraph>

    @JvmOverloads
    constructor(
        g0: Geometry, g1: Geometry, boundaryNodeRule: BoundaryNodeRule? =
            BoundaryNodeRule.OGC_SFS_BOUNDARY_RULE //         BoundaryNodeRule.ENDPOINT_BOUNDARY_RULE
    ) {
        // use the most precise model for the result
        if (g0.precisionModel >= g1.precisionModel) setComputationPrecision(g0.precisionModel) else setComputationPrecision(
            g1.precisionModel
        )
        arg = arrayOf(GeometryGraph(0, g0, boundaryNodeRule), GeometryGraph(1, g1, boundaryNodeRule))
    }

    constructor(g0: Geometry) {
        setComputationPrecision(g0.precisionModel)
        arg = arrayOf(GeometryGraph(0, g0))
    }

    fun getArgGeometry(i: Int): Geometry? {
        return arg[i].getGeometry()
    }

    protected fun setComputationPrecision(pm: PrecisionModel?) {
        resultPrecisionModel = pm
        li.precisionModel = resultPrecisionModel
    }
}