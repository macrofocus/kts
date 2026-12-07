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

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.Envelope
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.prep.PreparedGeometry
import org.locationtech.jts.geom.prep.PreparedGeometryFactory
import org.locationtech.jts.index.strtree.STRtree
import org.locationtech.jts.io.WKBReader
import org.locationtech.jts.io.WKTWriter
import org.locationtech.jts.operation.union.UnaryUnionOp
import org.locationtech.jts.simplify.TopologyPreservingSimplifier

/**
 * The input of the benchmarks (scripts/prepare-data.py): the provinces and countries of Natural Earth 1:10m as
 * `<ADM0_A3>\t<hex WKB>` lines, and 1,000,000 random points as `<x>\t<y>` lines.
 */
class Data(dir: String) {
    val provinceKeys: List<String>
    val provinceWkb: List<String>
    val countryWkb: List<String>
    val xs: DoubleArray
    val ys: DoubleArray

    init {
        val provinces = lines("$dir/admin1.tsv")
        provinceKeys = provinces.map { it.substringBefore('\t') }
        provinceWkb = provinces.map { it.substringAfter('\t') }
        countryWkb = lines("$dir/admin0.tsv").map { it.substringAfter('\t') }
        val points = lines("$dir/points.tsv")
        xs = DoubleArray(points.size) { points[it].substringBefore('\t').toDouble() }
        ys = DoubleArray(points.size) { points[it].substringAfter('\t').toDouble() }
    }

    private fun lines(path: String) = readText(path).split('\n').filter { it.isNotEmpty() }
}

fun parse(wkb: List<String>, factory: GeometryFactory = GeometryFactory()): List<Geometry> {
    val reader = WKBReader(factory)
    return wkb.map { reader.read(hexToBytes(it))!! }
}

/**
 * Hexadecimal to bytes. Not WKBReader.hexToBytes: Kotlin calls a static of KTS through its companion object
 * (`WKBReader.Companion`), which JTS has not, so that this file would not run against jts-core. Only instance members
 * are used here for that reason.
 */
fun hexToBytes(hex: String): ByteArray {
    fun digit(c: Char) = if (c <= '9') c - '0' else (c.lowercaseChar() - 'a') + 10
    return ByteArray(hex.length / 2) { ((digit(hex[2 * it]) shl 4) or digit(hex[2 * it + 1])).toByte() }
}

/** Douglas-Peucker preserving the topology, at 0.01 degrees. */
fun simplify(geometry: Geometry): Geometry = TopologyPreservingSimplifier(geometry).apply { setDistanceTolerance(0.01) }.resultGeometry

/**
 * The operations every implementation runs, written against the API of JTS only: the same class files run against
 * kts-core and against jts-core on the JVM (the task benchmarkJts), and compiled for JS, Wasm and native against kts-core.
 */
fun coreBenchmarks(harness: Harness, data: Data) {
    val factory = GeometryFactory()
    val provinces = parse(data.provinceWkb, factory)
    val countries = parse(data.countryWkb, factory)

    harness.measure("Parse WKB") { parse(data.provinceWkb, factory).sumOf { it.numPoints } }

    harness.measure("Area and length") { provinces.sumOf { it.area + it.length }.toLong() }

    harness.measure("Validity") { provinces.count { it.isValid } }

    harness.measure("Centroid and convex hull") {
        provinces.sumOf { it.centroid!!.x + it.convexHull()!!.numPoints }.toLong()
    }

    harness.measure("Simplify") {
        provinces.sumOf { simplify(it).numPoints }
    }

    harness.measure("Buffer") {
        countries.sumOf { it.buffer(0.1).numPoints }
    }

    harness.measure("Dissolve") {
        val byCountry = LinkedHashMap<String, MutableList<Geometry>>()
        for (i in provinces.indices) byCountry.getOrPut(data.provinceKeys[i]) { ArrayList() } += provinces[i]
        byCountry.values.sumOf { UnaryUnionOp(it).union()!!.numPoints }
    }

    harness.measure("Point in polygon join") {
        // An STRtree of the prepared provinces, then for each point the provinces whose envelope holds it, tested
        val preparedFactory = PreparedGeometryFactory()
        val tree = STRtree()
        for (province in provinces) tree.insert(province.envelopeInternal, preparedFactory.create(province))
        tree.build()
        var matches = 0L
        val search = Envelope()
        for (i in data.xs.indices) {
            val x = data.xs[i]
            val y = data.ys[i]
            search.init(x, x, y, y)
            @Suppress("UNCHECKED_CAST")
            val candidates = tree.query(search) as List<PreparedGeometry>
            if (candidates.isEmpty()) continue
            val point = factory.createPoint(Coordinate(x, y))
            for (candidate in candidates) if (candidate.intersects(point)) matches++
        }
        matches
    }

    harness.measure("Write WKT") {
        val writer = WKTWriter(2)
        provinces.sumOf { writer.write(it).length.toLong() }
    }
}
