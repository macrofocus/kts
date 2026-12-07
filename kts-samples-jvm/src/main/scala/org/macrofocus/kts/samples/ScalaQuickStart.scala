package org.macrofocus.kts.samples

// tag::scala[]
import org.locationtech.jts.geom.{Coordinate, Geometry, GeometryFactory}
import org.locationtech.jts.index.strtree.STRtree
import org.locationtech.jts.io.WKTReader

import scala.jdk.CollectionConverters.*

@main def ScalaQuickStart(): Unit =
  val factory = GeometryFactory()
  val reader = WKTReader(factory)

  val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
  val b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")
  val overlap = a.intersection(b)
  println(overlap)                    // POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
  println(a.union(b).getArea)         // 175.0

  // An index, queried with Scala collections
  val tree = STRtree()
  Seq(a, b).foreach(g => tree.insert(g.getEnvelopeInternal, g))
  val point = factory.createPoint(Coordinate(12, 12))
  val hits = tree.query(point.getEnvelopeInternal).asScala.collect { case g: Geometry if g.contains(point) => g }
  println(hits.size)                  // 1
  // end::scala[]

  assert(overlap.toString == "POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))")
  assert(a.union(b).getArea == 175.0)
  assert(hits.size == 1)
