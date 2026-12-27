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
package org.macrofocus.kts.algorithm.distance

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.io.WKTWriter

/**
 * Contains a pair of points and the distance between them.
 * Provides methods to update with a new point pair with
 * either maximum or minimum distance.
 *
 * @author Luc Girardin (Kotlin port)
 */
class PointPairDistance
/**
 * Creates an instance of this class
 */
{
    /**
     * Gets the paired points
     * @return the paired points
     */
    val coordinates = arrayOf(Coordinate(), Coordinate())

    /**
     * Gets the distance between the paired points
     * @return the distance between the paired points
     */
    var distance = Double.NaN
        private set
    private var isNull = true

    /**
     * The [DistanceBound.upper] bound of the squared distance above which [setMinimum] changes nothing (NaN if there is none).
     */
    internal val upperBound: Double
        get() = if (isNull) Double.NaN else DistanceBound.upper(distance)

    /**
     * The [DistanceBound.lower] bound of the squared distance below which [setMaximum] changes nothing (NaN if there is none).
     */
    internal val lowerBound: Double
        get() = if (isNull) Double.NaN else DistanceBound.lower(distance)

    /**
     * Initializes this instance.
     */
    fun initialize() {
        isNull = true
    }

    /**
     * Initializes the points, computing the distance between them.
     * @param p0 the 1st point
     * @param p1 the 2nd point
     */
    fun initialize(p0: Coordinate, p1: Coordinate?) {
        initialize(p0, p1, p0.distance(p1!!))
    }

    /**
     * Initializes the points, avoiding recomputing the distance.
     * @param p0 the 1st point
     * @param p1 the 2nd point
     * @param distance the distance between p0 and p1
     */
    fun initialize(p0: Coordinate?, p1: Coordinate?, distance: Double) {
        coordinates[0].setCoordinate(p0!!)
        coordinates[1].setCoordinate(p1!!)
        this.distance = distance
        isNull = false
    }

    /**
     * Gets one of the paired points
     * @param i the index of the paired point (0 or 1)
     * @return A point
     */
    fun getCoordinate(i: Int): Coordinate {
        return coordinates[i]
    }

    fun setMaximum(ptDist: PointPairDistance) {
        setMaximum(ptDist.coordinates[0], ptDist.coordinates[1])
    }

    fun setMaximum(p0: Coordinate, p1: Coordinate?) {
        if (isNull) {
            initialize(p0, p1)
            return
        }
        val dist = p0.distance(p1!!)
        if (dist > distance) initialize(p0, p1, dist)
    }

    fun setMinimum(ptDist: PointPairDistance) {
        setMinimum(ptDist.coordinates[0], ptDist.coordinates[1])
    }

    fun setMinimum(p0: Coordinate, p1: Coordinate?) {
        if (isNull) {
            initialize(p0, p1)
            return
        }
        val dist = p0.distance(p1!!)
        if (dist < distance) initialize(p0, p1, dist)
    }

    override fun toString(): String {
        return WKTWriter.toLineString(coordinates[0], coordinates[1])
    }
}