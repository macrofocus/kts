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
package org.macrofocus.kts.noding

import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.index.SpatialIndex
import org.macrofocus.kts.index.chain.MonotoneChain
import org.macrofocus.kts.index.chain.MonotoneChainBuilder.getChains
import org.macrofocus.kts.index.chain.MonotoneChainOverlapAction
import org.macrofocus.kts.index.strtree.STRtree

/**
 * Intersects two sets of [SegmentString]s using a index based
 * on [MonotoneChain]s and a [SpatialIndex].
 *
 * Thread-safe and immutable.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class MCIndexSegmentSetMutualIntersector : SegmentSetMutualIntersector {
    /**
     * The [SpatialIndex] used should be something that supports
     * envelope (range) queries efficiently (such as a
     * [org.macrofocus.kts.index.quadtree.Quadtree]
     * or [STRtree].
     */
    private val index = STRtree()
    private var overlapTolerance = 0.0
    private var envelope: Envelope? = null

    /**
     * Constructs a new intersector for a given set of [SegmentString]s.
     *
     * @param baseSegStrings the base segment strings to intersect
     */
    constructor(baseSegStrings: Collection<*>) {
        initBaseSegments(baseSegStrings)
    }

    constructor(baseSegStrings: Collection<*>, env: Envelope?) {
        this.envelope = env
        initBaseSegments(baseSegStrings)
    }

    constructor(baseSegStrings: Collection<*>, overlapTolerance: Double) {
        initBaseSegments(baseSegStrings)
        this.overlapTolerance = overlapTolerance
    }

    /**
     * Gets the index constructed over the base segment strings.
     *
     * NOTE: To retain thread-safety, treat returned value as immutable!
     *
     * @return the constructed index
     */
    fun getIndex(): SpatialIndex {
        return index
    }

    private fun initBaseSegments(segStrings: Collection<*>) {
        val i = segStrings.iterator()
        while (i.hasNext()) {
            val ss = i.next() as SegmentString
            if (ss.size() == 0) continue
            addToIndex(ss)
        }
        // build index to ensure thread-safety
        index.build()
    }

    private fun addToIndex(segStr: SegmentString) {
        val segChains: MutableList<MonotoneChain> = getChains(segStr.coordinates, segStr)
        val i: Iterator<*> = segChains.iterator()
        while (i.hasNext()) {
            val mc = i.next() as MonotoneChain
            if (envelope == null || envelope!!.intersects(mc.envelope)) {
                index.insert(mc.getEnvelope(overlapTolerance), mc)
            }
        }
    }

    /**
     * Calls [SegmentIntersector.processIntersections]
     * for all *candidate* intersections between
     * the given collection of SegmentStrings and the set of indexed segments.
     *
     * @param segStrings set of segments to intersect
     * @param segInt segment intersector to use
     */
    override fun process(segStrings: Collection<*>?, segInt: SegmentIntersector?) {
        val monoChains: MutableList<MonotoneChain> = ArrayList()
        val i = segStrings!!.iterator()
        while (i.hasNext()) {
            addToMonoChains(i.next() as SegmentString, monoChains)
        }
        intersectChains(monoChains, segInt!!)
        //    System.out.println("MCIndexBichromaticIntersector: # chain overlaps = " + nOverlaps);
//    System.out.println("MCIndexBichromaticIntersector: # oct chain overlaps = " + nOctOverlaps);
    }

    private fun addToMonoChains(segStr: SegmentString, monoChains: MutableList<MonotoneChain>) {
        if (segStr.size() == 0) return
        val segChains: MutableList<MonotoneChain> = getChains(segStr.coordinates, segStr)
        val i: Iterator<*> = segChains.iterator()
        while (i.hasNext()) {
            val mc = i.next() as MonotoneChain
            if (envelope == null || envelope!!.intersects(mc.envelope)) {
                monoChains.add(mc)
            }
        }
    }

    private fun intersectChains(monoChains: MutableList<MonotoneChain>, segInt: SegmentIntersector) {
        val overlapAction: MonotoneChainOverlapAction = SegmentOverlapAction(segInt)
        val i: Iterator<*> = monoChains.iterator()
        while (i.hasNext()) {
            val queryChain = i.next() as MonotoneChain
            val overlapChains: MutableList<MonotoneChain>? = index.query(queryChain.getEnvelope(overlapTolerance)) as MutableList<MonotoneChain>?
            val j: Iterator<*> = overlapChains!!.iterator()
            while (j.hasNext()) {
                val testChain = j.next() as MonotoneChain
                queryChain.computeOverlaps(testChain, overlapTolerance, overlapAction)
                if (segInt.isDone) return
            }
        }
    }

    class SegmentOverlapAction(private val si: SegmentIntersector? = null) : MonotoneChainOverlapAction() {
        override fun overlap(mc1: MonotoneChain, start1: Int, mc2: MonotoneChain, start2: Int) {
            val ss1: SegmentString? =
                mc1.context as SegmentString?
            val ss2: SegmentString? =
                mc2.context as SegmentString?
            si!!.processIntersections(ss1!!, start1, ss2!!, start2)
        }
    }
}