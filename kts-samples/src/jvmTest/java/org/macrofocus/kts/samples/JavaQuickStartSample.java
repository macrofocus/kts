package org.macrofocus.kts.samples;

// tag::java[]
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.prep.PreparedGeometry;
import org.locationtech.jts.geom.prep.PreparedGeometryFactory;
import org.locationtech.jts.index.strtree.STRtree;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.operation.union.UnaryUnionOp;

import java.util.List;
// end::java[]

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The quick start in Java: the very code that runs against JTS, imports included. */
public class JavaQuickStartSample {
    @Test
    public void quickStart() throws ParseException {
        // tag::java[]
        GeometryFactory factory = new GeometryFactory();
        WKTReader reader = new WKTReader(factory);

        Geometry a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))");
        Geometry b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))");

        System.out.println(a.intersects(b));             // true
        System.out.println(a.intersection(b));           // POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
        System.out.println(UnaryUnionOp.union(List.of(a, b)).getArea()); // 175.0

        // An index of prepared polygons, queried with a point
        STRtree index = new STRtree();
        for (Geometry g : List.of(a, b)) index.insert(g.getEnvelopeInternal(), PreparedGeometryFactory.prepare(g));
        Point p = factory.createPoint(new Coordinate(12, 12));
        long hits = index.query(p.getEnvelopeInternal()).stream()
                .filter(candidate -> ((PreparedGeometry) candidate).contains(p))
                .count();
        System.out.println(hits);                        // 1
        // end::java[]
        assertTrue(a.intersects(b));
        assertEquals("POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))", a.intersection(b).toString());
        assertEquals(175.0, UnaryUnionOp.union(List.of(a, b)).getArea(), 0.0);
        assertEquals(1, hits);
    }
}
