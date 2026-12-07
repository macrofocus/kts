package org.macrofocus.kts.samples

// tag::canvas[]
import kotlinx.browser.document
import org.locationtech.jts.geom.Geometry
import org.macrofocus.kts.PathSink
import org.macrofocus.kts.ScaleTranslate
import org.macrofocus.kts.emitPath
import org.macrofocus.kts.wkt
import org.w3c.dom.CanvasFillRule
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.EVENODD
import org.w3c.dom.HTMLCanvasElement

/** Draws geometries on an HTML canvas: KTS compiled to JavaScript, no server round trip. */
fun drawOnCanvas(canvasId: String) {
    val canvas = document.getElementById(canvasId) as HTMLCanvasElement
    val context = canvas.getContext("2d") as CanvasRenderingContext2D

    val a = wkt("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
    val b = wkt("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")
    val shapes: List<Pair<Geometry, String>> = listOf(
        a.union(b) to "#dbeafe",
        a.intersection(b) to "#2563eb",
        b.buffer(1.0).difference(b) to "#f59e0b",
    )

    // 20 pixels per unit, y up
    val toCanvas = ScaleTranslate(20.0, -20.0, 20.0, canvas.height - 20.0)
    for ((shape, colour) in shapes) {
        context.beginPath()
        shape.emitPath(object : PathSink {
            override fun moveTo(x: Double, y: Double) = context.moveTo(x, y)
            override fun lineTo(x: Double, y: Double) = context.lineTo(x, y)
            override fun close() = context.closePath()
        }, toCanvas)
        context.fillStyle = colour
        context.fill(CanvasFillRule.EVENODD)
    }
}
// end::canvas[]
