/*
 * Copyright (c) 2019 Martin Davis.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.index.hprtree

import org.macrofocus.kts.geom.Envelope

/**
 * @author Luc Girardin (Kotlin port)
 */
class Item(val envelope: Envelope, val item: Any) {

    override fun toString(): String {
        return "Item: $envelope"
    }
}