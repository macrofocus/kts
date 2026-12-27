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
import org.macrofocus.kts.geom.GeometryFilter
import org.macrofocus.kts.geom.Polygon
import kotlin.jvm.JvmStatic

/**
 * Extracts all the [Polygon] elements from a [Geometry].
 *
 * @version 1.7
 * @see GeometryExtracter
 * @author Luc Girardin (Kotlin port)
 */
class PolygonExtracter(comps: MutableList<Polygon>) : GeometryFilter {
    private val comps: MutableList<Polygon>

    /**
     * Constructs a PolygonExtracterFilter with a list in which to store Polygons found.
     */
    init {
        this.comps = comps
    }

    override fun filter(geom: Geometry?) {
        if (geom is Polygon) comps.add(geom)
    }

    companion object {
        /**
         * Extracts the [Polygon] elements from a single [Geometry]
         * and adds them to the provided [List].
         *
         * @param geom the geometry from which to extract
         * @param list the list to add the extracted elements to
         */
        @JvmStatic
        fun getPolygons(geom: Geometry, list: MutableList<Polygon>): MutableList<Polygon> {
            if (geom is Polygon) {
                list.add(geom)
            } else (geom as? GeometryCollection)?.apply(PolygonExtracter(list))
            // skip non-Polygonal elemental geometries
            return list
        }

        /**
         * Extracts the [Polygon] elements from a single [Geometry]
         * and returns them in a [List].
         *
         * @param geom the geometry from which to extract
         */
        @JvmStatic
        fun getPolygons(geom: Geometry): MutableList<Polygon> {
            return getPolygons(geom, ArrayList())
        }
    }
}