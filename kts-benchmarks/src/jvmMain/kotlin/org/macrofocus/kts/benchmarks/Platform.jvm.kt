@file:JvmName("Benchmarks")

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

import kotlinx.coroutines.runBlocking
import java.io.File

actual fun readText(path: String): String = File(path).readText()

actual fun platformDescription(): String = "JVM ${System.getProperty("java.version")} (${System.getProperty("java.vm.name")})"

actual fun runBenchmarkProgram(block: suspend () -> Unit) = runBlocking { block() }

fun main(args: Array<String>) = runBenchmarks(args.toList())
