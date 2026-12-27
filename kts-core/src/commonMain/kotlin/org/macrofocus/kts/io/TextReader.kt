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
 * Creates the [StringReader] of [WKTReader.read] from a string, which is read one character at a time: on the JVM one
 * that does not take the lock of java.io.StringReader for each of them.
 */
internal expect fun createStringReader(str: String): StringReader

/**
 * A string that is being read, with which [StreamTokenizer] takes a word at once instead of one character at a time.
 *
 * @author Luc Girardin
 */
internal class TextCursor(val text: String) {
    /** The index of the next character to read, the length of the text at its end */
    var position = 0
}

/**
 * Gets the cursor of a reader of a string, which follows and moves its position, or null for another reader.
 */
internal expect fun getTextCursor(reader: Reader): TextCursor?
