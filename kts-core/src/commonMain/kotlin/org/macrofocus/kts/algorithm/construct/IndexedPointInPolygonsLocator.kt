/*
 * Copyright (c) 2023 Martin Davis.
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
package org.macrofocus.kts.algorithm.construct

import org.macrofocus.kts.algorithm.locate.IndexedPointInAreaLocator
import org.macrofocus.kts.algorithm.locate.PointOnGeometryLocator
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.Location
import org.macrofocus.kts.geom.util.PolygonalExtracter
import org.macrofocus.kts.index.strtree.STRtree

/**
 * Determines the location of a point in the polygonal elements of a geometry.
 * Uses spatial indexing to provide efficient performance.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
internal class IndexedPointInPolygonsLocator(private val geom: Geometry) : PointOnGeometryLocator {
    private var index: STRtree? = null

    private fun init() {
        if (index != null)
            return
        val polys: List<Geometry> = PolygonalExtracter.getPolygonals(geom)
        val idx = STRtree()
        for (i in polys.indices) {
            val poly = polys[i]
            idx.insert(poly.envelopeInternal, IndexedPointInAreaLocator(poly))
        }
        index = idx
    }

    override fun locate(p: Coordinate): Int {
        init()

        val results = index!!.query(Envelope(p))!!
        for (item in results) {
            val ptLocater = item as IndexedPointInAreaLocator
            val loc = ptLocater.locate(p)
            if (loc != Location.EXTERIOR)
                return loc
        }
        return Location.EXTERIOR
    }
}
