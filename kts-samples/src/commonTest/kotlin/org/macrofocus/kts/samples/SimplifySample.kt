package org.macrofocus.kts.samples

import org.locationtech.jts.densify.Densifier
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.simplify.DouglasPeuckerSimplifier
import org.locationtech.jts.simplify.TopologyPreservingSimplifier
import org.locationtech.jts.simplify.VWSimplifier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimplifySample {
    private val reader = WKTReader()

    @Test
    fun simplify() {
        // tag::simplify[]
        // A wiggly coastline of 201 vertices
        val coast = reader.read(
            "LINESTRING (" + (0..200).joinToString { i -> "$i ${sin(i * PI / 10) + i * 0.1}" } + ")"
        )
        println(coast.numPoints)                                              // 201

        // Douglas-Peucker: keeps the vertices farther than the tolerance from the simplified line
        println(DouglasPeuckerSimplifier.simplify(coast, 0.5)!!.numPoints)    // 22
        // Topology-preserving: never makes rings cross or holes leave their shell
        println(TopologyPreservingSimplifier.simplify(coast, 0.5)!!.numPoints) // 22
        // Visvalingam-Whyatt: removes the vertices whose triangle has the smallest area
        println(VWSimplifier.simplify(coast, 0.5)!!.numPoints)                // 62
        // end::simplify[]
        assertTrue(DouglasPeuckerSimplifier.simplify(coast, 0.5)!!.numPoints < 201)
    }

    @Test
    fun densify() {
        // tag::densify[]
        // The opposite: add vertices so that no segment is longer than 1, e.g. before reprojecting
        val edge = reader.read("LINESTRING (0 0, 10 0)")
        println(Densifier.densify(edge, 1.0).numPoints)   // 11
        // end::densify[]
        assertEquals(11, Densifier.densify(edge, 1.0).numPoints)
    }
}
