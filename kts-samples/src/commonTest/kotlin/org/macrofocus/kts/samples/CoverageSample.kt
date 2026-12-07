package org.macrofocus.kts.samples

import org.locationtech.jts.coverage.CoverageSimplifier
import org.locationtech.jts.coverage.CoverageUnion
import org.locationtech.jts.coverage.CoverageValidator
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.io.WKTReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoverageSample {
    @Test
    fun coverage() {
        // tag::coverage[]
        // A coverage: polygons that share their edges exactly, with no gap and no overlap (cantons, parcels)
        val reader = WKTReader()
        val cantons: Array<Geometry> = arrayOf(
            reader.read("POLYGON ((0 0, 5 0.1, 10 0, 10 10, 5 9.9, 0 10, 0 0))"),
            reader.read("POLYGON ((10 0, 15 0.2, 20 0, 20 10, 15 10.1, 10 10, 10 0))"),
        )
        // Null for each valid polygon, else the lines where it breaks the coverage
        println(CoverageValidator.isValid(cantons))      // true

        // Simplified together: the shared edges stay shared
        val simplified = CoverageSimplifier.simplify(cantons, 1.0)
        println(simplified.map { it!!.numPoints })      // [5, 5]

        // Dissolved, much faster than a general union as the edges match
        println(CoverageUnion.union(cantons)!!.area)
        // end::coverage[]
        assertTrue(CoverageValidator.isValid(cantons))
        assertEquals(listOf(5, 5), simplified.map { it!!.numPoints })
    }
}
