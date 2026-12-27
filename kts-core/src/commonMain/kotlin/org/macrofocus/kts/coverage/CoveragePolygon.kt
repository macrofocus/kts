/*
 * Copyright (c) 2022 Martin Davis.
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.coverage

import org.macrofocus.kts.algorithm.locate.PointOnGeometryLocator
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.Location
import org.macrofocus.kts.geom.Polygon
import org.macrofocus.kts.operation.overlayng.FewPointsInAreaLocator

/**
 * @author Luc Girardin (Kotlin port)
 */
class CoveragePolygon(private val polygon: Polygon) {
    private val polyEnv: Envelope = polygon.envelopeInternal
    internal var locator: PointOnGeometryLocator? = null

    fun intersectsEnv(env: Envelope): Boolean {
        //-- test intersection explicitly to avoid expensive null check
        return !(env.minX > polyEnv.maxX
                || env.maxX < polyEnv.minX
                || env.minY > polyEnv.maxY
                || env.maxY < polyEnv.minY)
    }

    private fun intersectsEnv(p: Coordinate): Boolean {
        //-- test intersection explicitly to avoid expensive null check
        return !(p.x > polyEnv.maxX ||
                p.x < polyEnv.minX ||
                p.y > polyEnv.maxY ||
                p.y < polyEnv.minY)
    }

    operator fun contains(p: Coordinate): Boolean {
        if (!intersectsEnv(p)) return false
        val pia = getPointLocator()
        return Location.INTERIOR == pia.locate(p)
    }

    private fun getPointLocator(): PointOnGeometryLocator {
        if (locator == null) {
            locator = FewPointsInAreaLocator(polygon)
        }
        return locator!!
    }
}
