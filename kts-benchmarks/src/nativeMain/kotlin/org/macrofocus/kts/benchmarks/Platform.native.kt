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

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import kotlinx.coroutines.runBlocking
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell

@OptIn(ExperimentalForeignApi::class)
actual fun readText(path: String): String {
    val file = fopen(path, "rb") ?: error("Cannot open $path")
    try {
        fseek(file, 0, SEEK_END)
        val size = ftell(file).toInt()
        fseek(file, 0, SEEK_SET)
        return memScoped {
            val buffer = allocArray<ByteVar>(size)
            val read = fread(buffer, 1u, size.toULong(), file).toInt()
            buffer.readBytes(read).decodeToString()
        }
    } finally {
        fclose(file)
    }
}

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
actual fun platformDescription(): String = "Kotlin/Native (${Platform.osFamily.name.lowercase()} ${Platform.cpuArchitecture.name.lowercase()})"

actual fun runBenchmarkProgram(block: suspend () -> Unit) = runBlocking { block() }

fun main(args: Array<String>) = runBenchmarks(args.toList())
