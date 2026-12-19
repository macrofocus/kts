/*
 * Copyright (c) 2022 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * Some of the code has been derived from Kotlin-MPP_Collection_utils
 * (https://github.com/Miha-x64/Kotlin-MPP_Collection_utils), which came with the following license:
 *
 * Copyright Miha-x64.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.macrofocus.kts.legacy

@PublishedApi
internal actual val Long.bitCount: Int
    get() {
        var i = this
        i = i - (i ushr 1 and 0x5555555555555555L)
        i = (i and 0x3333333333333333L) + (i ushr 2 and 0x3333333333333333L)
        i = i + (i ushr 4) and 0x0f0f0f0f0f0f0f0fL
        i = i + (i ushr 8)
        i = i + (i ushr 16)
        i = i + (i ushr 32)
        return i.toInt() and 0x7f
    }