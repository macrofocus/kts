/*
 * Copyright (c) 2016 Vivid Solutions.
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
package org.macrofocus.kts.simplify

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.geom.LineSegment
import kotlin.jvm.JvmOverloads

/**
 * A [LineSegment] which is tagged with its location in a parent [Geometry].
 * Used to index the segments in a geometry and recover the segment locations
 * from the index.
 *
 * @author Luc Girardin (Kotlin port)
 */
class TaggedLineSegment @JvmOverloads constructor(
    p0: Coordinate?,
    p1: Coordinate?,
    val parent: Geometry? = null,
    val index: Int = -1
) : LineSegment(
    p0!!, p1!!
)