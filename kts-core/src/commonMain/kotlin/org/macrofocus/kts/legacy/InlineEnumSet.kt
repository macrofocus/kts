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
@file:Suppress("NOTHING_TO_INLINE")
@file:JvmName("InlineEnumSets")
package org.macrofocus.kts.legacy

import kotlin.jvm.JvmField
import kotlin.jvm.JvmInline
import kotlin.jvm.JvmName
import kotlin.jvm.JvmSynthetic

/**
 * Immutable inline EnumSet implementation. https://github.com/Miha-x64/Kotlin-MPP_Collection_utils
 */
@Suppress("NON_PUBLIC_PRIMARY_CONSTRUCTOR_OF_INLINE_CLASS")
@JvmInline
value class InlineEnumSet<E : Enum<E>>
@PublishedApi internal constructor(
    @PublishedApi @JvmSynthetic @JvmField internal val set: Long
)

// factories

inline fun <E : Enum<E>> inlineEnumSetNoneOf(): InlineEnumSet<E> =
    InlineEnumSet(0)

inline fun <reified E : Enum<E>> inlineEnumSetAllOf(): InlineEnumSet<E> =
    InlineEnumSet(-1L ushr (64 - enumValues<E>().size))

inline fun <reified E : Enum<E>> inlineEnumSetOf(vararg values : E): InlineEnumSet<E> {
    var set : InlineEnumSet<E>? = null
    for (value in values) {
        if(set == null) {
            set = value.asInlineEnumSet()
        } else {
            set = set.plus(value)
        }
    }
    if(set != null) {
        return set
    } else {
        return inlineEnumSetNoneOf()
    }
}


inline fun <E : Enum<E>> E.asInlineEnumSet(): InlineEnumSet<E> =
    InlineEnumSet(1L shl this.ord)

inline operator fun <E : Enum<E>> E.plus(other: E): InlineEnumSet<E> =
    InlineEnumSet((1L shl this.ord) or (1L shl other.ord))

inline operator fun <E : Enum<E>> InlineEnumSet<E>.plus(other: E): InlineEnumSet<E> =
    InlineEnumSet(this.set or (1L shl other.ord))

inline operator fun <E : Enum<E>> E.plus(other: InlineEnumSet<E>): InlineEnumSet<E> =
    InlineEnumSet((1L shl this.ord) or other.set)

inline operator fun <E : Enum<E>> InlineEnumSet<E>.plus(other: InlineEnumSet<E>): InlineEnumSet<E> =
    InlineEnumSet(this.set or other.set)

inline infix fun <E : Enum<E>> InlineEnumSet<E>.intersect(other: InlineEnumSet<E>): InlineEnumSet<E> =
    InlineEnumSet(this.set and other.set)

inline infix fun <E : Enum<E>> InlineEnumSet<E>.subtract(other: InlineEnumSet<E>): InlineEnumSet<E> =
    InlineEnumSet(this.set and other.set.inv())

inline infix fun <E : Enum<E>> InlineEnumSet<E>.union(other: InlineEnumSet<E>): InlineEnumSet<E> =
    InlineEnumSet(this.set or other.set)

// query

inline val <E : Enum<E>> InlineEnumSet<E>.size: Int
    get() = set.bitCount

inline val <E : Enum<E>> InlineEnumSet<E>.isEmpty: Boolean
    get() = set == 0L

inline operator fun <E : Enum<E>> InlineEnumSet<E>.contains(element: E): Boolean =
    (set and (1L shl element.ord)) != 0L

inline fun <E : Enum<E>> InlineEnumSet<E>.containsAll(elements: InlineEnumSet<E>): Boolean =
    (set and elements.set) == elements.set

inline fun <reified E : Enum<E>> InlineEnumSet<E>.forEach(block: (E) -> Unit) {
    if (size != 0) {
        val values = enumValues<E>()
        var ord = 0
        var mask = set
        while (mask != 0L) {
            if ((mask and 1L) == 1L) {
                block(values[ord])
            }
            mask = mask ushr 1
            ord++
        }
    }
}
inline fun <reified E : Enum<E>> InlineEnumSet<E>.forEachIndexed(block: (Int, E) -> Unit) {
    if (size != 0) {
        val values = enumValues<E>()
        var idx = 0
        var ord = 0
        var mask = set
        while (mask != 0L) {
            if ((mask and 1L) == 1L) {
                block(idx++, values[ord])
            }
            mask = mask ushr 1
            ord++
        }
    }
}

inline infix fun <E : Enum<E>> InlineEnumSet<E>.eq(other: InlineEnumSet<E>): Boolean =
    set == other.set

@PublishedApi internal val Enum<*>.ord: Int
    get() = ordinal.also { require(it < 64) { "enum type ${this::class} must have no more than 64 constants" } }

@PublishedApi internal expect val Long.bitCount: Int
