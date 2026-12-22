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

internal actual class ByteArrayDoubles actual constructor(private val bytes: ByteArray) {
    actual fun get(position: Int, byteOrder: Int): Double = Double.fromBits(
        if (byteOrder == ByteOrderValues.BIG_ENDIAN) {
            (getInt(position, position + 1, position + 2, position + 3) shl 32) or
                    getInt(position + 4, position + 5, position + 6, position + 7)
        } else { // LITTLE_ENDIAN
            (getInt(position + 7, position + 6, position + 5, position + 4) shl 32) or
                    getInt(position + 3, position + 2, position + 1, position)
        }
    )

    // the bytes as an unsigned int, the most significant first
    private fun getInt(i3: Int, i2: Int, i1: Int, i0: Int): Long =
        ((bytes[i3].toInt() and 0xff shl 24)
                or (bytes[i2].toInt() and 0xff shl 16)
                or (bytes[i1].toInt() and 0xff shl 8)
                or (bytes[i0].toInt() and 0xff)).toLong() and 0xffffffffL
}
