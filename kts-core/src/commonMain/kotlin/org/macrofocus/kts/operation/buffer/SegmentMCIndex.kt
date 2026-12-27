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
package org.macrofocus.kts.operation.buffer

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.index.ItemVisitor
import org.macrofocus.kts.index.chain.MonotoneChain
import org.macrofocus.kts.index.chain.MonotoneChainBuilder.getChains
import org.macrofocus.kts.index.chain.MonotoneChainSelectAction
import org.macrofocus.kts.index.strtree.STRtree

/**
 * A spatial index over a segment sequence
 * using [MonotoneChain]s.
 *
 * @author mdavis
 * @author Luc Girardin (Kotlin port)
 */
internal class SegmentMCIndex(segs: Array<Coordinate>) {
    private val index: STRtree

    init {
        index = buildIndex(segs)
    }

    private fun buildIndex(segs: Array<Coordinate>): STRtree {
        val index = STRtree()
        val segChains: List<MonotoneChain> = getChains(segs, segs)
        for (mc in segChains) {
            index.insert(mc.envelope, mc)
        }
        return index
    }

    fun query(env: Envelope?, action: MonotoneChainSelectAction?) {
        index.query(env, object : ItemVisitor {
            override fun visitItem(item: Any?) {
                val testChain = item as MonotoneChain?
                testChain!!.select(env!!, action!!)
            }
        })
    }
}