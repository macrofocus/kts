/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.geom.util

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.GeometryFilter

actual open class GeometryExtracter actual constructor(
    private val geometryType: String?,
    private val comps: MutableList<Geometry>
) : GeometryFilter {
    actual override fun filter(geom: Geometry?) {
        filterGeometry(geom, geometryType, comps)
    }

    actual companion object {
        actual fun extract(geom: Geometry, geometryType: String?, list: MutableList<Geometry>): MutableList<Geometry> =
            extractGeometries(geom, geometryType, list)

        actual fun extract(geom: Geometry, geometryType: String?): MutableList<Geometry> =
            extractGeometries(geom, geometryType, ArrayList())
    }
}
