/*
 * Copyright (c) 2020 Martin Davis, and others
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
package org.macrofocus.kts.noding

/**
 * A wrapper for [Noder]s which validates
 * the output arrangement is correctly noded.
 * An arrangement of line segments is fully noded if
 * there is no line segment
 * which has another segment intersecting its interior.
 * If the noding is not correct, a [org.macrofocus.kts.geom.TopologyException] is thrown
 * with details of the first invalid location found.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 *
 * @see FastNodingValidator
 */
class ValidatingNoder(noder: Noder) : Noder {
    private val noder: Noder
    private var nodedSS: Collection<SegmentString>? = null

    /**
     * Creates a noding validator wrapping the given Noder
     *
     * @param noder the Noder to validate
     */
    init {
        this.noder = noder
    }

    /**
     * Checks whether the output of the wrapped noder is fully noded.
     * Throws an exception if it is not.
     *
     * @throws org.macrofocus.kts.geom.TopologyException
     */
    override fun computeNodes(segStrings: Collection<SegmentString>) {
        noder.computeNodes(segStrings)
        nodedSS = noder.nodedSubstrings
        validate()
    }

    private fun validate() {
        val nv: FastNodingValidator =
            FastNodingValidator(nodedSS)
        nv.checkValid()
    }

    override val nodedSubstrings: Collection<SegmentString>
        get() = nodedSS!!
}