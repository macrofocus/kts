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

/**
 * Simplifies a collection of TaggedLineStrings, preserving topology
 * (in the sense that no new intersections are introduced).
 * This class is essentially just a container for the common
 * indexes used by [TaggedLineStringSimplifier].
 *
 * @author Luc Girardin (Kotlin port)
 */
internal class TaggedLinesSimplifier {
    private var inputIndex: LineSegmentIndex = LineSegmentIndex()
    private var outputIndex: LineSegmentIndex = LineSegmentIndex()

    private var distanceTolerance = 0.0

    private var isIndexUsed = false

    /**
     * The lines simplified using a [LineSectionIndex], if any, and the tolerance used.
     */
    private var sectionLines: Collection<TaggedLineString>? = null
    private var sectionTolerance = 0.0

    /**
     * Sets the distance tolerance for the simplification.
     * All vertices in the simplified geometry will be within this
     * distance of the original geometry.
     *
     * @param distanceTolerance the approximation tolerance to use
     */
    fun setDistanceTolerance(distanceTolerance: Double) {
        this.distanceTolerance = distanceTolerance
    }

    /**
     * Simplify a collection of TaggedLineStrings
     *
     * @param taggedLines the collection of lines to simplify
     */
    fun simplify(taggedLines: Collection<TaggedLineString>) {
        if (sectionLines != null) restoreIndexes()

        if (!isIndexUsed) {
            isIndexUsed = true
            inputIndex.sectionIndex = LineSectionIndex.create(taggedLines)
        }
        if (inputIndex.sectionIndex != null) {
            sectionLines = taggedLines
            sectionTolerance = distanceTolerance
        } else {
            addToInputIndex(taggedLines)
        }
        simplify(taggedLines, distanceTolerance)
    }

    /**
     * Restores the indexes to the state a previous simplification leaves them in
     * if it does not use a [LineSectionIndex], since further lines are simplified relative to them.
     * This is rare, so the previous simplification is just repeated.
     */
    private fun restoreIndexes() {
        val lines = sectionLines!!.map { TaggedLineString(it.parent, it.minimumSize, it.isRing) }
        sectionLines = null
        inputIndex = LineSegmentIndex()
        outputIndex = LineSegmentIndex()
        addToInputIndex(lines)
        simplify(lines, sectionTolerance)
    }

    private fun addToInputIndex(taggedLines: Collection<TaggedLineString>) {
        val i = taggedLines.iterator()
        while (i.hasNext()) {
            inputIndex.add(i.next())
        }
    }

    private fun simplify(taggedLines: Collection<TaggedLineString>, distanceTolerance: Double) {
        val jumpChecker = ComponentJumpChecker(taggedLines)
        val i = taggedLines.iterator()
        while (i.hasNext()) {
            val tlss: TaggedLineStringSimplifier =
                TaggedLineStringSimplifier(inputIndex, outputIndex, jumpChecker)
            tlss.simplify(i.next(), distanceTolerance)
        }
    }
}
