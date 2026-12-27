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

import org.macrofocus.kts.algorithm.Angle
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Triangle
import org.macrofocus.kts.math.MathUtil
import kotlin.math.PI

/**
 * Computes the effective area of corners,
 * taking into account the smoothing weight.
 *
 * <h3>FUTURE WORK</h3>
 *
 * Support computing geodetic area
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 */
class CornerArea {
    private var smoothWeight = DEFAULT_SMOOTH_WEIGHT

    constructor()

    /**
     * Creates a new corner area computer.
     *
     * @param smoothWeight the weight for smoothing corners.  In range [0..1].
     */
    constructor(smoothWeight: Double) {
        this.smoothWeight = smoothWeight
    }

    fun area(pp: Coordinate, p: Coordinate, pn: Coordinate): Double {
        val area = Triangle.area(pp, p, pn)
        //-- without smoothing the factor below is exactly 1, so skip computing the angle
        // (which is not NaN, since the ordinates are finite if the area is)
        if (smoothWeight == 0.0 && area.isFinite()) return area
        val ang = angleNorm(pp, p, pn)
        //-- rescale to [-1 .. 1], with 1 being narrow and -1 being flat
        val angBias = 1.0 - 2.0 * ang
        //-- reduce area for narrower corners, to make them more likely to be removed
        return (1 - smoothWeight * angBias) * area
    }

    companion object {
        const val DEFAULT_SMOOTH_WEIGHT = 0.0

        private fun angleNorm(pp: Coordinate, p: Coordinate, pn: Coordinate): Double {
            val angNorm = Angle.angleBetween(pp, p, pn) / 2 / PI
            return MathUtil.clamp(angNorm, 0.0, 1.0)
        }
    }
}
