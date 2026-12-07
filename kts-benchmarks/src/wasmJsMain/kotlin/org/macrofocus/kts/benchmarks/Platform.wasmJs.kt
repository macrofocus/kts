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
import kotlinx.coroutines.launch

@JsFun("(path) => process.getBuiltinModule('fs').readFileSync(path, 'utf8')")
private external fun readFileSync(path: String): String

@JsFun("() => process.versions.node")
private external fun nodeVersion(): String

@JsFun("() => process.argv.slice(2).join('\\u0000')")
private external fun arguments(): String

actual fun readText(path: String): String = readFileSync(path)

actual fun platformDescription(): String = "Node ${nodeVersion()} (Kotlin/Wasm)"

@OptIn(DelicateCoroutinesApi::class)
actual fun runBenchmarkProgram(block: suspend () -> Unit) {
    GlobalScope.launch { block() }
}

fun main() {
    runBenchmarks(arguments().split('\u0000').filter { it.isNotEmpty() })
}
