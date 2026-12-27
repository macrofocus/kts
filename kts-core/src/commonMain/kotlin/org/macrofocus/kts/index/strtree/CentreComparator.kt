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
package org.macrofocus.kts.index.strtree

import org.macrofocus.kts.legacy.Math.isNaN

/**
 * Compares [Boundable]s by the centre of their bounds, and sorts them computing
 * each centre once instead of twice per comparison.
 *
 * @author Luc Girardin (Kotlin port)
 */
internal abstract class CentreComparator : Comparator<Any?> {
    abstract fun centre(item: Any?): Double

    override fun compare(o1: Any?, o2: Any?): Int {
        val a = centre(o1)
        val b = centre(o2)
        return if (a > b) 1 else if (a < b) -1 else 0
    }

    /**
     * Sorts a list as `items.sortWith(this)` does. Both sorts are stable,
     * so the order is the same as long as the centres are ordered,
     * which only NaN prevents: these lists are left to `sortWith`,
     * as are the short and the mostly ordered ones, for which it is as fast.
     */
    fun sort(items: MutableList<Any?>) {
        val size = items.size
        if (size < MIN_SIZE) {
            items.sortWith(this)
            return
        }
        val centres = DoubleArray(size)
        var descents = 0
        for (i in 0 until size) {
            val c = centre(items[i])
            if (isNaN(c)) {
                items.sortWith(this)
                return
            }
            centres[i] = c
            if (i > 0 && c < centres[i - 1]) descents++
        }
        if (descents == 0) return
        // mostly in order, ascending or descending
        if (descents < size / 4 || descents > size - size / 4) {
            items.sortWith(this)
            return
        }

        // sort short runs by insertion
        var runStart = 0
        while (runStart < size) {
            val runEnd = if (size - runStart > RUN_SIZE) runStart + RUN_SIZE else size
            for (i in runStart + 1 until runEnd) {
                val c = centres[i]
                if (c >= centres[i - 1]) continue
                val item = items[i]
                var j = i
                do {
                    centres[j] = centres[j - 1]
                    items[j] = items[j - 1]
                    j--
                } while (j > runStart && c < centres[j - 1])
                centres[j] = c
                items[j] = item
            }
            runStart = runEnd
        }
        if (size <= RUN_SIZE) return

        // merge the runs, copying the left one out
        var width = RUN_SIZE
        while (width < size - width) width *= 2
        val leftCentres = DoubleArray(width)
        val leftItems = arrayOfNulls<Any>(width)
        width = RUN_SIZE
        while (width < size) {
            var start = 0
            while (start < size - width) {
                val mid = start + width
                val end = if (size - mid > width) mid + width else size
                merge(items, centres, start, mid, end, leftCentres, leftItems)
                start = end
            }
            width *= 2
        }
    }

    private fun merge(
        items: MutableList<Any?>, centres: DoubleArray, start: Int, mid: Int, end: Int,
        leftCentres: DoubleArray, leftItems: Array<Any?>
    ) {
        if (centres[mid - 1] <= centres[mid]) return
        val leftSize = mid - start
        for (i in 0 until leftSize) {
            leftCentres[i] = centres[start + i]
            leftItems[i] = items[start + i]
        }
        var left = 0
        var right = mid
        var dest = start
        while (left < leftSize && right < end) {
            // the left one first if equal, for a stable sort
            if (centres[right] < leftCentres[left]) {
                centres[dest] = centres[right]
                items[dest++] = items[right++]
            } else {
                centres[dest] = leftCentres[left]
                items[dest++] = leftItems[left++]
            }
        }
        while (left < leftSize) {
            centres[dest] = leftCentres[left]
            items[dest++] = leftItems[left++]
        }
    }

    companion object {
        private const val RUN_SIZE = 16
        private const val MIN_SIZE = 150
    }
}
