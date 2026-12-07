package org.macrofocus.kts.samples

import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.buffer.BufferOp
import org.locationtech.jts.operation.buffer.BufferParameters
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

class BufferSample {
    private val reader = WKTReader()

    @Test
    fun buffer() {
        // tag::buffer[]
        val road = reader.read("LINESTRING (0 0, 100 0, 100 50)")

        // A corridor of 5 on either side, round ends and joins (8 segments per quarter circle)
        val corridor = road.buffer(5.0)
        println(corridor.area.roundToInt())   // 1573

        // Flat ends and mitred joins
        val parameters = BufferParameters().apply {
            setEndCapStyle(BufferParameters.CAP_FLAT)
            setJoinStyle(BufferParameters.JOIN_MITRE)
        }
        val flat = BufferOp.bufferOp(road, 5.0, parameters)
        println(flat.area)                    // 1500.0

        // On one side only: positive is the left of the line
        parameters.isSingleSided = true
        println(BufferOp.bufferOp(road, 5.0, parameters).area) // 725.0
        // end::buffer[]
        assertEquals(1573, corridor.area.roundToInt())
        assertEquals(1500.0, flat.area)
        assertEquals(725.0, BufferOp.bufferOp(road, 5.0, parameters).area)
    }

    @Test
    fun negative() {
        // tag::negative[]
        // A negative distance erodes a polygon; it can vanish or split
        val plot = reader.read("POLYGON ((0 0, 40 0, 40 10, 25 10, 25 4, 15 4, 15 10, 0 10, 0 0))")
        val setback = plot.buffer(-3.0)
        println(setback.geometryType)          // MultiPolygon: the narrow neck is gone
        println(plot.buffer(-6.0).isEmpty)     // true
        // end::negative[]
        assertEquals(true, plot.buffer(-6.0).isEmpty)
    }
}
