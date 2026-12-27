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
package org.macrofocus.kts.geom

/**
 * Indicates an invalid or inconsistent topological situation encountered during processing
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class TopologyException : RuntimeException {
    var coordinate: Coordinate? = null
        private set

    constructor(msg: String?) : super(msg)
    constructor(msg: String, pt: Coordinate?) : super(msgWithCoord(msg, pt)) {
        coordinate = Coordinate(pt!!)
    }

    companion object {
        private const val serialVersionUID = -1713043097266896885L // JTS'
        private fun msgWithCoord(msg: String, pt: Coordinate?): String {
            return if (pt != null) "$msg [ $pt ]" else msg
        }
    }
}