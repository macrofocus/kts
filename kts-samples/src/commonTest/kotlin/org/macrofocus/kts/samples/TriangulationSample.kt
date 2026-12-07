package org.macrofocus.kts.samples

import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.triangulate.DelaunayTriangulationBuilder
import org.locationtech.jts.triangulate.VoronoiDiagramBuilder
import org.locationtech.jts.triangulate.polygon.PolygonTriangulator
import kotlin.test.Test
import kotlin.test.assertEquals

class TriangulationSample {
    private val reader = WKTReader()
    private val factory = GeometryFactory()

    @Test
    fun delaunayAndVoronoi() {
        // tag::delaunay[]
        val sites = reader.read("MULTIPOINT ((0 0), (10 0), (10 10), (0 10), (5 4))")

        val delaunay = DelaunayTriangulationBuilder().apply { setSites(sites) }
        println(delaunay.getTriangles(factory).numGeometries)   // 4

        val voronoi = VoronoiDiagramBuilder().apply { setSites(sites) }
        println(voronoi.getDiagram(factory).numGeometries)      // 5: one cell per site
        // end::delaunay[]
        assertEquals(4, delaunay.getTriangles(factory).numGeometries)
        assertEquals(5, voronoi.getDiagram(factory).numGeometries)
    }

    @Test
    fun polygon() {
        // tag::polygon-triangulation[]
        // Triangles that cover a polygon exactly, e.g. to draw it on the GPU
        val polygon = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0), (4 4, 6 4, 6 6, 4 6, 4 4))")
        val triangles = PolygonTriangulator.triangulate(polygon)
        println(triangles.numGeometries)   // 8
        println(triangles.area)            // 96.0
        // end::polygon-triangulation[]
        assertEquals(96.0, triangles.area, 1e-9)
    }
}
