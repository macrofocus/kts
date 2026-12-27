/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.benchmarks

import kotlin.time.TimeSource

/** Reads a whole text file (UTF-8). */
expect fun readText(path: String): String

/** The platform as printed in the results, e.g. "JVM 25.0.5" or "Node 24.16.0". */
expect fun platformDescription(): String

/** Runs [block], which may suspend, to completion (runBlocking where there is one, a promise on JS and Wasm). */
expect fun runBenchmarkProgram(block: suspend () -> Unit)

/**
 * One measured operation: the median of [Harness.rounds] runs after one warm-up run.
 *
 * @author Luc Girardin
 */
class Result(val implementation: String, val operation: String, val millis: Double, val runs: List<Double>, val check: String)

class Harness(val implementation: String, val rounds: Int) {
    val results = ArrayList<Result>()

    /** Times [block], whose result is a checksum printed with the time so that the work cannot be optimised away. */
    fun measure(operation: String, block: () -> Any?) {
        val warmUp = block().toString()
        val runs = ArrayList<Double>()
        var check = warmUp
        repeat(rounds) {
            val mark = TimeSource.Monotonic.markNow()
            check = block().toString()
            runs += mark.elapsedNow().inWholeNanoseconds / 1e6
        }
        record(operation, runs, check)
    }

    suspend fun measureSuspending(operation: String, block: suspend () -> Any?) {
        block()
        val runs = ArrayList<Double>()
        var check = ""
        repeat(rounds) {
            val mark = TimeSource.Monotonic.markNow()
            check = block().toString()
            runs += mark.elapsedNow().inWholeNanoseconds / 1e6
        }
        record(operation, runs, check)
    }

    private fun record(operation: String, runs: List<Double>, check: String) {
        val sorted = runs.sorted()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2
        val result = Result(implementation, operation, median, runs, check)
        results += result
        // One JSON object per line, collected by scripts/run-all.sh into results/*.jsonl
        println(
            "{\"implementation\":\"${implementation}\",\"platform\":\"${platformDescription()}\",\"operation\":\"$operation\"," +
                "\"ms\":${round1(median)},\"runs\":[${runs.joinToString(",") { round1(it).toString() }}],\"check\":\"$check\"}"
        )
    }

    private fun round1(value: Double) = kotlin.math.round(value * 10) / 10
}
