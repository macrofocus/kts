/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.benchmarks

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.promise

private val fs: dynamic = js("process.getBuiltinModule('fs')")

actual fun readText(path: String): String = fs.readFileSync(path, "utf8") as String

actual fun platformDescription(): String = "Node ${js("process.versions.node") as String} (Kotlin/JS)"

@OptIn(DelicateCoroutinesApi::class)
actual fun runBenchmarkProgram(block: suspend () -> Unit) {
    GlobalScope.promise { block() }
}

fun main() {
    val argv = js("process.argv.slice(2)") as Array<String>
    runBenchmarks(argv.toList())
}
