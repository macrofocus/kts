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

import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.Envelope.Companion.intersects
import org.macrofocus.kts.geom.LineSegment
import org.macrofocus.kts.index.ItemVisitor
import org.macrofocus.kts.index.quadtree.Quadtree

/**
 * An spatial index on a set of [LineSegment]s.
 * Supports adding and removing items.
 *
 * @author Martin Davis
 * @author Luc Girardin (Kotlin port)
 */
class LineSegmentIndex {
    private val index = Quadtree()

    /**
     * An index which is used instead of the quadtree, if set.
     * It only supports queries and removing segments.
     */
    internal var sectionIndex: LineSectionIndex? = null

    fun add(line: TaggedLineString) {
        val segs = line.segments
        for (i in segs.indices) {
            val seg = segs[i]
            add(seg)
        }
    }

    fun add(seg: LineSegment?) {
        index.insert(Envelope(seg!!.p0, seg.p1), seg)
    }

    fun remove(seg: LineSegment) {
        if (sectionIndex != null) return sectionIndex!!.remove(seg)
        index.remove(Envelope(seg.p0, seg.p1), seg)
    }

    /**
     * Removes consecutive segments of a line.
     */
    internal fun remove(line: TaggedLineString, start: Int, end: Int) {
        if (sectionIndex != null) return sectionIndex!!.remove(line, start, end)
        for (i in start until end) {
            remove(line.getSegment(i)!!)
        }
    }

    fun query(querySeg: LineSegment): MutableList<Any> {
        if (sectionIndex != null) return sectionIndex!!.query(querySeg)
        val env = Envelope(querySeg.p0, querySeg.p1)
        val visitor =
            LineSegmentVisitor(querySeg)
        index.query(env, visitor)

//    List listQueryItems = index.query(env);
//    System.out.println("visitor size = " + itemsFound.size()
//                       + "  query size = " + listQueryItems.size());
//    List itemsFound = index.query(env);
        return visitor.getItems()
    }
}

/**
 * ItemVisitor subclass to reduce volume of query results.
 */
internal class LineSegmentVisitor( // MD - only seems to make about a 10% difference in overall time.
    private val querySeg: LineSegment
) : ItemVisitor {
    private val items: ArrayList<Any> = ArrayList()
    override fun visitItem(item: Any?) {
        val seg = item as LineSegment
        if (intersects(seg.p0, seg.p1, querySeg.p0, querySeg.p1)) items.add(seg)
    }

    fun getItems(): ArrayList<Any> {
        return items
    }
}