/*
 * Copyright (c) 2021 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.precision

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.CoordinateSequence
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.PrecisionModel
import org.macrofocus.kts.geom.util.GeometryTransformer

/**
 * A transformer to reduce the precision of a geometry pointwise.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
internal class PointwisePrecisionReducerTransformer(private val targetPM: PrecisionModel) : GeometryTransformer() {
    override fun transformCoordinates(
        coordinates: CoordinateSequence?, parent: Geometry?
    ): CoordinateSequence? {
        if (coordinates!!.size() == 0) return null
        val coordsReduce = reducePointwise(coordinates)
        return factory!!.coordinateSequenceFactory.create(coordsReduce)
    }

    private fun reducePointwise(coordinates: CoordinateSequence): Array<Coordinate> {
        val coordReduce = arrayOfNulls<Coordinate>(coordinates.size())
        // copy coordinates and reduce
        for (i in 0 until coordinates.size()) {
            val coord = coordinates.getCoordinate(i).copy()
            targetPM.makePrecise(coord)
            coordReduce[i] = coord
        }
        return coordReduce.requireNoNulls()
    }

    companion object {
        fun reduce(geom: Geometry?, targetPM: PrecisionModel): Geometry {
            val trans = PointwisePrecisionReducerTransformer(targetPM)
            return trans.transform(geom!!)
        }
    }
}