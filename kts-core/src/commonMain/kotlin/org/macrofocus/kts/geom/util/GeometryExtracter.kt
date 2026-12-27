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

/**
 * Extracts the components of a given type from a [Geometry].
 *
 * The types are the names of [Geometry.geometryType], such as [Geometry.TYPENAME_LINESTRING]. Extracting
 * line strings also extracts linear rings.
 *
 * On the JVM, the constructor and the `extract` methods taking a `java.lang.Class`, deprecated in JTS, are also there.
 *
 * @param geometryType Geometry type to extract (null means all types)
 * @param comps the list to extract into
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
expect open class GeometryExtracter(geometryType: String?, comps: MutableList<Geometry>) : GeometryFilter {
    override fun filter(geom: Geometry?)

    companion object {
        /**
         * Extracts the components of <tt>geometryType</tt> from a [Geometry]
         * and adds them to the provided [List].
         *
         * @param geom the geometry from which to extract
         * @param geometryType Geometry type to extract (null means all types)
         * @param list the list to add the extracted elements to
         */
        fun extract(geom: Geometry, geometryType: String?, list: MutableList<Geometry>): MutableList<Geometry>

        /**
         * Extracts the components of <tt>geometryType</tt> from a [Geometry]
         * and returns them in a [List].
         *
         * @param geom the geometry from which to extract
         * @param geometryType Geometry type to extract (null means all types)
         */
        fun extract(geom: Geometry, geometryType: String?): MutableList<Geometry>
    }
}

/** [GeometryExtracter.extract], shared by the actual declarations. */
internal fun extractGeometries(geom: Geometry, geometryType: String?, list: MutableList<Geometry>): MutableList<Geometry> {
    if (geom.geometryType == geometryType) {
        list.add(geom)
    } else if (geom is GeometryCollection) {
        geom.apply(GeometryExtracter(geometryType, list))
    }
    // skip non-LineString elemental geometries
    return list
}

/** Whether [geom] is of [geometryType], a linear ring counting as a line string. */
internal fun isGeometryOfType(geom: Geometry, geometryType: String): Boolean {
    if (geom.geometryType == geometryType) return true
    return geometryType == Geometry.TYPENAME_LINESTRING && geom.geometryType == Geometry.TYPENAME_LINEARRING
}

/** [GeometryExtracter.filter], shared by the actual declarations. */
internal fun filterGeometry(geom: Geometry?, geometryType: String?, comps: MutableList<Geometry>) {
    if (geom != null && (geometryType == null || isGeometryOfType(geom, geometryType))) comps.add(geom)
}
