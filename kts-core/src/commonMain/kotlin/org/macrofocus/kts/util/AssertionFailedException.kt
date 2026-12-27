/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.util

/**
 * Thrown when the application is in an inconsistent state. Indicates a problem
 * with the code.
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
class AssertionFailedException : RuntimeException {
    /**
     * Creates an `AssertionFailedException`.
     */
    constructor() : super()

    /**
     * Creates a `AssertionFailedException` with the given detail
     * message.
     *
     * @param  message  a description of the assertion
     */
    constructor(message: String?) : super(message)

    companion object {
        private const val serialVersionUID = -7262170216923942490L // JTS'
    }
}