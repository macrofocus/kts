/*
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
package org.macrofocus.kts.simplify

import org.macrofocus.kts.geom.Coordinate
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.index.ItemVisitor
import org.macrofocus.kts.index.hprtree.HPRtree
import org.macrofocus.kts.legacy.Math.abs

/**
 * An index on the segments of a set of [TaggedLineString]s, from which segments can be removed.
 * It finds the same segments as a [LineSegmentIndex], in another order.
 * It is faster because it indexes short sections of the lines instead of single segments,
 * and because removing a segment only marks it.
 *
 * If a [LineSegmentIndex] contains several equal segments,
 * removing one of them removes the first one in the order of its quadtree.
 * This can not be reproduced, so this index is not available for such lines.
 *
 * @author Luc Girardin
 */
internal class LineSectionIndex private constructor(lines: Collection<TaggedLineString>) {
    private val index = HPRtree()

    init {
        for (line in lines) {
            val size = line.segments.size
            line.isIndexed = BooleanArray(size) { true }
            var start = 0
            while (start < size) {
                val end = minOf(start + SECTION_SIZE, size)
                val section = Section(line, start, end)
                index.insert(section.computeEnvelope(), section)
                start = end
            }
        }
    }

    /**
     * Removes consecutive segments of an indexed line.
     */
    fun remove(line: TaggedLineString, start: Int, end: Int) {
        line.isIndexed!!.fill(false, start, end)
    }

    /**
     * Removes the segment which is equal to a segment, if there is one.
     */
    fun remove(seg: LineSegment) {
        index.query(Envelope(seg.p0, seg.p1), object : ItemVisitor {
            override fun visitItem(item: Any?) {
                (item as Section).remove(seg)
            }
        })
    }

    fun query(querySeg: LineSegment): MutableList<Any> {
        val visitor = LineSegmentVisitor(querySeg)
        index.query(Envelope(querySeg.p0, querySeg.p1), object : ItemVisitor {
            override fun visitItem(item: Any?) {
                (item as Section).visit(visitor)
            }
        })
        return visitor.getItems()
    }

    /**
     * A section of consecutive segments of a line.
     */
    private class Section(private val line: TaggedLineString, private val start: Int, private val end: Int) {

        fun computeEnvelope(): Envelope {
            val env = Envelope(line.getSegment(start)!!.p0)
            for (i in start until end) {
                env.expandToInclude(line.getSegment(i)!!.p1)
            }
            return env
        }

        fun visit(visitor: ItemVisitor) {
            val isIndexed = line.isIndexed!!
            for (i in start until end) {
                if (isIndexed[i]) visitor.visitItem(line.getSegment(i))
            }
        }

        fun remove(seg: LineSegment) {
            val isIndexed = line.isIndexed!!
            for (i in start until end) {
                if (isIndexed[i] && seg == line.getSegment(i)) isIndexed[i] = false
            }
        }
    }

    companion object {
        private const val SECTION_SIZE = 8

        private const val HASH_FACTOR = -1640531535

        /**
         * Ordinates up to this magnitude are far from the range
         * in which the quadtree of a [LineSegmentIndex] can not be built.
         */
        private const val MAX_ORDINATE = 1e100

        /**
         * Creates an index on the segments of some lines.
         *
         * @return the index, or null if it might not behave as a [LineSegmentIndex]
         */
        fun create(lines: Collection<TaggedLineString>): LineSectionIndex? {
            return if (hasDistinctSegments(lines)) LineSectionIndex(lines) else null
        }

        /**
         * Tests if no two segments are equal, using a hash table with open addressing.
         */
        private fun hasDistinctSegments(lines: Collection<TaggedLineString>): Boolean {
            var size = 0
            for (line in lines) size += line.segments.size
            var capacity = 16
            while (capacity < 2 * size) capacity *= 2
            val table = arrayOfNulls<TaggedLineSegment>(capacity)
            for (line in lines) {
                for (seg in line.segments) {
                    if (!isInRange(seg!!.p0) || !isInRange(seg.p1)) return false
                    var i = hash(seg) and (capacity - 1)
                    while (true) {
                        val other = table[i] ?: break
                        if (other == seg) return false
                        i = (i + 1) and (capacity - 1)
                    }
                    table[i] = seg
                }
            }
            return true
        }

        private fun isInRange(p: Coordinate): Boolean {
            return abs(p.x) <= MAX_ORDINATE && abs(p.y) <= MAX_ORDINATE
        }

        private fun hash(seg: LineSegment): Int {
            var hash = mix(0, seg.p0.x)
            hash = mix(hash, seg.p0.y)
            hash = mix(hash, seg.p1.x)
            return mix(hash, seg.p1.y)
        }

        /**
         * Adds an ordinate to a hash code.
         * The bits are mixed since those of round ordinates only differ in the high ones.
         */
        private fun mix(hash: Int, ordinate: Double): Int {
            //-- adding 0.0 makes the hash of -0.0 the same as that of 0.0, which is equal
            val h = (hash xor (ordinate + 0.0).hashCode()) * HASH_FACTOR
            return h xor (h ushr 15)
        }
    }
}
