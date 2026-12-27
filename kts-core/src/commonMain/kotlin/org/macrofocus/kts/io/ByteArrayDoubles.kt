/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.io

/**
 * Reads the doubles of a byte array where they are, as [ByteOrderValues.getDouble] reads one from a buffer of 8 bytes.
 * One for each platform, since on JS the arithmetic on Long that puts the 8 bytes together allocates an object
 * for each operation.
 *
 * @author Luc Girardin
 */
internal expect class ByteArrayDoubles(bytes: ByteArray) {
    /**
     * @param position the index of the first of the 8 bytes, which must all be in the array
     * @param byteOrder the byte order code of [ByteOrderValues]
     */
    fun get(position: Int, byteOrder: Int): Double
}
