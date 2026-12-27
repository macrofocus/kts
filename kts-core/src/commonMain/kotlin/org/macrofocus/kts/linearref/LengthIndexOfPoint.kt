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
package org.macrofocus.kts.linearref

import org.macrofocus.kts.algorithm.distance.DistanceBound
import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.util.Assert.isTrue

/**
 * Computes the length index of the point
 * on a linear [Geometry] nearest a given [Coordinate].
 * The nearest point is not necessarily unique; this class
 * always computes the nearest point closest to
 * the start of the geometry.
 *
 * @author Luc Girardin (Kotlin port)
 */
internal class LengthIndexOfPoint(private val linearGeom: Geometry) {
    /**
     * Find the nearest location along a linear [Geometry] to a given point.
     *
     * @param inputPt the coordinate to locate
     * @return the location of the nearest point
     */
    fun indexOf(inputPt: Coordinate): Double {
        return indexOfFromStart(inputPt, -1.0)
    }

    /**
     * Finds the nearest index along the linear [Geometry]
     * to a given [Coordinate]
     * after the specified minimum index.
     * If possible the location returned will be strictly greater than the
     * `minLocation`.
     * If this is not possible, the
     * value returned will equal `minLocation`.
     * (An example where this is not possible is when
     * minLocation = [end of line] ).
     *
     * @param inputPt the coordinate to locate
     * @param minIndex the minimum location for the point location
     * @return the location of the nearest point
     */
    fun indexOfAfter(inputPt: Coordinate, minIndex: Double): Double {
        if (minIndex < 0.0) return indexOf(inputPt)

        // sanity check for minIndex at or past end of line
        val endIndex = linearGeom.length
        if (endIndex < minIndex) return endIndex
        val closestAfter = indexOfFromStart(inputPt, minIndex)
        /**
         * Return the minDistanceLocation found.
         */
        isTrue(
            closestAfter >= minIndex,
            "computed index is before specified minimum index"
        )
        return closestAfter
    }

    private fun indexOfFromStart(inputPt: Coordinate, minIndex: Double): Double {
        var minDistance = Double.MAX_VALUE
        var upperBound = DistanceBound.upper(minDistance)
        var ptMeasure = minIndex
        var segmentStartMeasure = 0.0
        val seg = LineSegment()
        val it = LinearIterator(linearGeom)
        while (it.hasNext()) {
            if (!it.isEndOfLine) {
                seg.p0 = it.segmentStart
                seg.p1 = it.segmentEnd!!
                val segDistance = DistanceBound.pointToSegment(inputPt, seg.p0, seg.p1, upperBound)
                val segLength = seg.length
                if (segDistance < minDistance) {
                    val segMeasureToPt = segmentNearestMeasure(seg, segLength, inputPt, segmentStartMeasure)
                    if (segMeasureToPt > minIndex) {
                        ptMeasure = segMeasureToPt
                        minDistance = segDistance
                        upperBound = DistanceBound.upper(minDistance)
                    }
                }
                segmentStartMeasure += segLength
            }
            it.next()
        }
        return ptMeasure
    }

    private fun segmentNearestMeasure(
        seg: LineSegment, segLength: Double, inputPt: Coordinate,
        segmentStartMeasure: Double
    ): Double {
        // found new minimum, so compute location distance of point
        val projFactor = seg.projectionFactor(inputPt)
        if (projFactor <= 0.0) return segmentStartMeasure
        return if (projFactor <= 1.0) segmentStartMeasure + projFactor * segLength else segmentStartMeasure + segLength
        // projFactor > 1.0
    }

    companion object {
        fun indexOf(linearGeom: Geometry, inputPt: Coordinate): Double {
            val locater = LengthIndexOfPoint(linearGeom)
            return locater.indexOf(inputPt)
        }

        fun indexOfAfter(linearGeom: Geometry, inputPt: Coordinate, minIndex: Double): Double {
            val locater = LengthIndexOfPoint(linearGeom)
            return locater.indexOfAfter(inputPt, minIndex)
        }
    }
}