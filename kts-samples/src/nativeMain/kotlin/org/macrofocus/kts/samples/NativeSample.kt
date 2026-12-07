package org.macrofocus.kts.samples

// tag::native[]
import org.locationtech.jts.io.WKTReader
import org.locationtech.jts.io.WKTWriter

/**
 * A command-line tool compiled to a native executable (macOS, Linux, Windows): buffers the WKT it is given.
 * `kts-buffer "LINESTRING (0 0, 10 0)" 2`
 */
fun bufferCommand(args: Array<String>): String {
    require(args.size == 2) { "Usage: kts-buffer <WKT> <distance>" }
    val geometry = WKTReader().read(args[0])
    return WKTWriter().write(geometry.buffer(args[1].toDouble()))
}
// end::native[]
