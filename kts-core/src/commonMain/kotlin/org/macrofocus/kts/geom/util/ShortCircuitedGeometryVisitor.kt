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
package org.macrofocus.kts.geom.util

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.GeometryCollection

/**
 * A visitor to [Geometry] components, which
 * allows short-circuiting when a defined condition holds.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
abstract class ShortCircuitedGeometryVisitor {
    private var isDone = false
    fun applyTo(geom: Geometry) {
        var i = 0
        while (i < geom.numGeometries && !isDone) {
            val element = geom.getGeometryN(i)
            if (element !is GeometryCollection) {
                visit(element)
                if (isDone()) {
                    isDone = true
                    return
                }
            } else applyTo(element)
            i++
        }
    }

    protected abstract fun visit(element: Geometry)

    /**
     * Reports whether visiting components can be terminated.
     * Once this method returns <tt>true</tt>, it must
     * continue to return <tt>true</tt> on every subsequent call.
     *
     * @return true if visiting can be terminated.
     */
    protected abstract fun isDone(): Boolean
}