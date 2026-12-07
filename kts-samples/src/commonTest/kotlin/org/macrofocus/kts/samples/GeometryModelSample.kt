package org.macrofocus.kts.samples

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.CoordinateXYZM
import org.locationtech.jts.geom.Envelope
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.LineString
import org.locationtech.jts.geom.Point
import org.locationtech.jts.geom.Polygon
import org.locationtech.jts.geom.PrecisionModel
import org.locationtech.jts.geom.impl.PackedCoordinateSequenceFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeometryModelSample {
    @Test
    fun factory() {
        // tag::factory[]
        // A floating precision model and SRID 4326 (WGS 84 longitude/latitude)
        val factory = GeometryFactory(PrecisionModel(), 4326)

        val point: Point = factory.createPoint(Coordinate(8.54, 47.37))
        val line: LineString = factory.createLineString(
            arrayOf(Coordinate(0.0, 0.0), Coordinate(10.0, 0.0), Coordinate(10.0, 10.0))
        )
        // A polygon is a shell and zero or more holes, each a closed ring
        val shell = factory.createLinearRing(
            arrayOf(Coordinate(0.0, 0.0), Coordinate(10.0, 0.0), Coordinate(10.0, 10.0), Coordinate(0.0, 10.0), Coordinate(0.0, 0.0))
        )
        val hole = factory.createLinearRing(
            arrayOf(Coordinate(2.0, 2.0), Coordinate(4.0, 2.0), Coordinate(4.0, 4.0), Coordinate(2.0, 4.0), Coordinate(2.0, 2.0))
        )
        val polygon: Polygon = factory.createPolygon(shell, arrayOf(hole))

        println(polygon.area)            // 96.0
        println(polygon.getNumInteriorRing()) // 1
        println(line.length)             // 20.0
        println(point.SRID)              // 4326
        // end::factory[]
        assertEquals(96.0, polygon.area)
        assertEquals(1, polygon.getNumInteriorRing())
        assertEquals(20.0, line.length)
        assertEquals(4326, point.SRID)
    }

    @Test
    fun collections() {
        val factory = GeometryFactory()
        // tag::collections[]
        val points = factory.createMultiPointFromCoords(arrayOf(Coordinate(0.0, 0.0), Coordinate(1.0, 1.0)))
        val squares = factory.createMultiPolygon(
            arrayOf(
                factory.toGeometry(Envelope(0.0, 1.0, 0.0, 1.0)) as Polygon,
                factory.toGeometry(Envelope(2.0, 3.0, 0.0, 1.0)) as Polygon,
            )
        )
        println(squares.numGeometries)                 // 2
        println(squares.getGeometryN(1).envelopeInternal) // Env[2.0 : 3.0, 0.0 : 1.0]
        println(points.geometryType)                   // MultiPoint
        // end::collections[]
        assertEquals(2, squares.numGeometries)
        assertEquals(Envelope(2.0, 3.0, 0.0, 1.0), squares.getGeometryN(1).envelopeInternal)
        assertEquals("MultiPoint", points.geometryType)
    }

    @Test
    fun precision() {
        // tag::precision[]
        // A fixed precision model with a scale of 100: coordinates are rounded to 0.01
        val fixed = PrecisionModel(100.0)
        val c = Coordinate(1.23456, 7.891)
        fixed.makePrecise(c)
        println(c)                       // (1.23, 7.89, NaN)
        // end::precision[]
        assertEquals(1.23, c.x)
        assertEquals(7.89, c.y)
    }

    @Test
    fun coordinates() {
        // tag::coordinates[]
        // Z and M values: a coordinate sequence with 4 dimensions, of which 1 is a measure
        val sequences = PackedCoordinateSequenceFactory.DOUBLE_FACTORY
        val factory = GeometryFactory(PrecisionModel(), 0, sequences)
        val track = factory.createLineString(
            arrayOf<Coordinate>(CoordinateXYZM(0.0, 0.0, 410.0, 0.0), CoordinateXYZM(3.0, 4.0, 430.0, 60.0))
        )
        val sequence = track.coordinateSequence!!
        println(sequence.dimension)       // 4
        println(sequence.getZ(1))         // 430.0
        println(sequence.getM(1))         // 60.0
        println(track.length)             // 5.0 (in the plane: Z is not used by measures)
        // end::coordinates[]
        assertEquals(4, sequence.dimension)
        assertEquals(430.0, sequence.getZ(1))
        assertEquals(60.0, sequence.getM(1))
        assertEquals(5.0, track.length)
    }

    @Test
    fun envelopes() {
        // tag::envelope[]
        val envelope = Envelope(0.0, 10.0, 0.0, 5.0)    // minX, maxX, minY, maxY
        envelope.expandToInclude(Coordinate(12.0, -1.0))
        println(envelope)                                // Env[0.0 : 12.0, -1.0 : 5.0]
        println(envelope.intersects(Envelope(11.0, 20.0, 4.0, 8.0))) // true
        // end::envelope[]
        assertEquals(Envelope(0.0, 12.0, -1.0, 5.0), envelope)
        assertTrue(envelope.intersects(Envelope(11.0, 20.0, 4.0, 8.0)))
    }

    @Test
    fun userData() {
        val factory = GeometryFactory()
        // tag::user-data[]
        val parcel = factory.toGeometry(Envelope(0.0, 1.0, 0.0, 1.0))
        parcel.setUserData(mapOf("id" to 42, "owner" to "Canton of Zurich"))
        // Copies keep the user data; the results of operations do not
        println((parcel.copy().getUserData() as Map<*, *>)["id"]) // 42
        // end::user-data[]
        assertEquals(42, (parcel.copy().getUserData() as Map<*, *>)["id"])
    }
}
