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
package org.macrofocus.kts.triangulate

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.io.WKTWriter

/**
 * Indicates a failure during constraint enforcement.
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 * @version 1.0
 */
class ConstraintEnforcementException : RuntimeException {
    private var pt: Coordinate? = null

    /**
     * Creates a new instance with a given message.
     *
     * @param msg a string
     */
    constructor(msg: String?) : super(msg)

    /**
     * Creates a new instance with a given message and approximate location.
     *
     * @param msg a string
     * @param pt the location of the error
     */
    constructor(msg: String, pt: Coordinate?) : super(msgWithCoord(msg, pt)) {
        this.pt = Coordinate(pt!!)
    }

    /**
     * Gets the approximate location of this error.
     *
     * @return a location
     */
    fun getCoordinate(): Coordinate? {
        return pt
    }

    companion object {
        private const val serialVersionUID = 386496846550080140L
        private fun msgWithCoord(msg: String, pt: Coordinate?): String {
            return if (pt != null) msg + " [ " + WKTWriter.toPoint(pt) + " ]" else msg
        }
    }
}