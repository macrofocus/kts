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
package org.macrofocus.kts.operation.union

import org.macrofocus.kts.algorithm.PointLocator
import org.macrofocus.kts.geom.*
import org.macrofocus.kts.geom.CoordinateArrays.toCoordinateArray
import org.macrofocus.kts.geom.util.GeometryCombiner
import org.macrofocus.kts.legacy.TreeSet
import kotlin.jvm.JvmStatic


/**
 * Computes the union of a [Puntal] geometry with
 * another arbitrary [Geometry].
 * Does not copy any component geometries.
 *
 * @author mbdavis
 * @author Luc Girardin (Kotlin port)
 */
class PointGeometryUnion(pointGeom: Puntal, otherGeom: Geometry) {
    private val pointGeom: Geometry = pointGeom as Geometry
    private val otherGeom: Geometry = otherGeom
    private val geomFact: GeometryFactory
    fun union(): Geometry? {
        val locater = PointLocator()
        // use a set to eliminate duplicates, as required for union
        val exteriorCoords: MutableSet<Coordinate> = TreeSet()
        for (i in 0 until pointGeom.numGeometries) {
            val point = pointGeom.getGeometryN(i) as Point
            val coord = point.coordinate
            val loc = locater.locate(coord!!, otherGeom)
            if (loc == Location.EXTERIOR) exteriorCoords.add(coord)
        }

        // if no points are in exterior, return the other geom
        if (exteriorCoords.size == 0) return otherGeom

        // make a puntal geometry of appropriate size
        var ptComp: Geometry? = null
        val coords = toCoordinateArray(exteriorCoords)
        ptComp = if (coords.size == 1) {
            geomFact.createPoint(coords[0])
        } else {
            geomFact.createMultiPointFromCoords(coords)
        }

        // add point component to the other geometry
        return GeometryCombiner.combine(ptComp, otherGeom)
    }

    companion object {
        @JvmStatic
        fun union(pointGeom: Puntal, otherGeom: Geometry): Geometry? {
            val unioner = PointGeometryUnion(pointGeom, otherGeom)
            return unioner.union()
        }
    }

    init {
        geomFact = otherGeom.factory
    }
}