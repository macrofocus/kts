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
/**
 * Parses an ordinate: exactly [String.toDouble], with a faster way for the plain decimal numbers of Well-known Text
 * where the platform benefits from it (see [parseDecimal]).
 *
 * @throws NumberFormatException if the string is not a number
 */
internal expect fun parseOrdinate(str: String): Double

/** The powers of ten up to 10^17, which are exact as a Long and as a Double. */
private val POWERS_OF_TEN = LongArray(18).also { powers ->
    powers[0] = 1L
    for (i in 1 until powers.size) powers[i] = powers[i - 1] * 10
}

/**
 * Parses a decimal number of up to 18 digits without an exponent, to the same double as [String.toDouble]: the nearest
 * one, which it computes with a division and then checks with exact integer arithmetic, instead of with big integers.
 *
 * @return the number, or NaN for what is left to [String.toDouble]: any other notation, more digits, zero, and the rare
 * numbers halfway between two doubles or next to a power of two, where the distance of the doubles changes
 */
internal fun parseDecimal(str: String): Double {
    val length = str.length
    val isNegative = length > 0 && str[0] == '-'
    val start = if (isNegative) 1 else 0
    // 18 digits and a decimal point
    if (length - start > 19) return Double.NaN
    var digits = 0L
    var point = -1
    for (i in start until length) {
        val ch = str[i]
        if (ch in '0'..'9') {
            digits = digits * 10 + (ch - '0')
        } else if (ch == '.' && point < 0 && i > start && i < length - 1) {
            point = i
        } else return Double.NaN
    }
    if (digits == 0L || point < 0 && length - start > 18) return Double.NaN
    val power = POWERS_OF_TEN[if (point < 0) 0 else length - 1 - point]
    var value = digits.toDouble() / power.toDouble()
    // Up to 2^53 the digits are an exact double too: the division, the only rounding, gives the nearest double.
    // Otherwise value may be up to two units in the last place away from it.
    if (digits > 1L shl 53) {
        // value = mantissa / 2^shift
        val bits = value.toRawBits()
        val shift = 1075 - (bits ushr 52).toInt()
        if (shift < 0) return Double.NaN
        val mantissa = (bits and ((1L shl 52) - 1)) or (1L shl 52)
        var nearest = mantissa
        // Twice the difference to the decimal number, in units of 1 / (2^shift * power), where the unit in the last place
        // of value is 2 * power. The two products overflow, but not their difference of less than 2^62: it is exact
        var error = ((digits shl shift) - mantissa * power) shl 1
        while (error > power) {
            nearest++
            error -= 2 * power
        }
        while (error < -power) {
            nearest--
            error += 2 * power
        }
        if (error == power || error == -power || nearest <= 1L shl 52 || nearest >= 1L shl 53) return Double.NaN
        value = Double.fromBits(bits + (nearest - mantissa))
    }
    return if (isNegative) -value else value
}
