/*
 * Copyright (c) 2019 Martin Davis.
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
package org.macrofocus.kts.operation.overlayng

import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.noding.BoundaryChainNoder
import org.macrofocus.kts.noding.Noder
import org.macrofocus.kts.noding.SegmentExtractingNoder
import kotlin.jvm.JvmStatic

/**
 * Unions a valid coverage of polygons or lines
 * in an efficient way.
 *
 * A **polygonal coverage** is a collection of [Polygon]s
 * which satisfy the following conditions:
 *
 *  1. **Vector-clean** - Line segments within the collection
 * must either be identical or intersect only at endpoints.
 *  1. **Non-overlapping** - No two polygons
 * may overlap. Equivalently, polygons must be interior-disjoint.
 *
 *
 * A **linear coverage** is a collection of [LineString]s
 * which satisfies the **Vector-clean** condition.
 * Note that this does not require the LineStrings to be fully noded
 * - i.e. they may contain coincident linework.
 * Coincident line segments are dissolved by the union.
 * Currently linear output is not merged (this may be added in a future release.)
 *
 * No checking is done to determine whether the input is a valid coverage.
 * This is because coverage validation involves segment intersection detection,
 * which is much more expensive than the union phase.
 * If the input is not a valid coverage
 * then in some cases this will be detected during processing
 * and a [org.macrofocus.kts.geom.TopologyException] is thrown.
 * Otherwise, the computation will produce output, but it will be invalid.
 *
 * Unioning a valid coverage implies that no new vertices are created.
 * This means that a precision model does not need to be specified.
 * The precision of the vertices in the output geometry is not changed.
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 *
 * @see BoundaryChainNoder
 *
 * @see SegmentExtractingNoder
 */
object CoverageUnion {
    /**
     * Unions a valid polygonal coverage or linear network.
     *
     * @param coverage a coverage of polygons or lines
     * @return the union of the coverage
     *
     * @throws TopologyException in some cases if the coverage is invalid
     */
    @JvmStatic
    fun union(coverage: Geometry): Geometry? {
        var noder: Noder = BoundaryChainNoder()
        //-- these are less performant
        //Noder noder = new SegmentExtractingNoder();
        //Noder noder = new BoundarySegmentNoder();

        //-- linear networks require a segment-extracting noder
        if (coverage.dimension < 2) {
            noder = SegmentExtractingNoder()
        }

        // a precision model is not needed since no noding is done
        return OverlayNG.union(coverage, null, noder)
    }
}