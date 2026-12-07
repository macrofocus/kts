package org.macrofocus.kts.samples

import org.locationtech.jts.geom.util.GeometryFixer
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.valid.IsValidOp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValiditySample {
    @Test
    fun validity() {
        // tag::validity[]
        // A "bow tie": its shell crosses itself, which the Simple Features specification forbids
        val bowTie = WKTReader().read("POLYGON ((0 0, 10 10, 10 0, 0 10, 0 0))")
        println(bowTie.isValid)                 // false

        val error = IsValidOp(bowTie).validationError!!
        println(error.message)                  // Self-intersection
        println(error.coordinate)               // (5.0, 5.0, NaN)

        // GeometryFixer repairs it, keeping all of its area: two triangles
        val fixed = GeometryFixer.fix(bowTie)
        println(fixed)                          // MULTIPOLYGON (((5 5, 10 10, 10 0, 5 5)), ((0 0, 0 10, 5 5, 0 0)))
        println(fixed.isValid)                  // true
        // end::validity[]
        assertEquals(false, bowTie.isValid)
        assertEquals("Self-intersection", error.message)
        assertTrue(fixed.isValid)
        assertEquals(50.0, fixed.area)
    }
}
