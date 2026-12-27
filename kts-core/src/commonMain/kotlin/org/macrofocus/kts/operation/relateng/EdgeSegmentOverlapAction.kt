/*
 * Copyright (c) 2023 Martin Davis.
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at
 *
 * http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.operation.relateng

import org.macrofocus.kts.index.chain.MonotoneChain
import org.macrofocus.kts.index.chain.MonotoneChainOverlapAction
import org.macrofocus.kts.noding.SegmentIntersector
import org.macrofocus.kts.noding.SegmentString

/**
 * @author Luc Girardin (Kotlin port)
 */
class EdgeSegmentOverlapAction(private val si: SegmentIntersector) : MonotoneChainOverlapAction() {
    override fun overlap(mc1: MonotoneChain, start1: Int, mc2: MonotoneChain, start2: Int) {
        val ss1 = mc1.context as SegmentString
        val ss2 = mc2.context as SegmentString
        si.processIntersections(ss1, start1, ss2, start2)
    }
}
