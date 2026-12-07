package org.macrofocus.kts.samples

// tag::groovy[]
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.operation.union.UnaryUnionOp

class GroovyQuickStart {
    static void main(String[] args) {
        def factory = new GeometryFactory()
        def reader = new WKTReader(factory)

        def a = reader.read('POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))')
        def b = reader.read('POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))')
        println a.intersection(b)                  // POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
        println UnaryUnionOp.union([a, b]).area    // 175.0 (getArea() as a property)

        // Buffers of a few points, then their union
        def points = (0..<5).collect { factory.createPoint(new Coordinate(it * 3, 0)) }
        def merged = UnaryUnionOp.union(points*.buffer(2.0))
        println merged.geometryType                // Polygon: the circles overlap
        // end::groovy[]
        assert a.intersection(b).toString() == 'POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))'
        assert UnaryUnionOp.union([a, b]).area == 175.0
        assert merged.geometryType == 'Polygon'
        // tag::groovy[]
    }
}
// end::groovy[]
