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

import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array

internal actual class ByteArrayDoubles actual constructor(bytes: ByteArray) {
    // a ByteArray is an Int8Array on JS
    private val view = bytes.unsafeCast<Int8Array>().let { DataView(it.buffer, it.byteOffset, it.byteLength) }

    actual fun get(position: Int, byteOrder: Int): Double =
        view.getFloat64(position, byteOrder != ByteOrderValues.BIG_ENDIAN)
}
