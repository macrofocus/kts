/*
 * Copyright (c) 2016 Vivid Solutions, and others.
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
package org.macrofocus.kts.noding.snapround

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.GeometryFactory
import org.macrofocus.kts.geom.LineString
import org.macrofocus.kts.geom.PrecisionModel
import org.macrofocus.kts.geom.util.LinearComponentExtracter
import org.macrofocus.kts.noding.NodedSegmentString
import org.macrofocus.kts.noding.Noder
import org.macrofocus.kts.noding.NodingValidator
import org.macrofocus.kts.noding.SegmentString

/**
 * Nodes the linework in a list of [Geometry]s using Snap-Rounding
 * to a given [PrecisionModel].
 *
 * Input coordinates do not need to be rounded to the
 * precision model.
 * All output coordinates are rounded to the precision model.
 *
 * This class does **not** dissolve the output linework,
 * so there may be duplicate linestrings in the output.
 * Subsequent processing (e.g. polygonization) may require
 * the linework to be unique.  Using `UnaryUnion` is one way
 * to do this (although this is an inefficient approach).
 *
 * @author Luc Girardin (Kotlin port)
 */
class GeometryNoder
/**
 * Creates a new noder which snap-rounds to a grid specified
 * by the given [PrecisionModel].
 *
 * @param pm the precision model for the grid to snap-round to
 */(private val pm: PrecisionModel) {
    private var geomFact: GeometryFactory? = null
    private var isValidityChecked = false

    /**
     * Sets whether noding validity is checked after noding is performed.
     *
     * @param isValidityChecked
     */
    fun setValidate(isValidityChecked: Boolean) {
        this.isValidityChecked = isValidityChecked
    }

    /**
     * Nodes the linework of a set of Geometrys using SnapRounding.
     *
     * @param geoms a Collection of Geometrys of any type
     * @return a List of LineStrings representing the noded linework of the input
     */
    fun node(geoms: Collection<*>): MutableList<LineString> {
        // get geometry factory
        val geom0 = geoms.iterator().next() as Geometry
        geomFact = geom0.factory
        val segStrings: MutableList<SegmentString> = toSegmentStrings(extractLines(geoms))
        val sr: Noder = SnapRoundingNoder(pm)
        sr.computeNodes(segStrings)
        val nodedLines: Collection<SegmentString> = sr.nodedSubstrings!!

        //TODO: improve this to check for full snap-rounded correctness
        if (isValidityChecked) {
            val nv = NodingValidator(nodedLines)
            nv.checkValid()
        }
        return toLineStrings(nodedLines)
    }

    private fun toLineStrings(segStrings: Collection<*>): MutableList<LineString> {
        val lines: MutableList<LineString> = ArrayList()
        val it = segStrings.iterator()
        while (it.hasNext()) {
            val ss: SegmentString = it.next() as SegmentString
            // skip collapsed lines
            if (ss.size() < 2) {
                continue
            }
            lines.add(geomFact!!.createLineString(ss.coordinates))
        }
        return lines
    }

    private fun extractLines(geoms: Collection<*>): MutableList<Geometry> {
        val lines: MutableList<Geometry> = ArrayList()
        val lce = LinearComponentExtracter(lines)
        val it = geoms.iterator()
        while (it.hasNext()) {
            val geom = it.next() as Geometry
            geom.apply(lce)
        }
        return lines
    }

    private fun toSegmentStrings(lines: Collection<*>): MutableList<SegmentString> {
        val segStrings: MutableList<SegmentString> = ArrayList()
        val it = lines.iterator()
        while (it.hasNext()) {
            val line = it.next() as LineString
            segStrings.add(NodedSegmentString(line.coordinates, null))
        }
        return segStrings
    }
}