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

import kotlin.jvm.JvmStatic

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.GeometryCollection
import org.macrofocus.kts.geom.GeometryFilter
import org.macrofocus.kts.geom.LineString

/**
 * Extracts all the [LineString] elements from a [Geometry].
 *
 * @version 1.7
 * @see GeometryExtracter
 * @author Luc Girardin (Kotlin port)
 */
class LineStringExtracter(comps: MutableList<LineString>) : GeometryFilter {
    private val comps: MutableList<LineString>

    /**
     * Constructs a filter with a list in which to store the elements found.
     */
    init {
        this.comps = comps
    }

    override fun filter(geom: Geometry?) {
        if (geom is LineString) comps.add(geom)
    }

    companion object {
        /**
         * Extracts the [LineString] elements from a single [Geometry]
         * and adds them to the provided [List].
         *
         * @param geom the geometry from which to extract
         * @param lines the list to add the extracted LineStrings to
         * @return the list argument
         */
        @JvmStatic
        fun getLines(geom: Geometry, lines: MutableList<LineString>): MutableList<LineString> {
            if (geom is LineString) {
                lines.add(geom)
            } else (geom as? GeometryCollection)?.apply(LineStringExtracter(lines))
            // skip non-LineString elemental geometries
            return lines
        }

        /**
         * Extracts the [LineString] elements from a single [Geometry]
         * and returns them in a [List].
         *
         * @param geom the geometry from which to extract
         * @return a list containing the linear elements
         */
        @JvmStatic
        fun getLines(geom: Geometry): MutableList<LineString> {
            return getLines(geom, ArrayList())
        }

        /**
         * Extracts the [LineString] elements from a single [Geometry]
         * and returns them as either a [LineString] or [MultiLineString].
         *
         * @param geom the geometry from which to extract
         * @return a linear geometry
         */
        @JvmStatic
        fun getGeometry(geom: Geometry): Geometry {
            return geom.factory.buildGeometry(getLines(geom))
        }
    }
}