package org.macrofocus.kts.samples

import org.locationtech.jts.geom.util.AffineTransformation
import org.locationtech.jts.io.WKTReader
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

class TransformSample {
    @Test
    fun affine() {
        // tag::affine[]
        val square = WKTReader().read("POLYGON ((0 0, 1 0, 1 1, 0 1, 0 0))")
        // Scale by 10, rotate by 90° about the origin, then translate: applied in that order
        val transform = AffineTransformation()
            .scale(10.0, 10.0)
            .rotate(PI / 2)
            .translate(100.0, 0.0)
        val moved = transform.transform(square)
        println(moved)   // POLYGON ((100 0, 100 10, 90 10, 90 0.0000000000000006, 100 0)):
                         // cos(π/2) is not exactly 0 in floating point
        // end::affine[]
        assertEquals(100.0, moved.area, 1e-9)
    }
}
