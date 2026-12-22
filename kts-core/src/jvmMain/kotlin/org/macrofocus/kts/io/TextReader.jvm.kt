/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.io
internal actual fun createStringReader(str: String): StringReader = UnlockedStringReader(str)

internal actual fun getTextCursor(reader: Reader): TextCursor? = (reader as? UnlockedStringReader)?.cursor

/**
 * A java.io.StringReader whose [read] of one character takes no lock. Everything else is left to java.io.StringReader:
 * the first call of another function brings it to the position reached and hands over to it for good.
 */
private class UnlockedStringReader(private val str: String) : java.io.StringReader(str) {
    // its position is -1 once java.io.StringReader has taken over
    val cursor = TextCursor(str)

    override fun read(): Int {
        val index = cursor.position
        if (index < 0) return super.read()
        if (index >= str.length) return -1
        cursor.position = index + 1
        return str[index].code
    }

    private fun handOver() {
        val index = cursor.position
        if (index < 0) return
        super.skip(index.toLong())
        cursor.position = -1
    }

    override fun read(cbuf: CharArray, off: Int, len: Int): Int {
        handOver()
        return super.read(cbuf, off, len)
    }

    override fun skip(n: Long): Long {
        handOver()
        return super.skip(n)
    }

    override fun ready(): Boolean {
        handOver()
        return super.ready()
    }

    override fun mark(readAheadLimit: Int) {
        handOver()
        super.mark(readAheadLimit)
    }

    override fun reset() {
        handOver()
        super.reset()
    }

    override fun close() {
        handOver()
        super.close()
    }
}
