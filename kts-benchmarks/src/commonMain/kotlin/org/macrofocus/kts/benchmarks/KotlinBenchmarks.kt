/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.benchmarks

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.operation.union.UnaryUnionOp
import org.locationtech.jts.simplify.TopologyPreservingSimplifier
import org.macrofocus.kts.RegionLocator

/** [transform] applied to every element in chunks on [Dispatchers.Default]: all cores on the JVM and natively, one in JS. */
suspend fun <T, R> List<T>.parallelMap(chunks: Int = 64, transform: (T) -> R): List<R> = coroutineScope {
    val size = (this@parallelMap.size + chunks - 1) / chunks
    this@parallelMap.chunked(size.coerceAtLeast(1)).map { chunk -> async(Dispatchers.Default) { chunk.map(transform) } }.awaitAll().flatten()
}

/**
 * The same operations with what kts-kotlin adds: the structures of its own (RegionLocator) and the operations run on
 * all cores with coroutines. Not run against JTS.
 */
suspend fun kotlinBenchmarks(harness: Harness, data: Data) {
    val factory = GeometryFactory()
    val provinces = parse(data.provinceWkb, factory)
    val countries = parse(data.countryWkb, factory)

    harness.measure("Point in polygon join (RegionLocator)") {
        val locator = RegionLocator(provinces) { it }
        var matches = 0L
        for (i in data.xs.indices) if (locator.locate(data.xs[i], data.ys[i]) != null) matches++
        matches
    }

    harness.measureSuspending("Point in polygon join (RegionLocator, concurrent)") {
        val locator = RegionLocator(provinces) { it }
        locator.locateAll(data.xs, data.ys).count { it != null }
    }

    harness.measureSuspending("Simplify (concurrent)") {
        provinces.parallelMap { simplify(it).numPoints }.sum()
    }

    harness.measureSuspending("Buffer (concurrent)") {
        // The largest countries first, so that no chunk is left with all of them
        countries.sortedByDescending { it.numPoints }.parallelMap(chunks = countries.size) { it.buffer(0.1).numPoints }.sum()
    }

    harness.measureSuspending("Dissolve (concurrent)") {
        val byCountry = LinkedHashMap<String, MutableList<Geometry>>()
        for (i in provinces.indices) byCountry.getOrPut(data.provinceKeys[i]) { ArrayList() } += provinces[i]
        byCountry.values.sortedByDescending { group -> group.sumOf { it.numPoints } }
            .parallelMap(chunks = byCountry.size) { UnaryUnionOp(it).union()!!.numPoints }.sum()
    }
}
