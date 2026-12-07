package org.macrofocus.kts.samples

import org.macrofocus.kts.PathSink
import org.macrofocus.kts.ScaleTranslate
import org.macrofocus.kts.emitPath
import org.macrofocus.kts.toPackedPath
import org.macrofocus.kts.wkt
import kotlin.test.Test
import kotlin.test.assertEquals

class PathsSample {
    @Test
    fun paths() {
        // tag::paths[]
        // Any drawing API is a PathSink: an SVG path here, a Compose/Skia Path, a canvas, a PDF
        class SvgPath : PathSink {
            val d = StringBuilder()
            override fun moveTo(x: Double, y: Double) { d.append("M$x $y") }
            override fun lineTo(x: Double, y: Double) { d.append("L$x $y") }
            override fun close() { d.append("Z") }
        }
        val shape = wkt("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
        // World to screen: scale by 2, flip y, translate; vertices closer than 1 pixel are skipped
        val toScreen = ScaleTranslate(2.0, -2.0, 0.0, 20.0)
        val svg = SvgPath()
        shape.emitPath(svg, toScreen, tolerance = 1.0)
        println(svg.d)            // M0.0 20.0L20.0 20.0L20.0 0.0L0.0 0.0Z

        // Recorded once in a compact form, replayed at every frame
        val recorded = shape.toPackedPath(toScreen)
        println(recorded.commandCount)   // 5
        // end::paths[]
        // Kotlin/JS writes 20.0 as 20
        assertEquals("M0 20L20 20L20 0L0 0Z", svg.d.toString().replace(".0", ""))
    }
}
