/*
 * Copyright (c) 2019 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.operation.overlayng

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.GeometryFactory
import org.macrofocus.kts.geom.PrecisionModel
import org.macrofocus.kts.operation.overlayng.OverlayNG.Companion.UNION
import org.macrofocus.kts.operation.overlayng.OverlayNG.Companion.overlay
import org.macrofocus.kts.operation.union.UnaryUnionOp
import org.macrofocus.kts.operation.union.UnionStrategy
import kotlin.jvm.JvmStatic

/**
 * Unions a geometry or collection of geometries in an
 * efficient way, using [OverlayNG]
 * to ensure robust computation.
 *
 * This class is most useful for performing UnaryUnion using 
 * a fixed-precision model. 
 * For unary union using floating precision,  
 * [OverlayNGRobust.union] should be used.
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 * @see OverlayNGRobust
 */
object UnaryUnionNG {
    /**
     * Unions a geometry (which is often a collection)
     * using a given precision model.
     *
     * @param geom the geometry to union
     * @param pm the precision model to use
     * @return the union of the geometry
     */
    @JvmStatic
    fun union(geom: Geometry, pm: PrecisionModel): Geometry? {
        val op = UnaryUnionOp(geom)
        op.setUnionFunction(createUnionStrategy(pm))
        return op.union()
    }

    /**
     * Unions a collection of geometries
     * using a given precision model.
     *
     * @param geoms the collection of geometries to union
     * @param pm the precision model to use
     * @return the union of the geometries
     */
    @JvmStatic
    fun union(geoms: Collection<Geometry>, pm: PrecisionModel): Geometry? {
        val op = UnaryUnionOp(geoms)
        op.setUnionFunction(createUnionStrategy(pm))
        return op.union()
    }

    /**
     * Unions a collection of geometries
     * using a given precision model.
     *
     * @param geoms the collection of geometries to union
     * @param geomFact the geometry factory to use
     * @param pm the precision model to use
     * @return the union of the geometries
     */
    @JvmStatic
    fun union(geoms: Collection<Geometry>, geomFact: GeometryFactory?, pm: PrecisionModel): Geometry? {
        val op = UnaryUnionOp(geoms, geomFact)
        op.setUnionFunction(createUnionStrategy(pm))
        return op.union()
    }

    private fun createUnionStrategy(pm: PrecisionModel): UnionStrategy {
        return object : UnionStrategy {
            override fun union(g0: Geometry?, g1: Geometry?): Geometry? {
                return overlay(g0, g1, UNION, pm)
            }

            override val isFloatingPrecision: Boolean
                get() = OverlayUtil.isFloating(pm)
        }
    }
}