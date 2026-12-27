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
package org.macrofocus.kts.operation.union

import org.macrofocus.kts.geom.Geometry

/**
 * A strategy class that adapts UnaryUnion to different
 * kinds of overlay algorithms.
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 */
interface UnionStrategy {
    /**
     * Computes the union of two geometries.
     * This method may throw a [org.macrofocus.kts.geom.TopologyException]
     * if one is encountered.
     *
     * @param g0 a geometry
     * @param g1 a geometry
     * @return the union of the inputs
     */
    fun union(g0: Geometry?, g1: Geometry?): Geometry?

    /**
     * Indicates whether the union function operates using
     * a floating (full) precision model.
     * If this is the case, then the unary union code
     * can make use of the [OverlapUnion] performance optimization,
     * and perhaps other optimizations as well.
     * Otherwise, the union result extent may not be the same as the extent of the inputs,
     * which prevents using some optimizations.
     *
     * @return true if the union function operates using floating precision
     */
    val isFloatingPrecision: Boolean
}