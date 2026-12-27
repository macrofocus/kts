/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2026 Macrofocus GmbH.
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
import org.macrofocus.kts.geom.LineString
import org.macrofocus.kts.geom.LinearRing
import org.macrofocus.kts.geom.MultiLineString
import org.macrofocus.kts.geom.MultiPoint
import org.macrofocus.kts.geom.MultiPolygon
import org.macrofocus.kts.geom.Point
import org.macrofocus.kts.geom.Polygon

/**
 * Extracts the components of a given type from a [Geometry], with the API of JTS on the JVM: the constructor and the
 * `extract` methods taking a [Class] are deprecated there, and kept for the code compiled against JTS.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
actual open class GeometryExtracter actual constructor(
    private val geometryType: String?,
    private val comps: MutableList<Geometry>
) : GeometryFilter {
    /**
     * Constructs a filter with a list in which to store the elements found.
     *
     * @param clz the class of the components to extract (null means all types)
     * @param comps the list to extract into
     */
    @Deprecated("Use GeometryExtracter(String, List)")
    constructor(clz: Class<*>?, comps: MutableList<Geometry>) : this(toGeometryType(clz), comps)

    actual override fun filter(geom: Geometry?) {
        filterGeometry(geom, geometryType, comps)
    }

    actual companion object {
        @JvmStatic
        actual fun extract(geom: Geometry, geometryType: String?, list: MutableList<Geometry>): MutableList<Geometry> =
            extractGeometries(geom, geometryType, list)

        @JvmStatic
        actual fun extract(geom: Geometry, geometryType: String?): MutableList<Geometry> =
            extractGeometries(geom, geometryType, ArrayList())

        /**
         * Extracts the components of type <tt>clz</tt> from a [Geometry]
         * and adds them to the provided [List].
         *
         * @param geom the geometry from which to extract
         * @param list the list to add the extracted elements to
         */
        @Deprecated("Use GeometryExtracter.extract(Geometry, String, List)")
        @JvmStatic
        fun extract(geom: Geometry, clz: Class<*>?, list: MutableList<Geometry>): MutableList<Geometry> =
            extractGeometries(geom, toGeometryType(clz), list)

        /**
         * Extracts the components of type <tt>clz</tt> from a [Geometry]
         * and returns them in a [List].
         *
         * @param geom the geometry from which to extract
         */
        @Deprecated("Use GeometryExtracter.extract(Geometry, String)")
        @JvmStatic
        fun extract(geom: Geometry, clz: Class<*>?): MutableList<Geometry> =
            extractGeometries(geom, toGeometryType(clz), ArrayList())

        @JvmStatic
        protected fun isOfType(geom: Geometry, geometryType: String): Boolean = isGeometryOfType(geom, geometryType)

        private fun toGeometryType(clz: Class<*>?): String? = when {
            clz == null -> null
            clz.isAssignableFrom(Point::class.java) -> Geometry.TYPENAME_POINT
            clz.isAssignableFrom(LineString::class.java) -> Geometry.TYPENAME_LINESTRING
            clz.isAssignableFrom(LinearRing::class.java) -> Geometry.TYPENAME_LINEARRING
            clz.isAssignableFrom(Polygon::class.java) -> Geometry.TYPENAME_POLYGON
            clz.isAssignableFrom(MultiPoint::class.java) -> Geometry.TYPENAME_MULTIPOINT
            clz.isAssignableFrom(MultiLineString::class.java) -> Geometry.TYPENAME_MULTILINESTRING
            clz.isAssignableFrom(MultiPolygon::class.java) -> Geometry.TYPENAME_MULTIPOLYGON
            clz.isAssignableFrom(GeometryCollection::class.java) -> Geometry.TYPENAME_GEOMETRYCOLLECTION
            else -> throw RuntimeException("Unsupported class")
        }
    }
}
