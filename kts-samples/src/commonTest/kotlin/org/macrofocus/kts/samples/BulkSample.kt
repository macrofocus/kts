package org.macrofocus.kts.samples

import kotlinx.coroutines.flow.count
import kotlinx.coroutines.test.runTest
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.Point
import org.macrofocus.kts.RegionLocator
import org.macrofocus.kts.SpatialPredicate
import org.macrofocus.kts.geometry
import org.macrofocus.kts.spatialJoin
import org.macrofocus.kts.spatialJoinConcurrently
import org.macrofocus.kts.spatialJoinFlow
import org.macrofocus.kts.unionAllConcurrently
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class BulkSample {
    private val random = Random(3)
    private val districts: List<Geometry> = (0 until 100).map { i -> geometry { box(i % 10 * 10.0, i / 10 * 10.0, i % 10 * 10.0 + 10, i / 10 * 10.0 + 10) } }
    private val shops: List<Point> = List(10_000) { geometry { point(random.nextDouble(-10.0, 110.0), random.nextDouble(-10.0, 110.0)) } }

    @Test
    fun join() = runTest {
        // tag::spatial-join[]
        // Every (shop, district) pair where the shop is within the district: the right side is indexed and prepared
        val pairs: List<Pair<Point, Geometry>> = spatialJoin(shops, districts, SpatialPredicate.Within)
        println(pairs.size)                              // 6986

        // The same on all cores (Dispatchers.Default), in the same order
        val concurrent = spatialJoinConcurrently(shops, districts, SpatialPredicate.Within, leftGeometry = { it }, rightGeometry = { it })
        println(concurrent == pairs)                     // true

        // As a flow, chunk by chunk, as soon as each is tested
        println(spatialJoinFlow(shops, districts, SpatialPredicate.Within, leftGeometry = { it }, rightGeometry = { it }).count()) // 6986
        // end::spatial-join[]
        assertEquals(pairs, concurrent)
    }

    @Test
    fun locateAll() = runTest {
        // tag::locate-all[]
        val xs = DoubleArray(1_000_000) { random.nextDouble(0.0, 100.0) }
        val ys = DoubleArray(1_000_000) { random.nextDouble(0.0, 100.0) }
        val locator = RegionLocator(districts) { it }
        val located: List<Geometry?> = locator.locateAll(xs, ys)   // in chunks, on all cores
        println(located.count { it != null })                      // 1000000
        // end::locate-all[]
        assertEquals(1_000_000, located.count { it != null })
    }

    @Test
    fun union() = runTest {
        // tag::union-concurrently[]
        // Groups neighbours along a Hilbert curve, unions the groups concurrently, then the results
        val all = districts.unionAllConcurrently()!!
        println(all.area)                                           // 10000.0
        // end::union-concurrently[]
        assertEquals(10_000.0, all.area, 1e-6)
    }
}
