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

/**
 * `<data dir> <implementation> <mode> <rounds>`: mode `core` runs the operations written against the API of JTS only,
 * `all` also those of kts-kotlin. Prints one JSON object per operation.
 */
fun runBenchmarks(args: List<String>) {
    val dataDir = args.getOrElse(0) { "data" }
    val implementation = args.getOrElse(1) { "KTS" }
    val mode = args.getOrElse(2) { "all" }
    val rounds = args.getOrElse(3) { "5" }.toInt()
    val data = Data(dataDir)
    val harness = Harness(implementation, rounds)
    runBenchmarkProgram {
        coreBenchmarks(harness, data)
        if (mode == "all") kotlinBenchmarks(harness, data)
    }
}
