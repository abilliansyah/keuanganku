package com.keuanganku.app.formatting

import kotlin.math.abs

object RupiahFormatter {
    const val MAX_INPUT_DIGITS = 15

    fun formatRupiah(amount: Long): String {
        val formattedAbs = formatUnsignedLong(abs(amount))
        return if (amount < 0L) "-Rp $formattedAbs" else "Rp $formattedAbs"
    }

    fun formatSignedRupiah(amount: Long, isIncome: Boolean): String {
        val formattedAbs = formatUnsignedLong(abs(amount))
        val prefix = if (isIncome) "+" else "-"
        return "${prefix}Rp $formattedAbs"
    }

    fun sanitizeDigits(raw: String): String {
        val onlyDigits = raw.filter { it.isDigit() }
        val trimmedLeadingZeros = onlyDigits.trimStart('0')
        return if (trimmedLeadingZeros.length > MAX_INPUT_DIGITS) {
            trimmedLeadingZeros.take(MAX_INPUT_DIGITS)
        } else {
            trimmedLeadingZeros
        }
    }

    fun formatDigitsWithDots(digits: String): String {
        if (digits.isEmpty()) return ""
        val clean = digits.filter { it.isDigit() }
        if (clean.isEmpty()) return ""
        val result = StringBuilder(clean.length + clean.length / 3)
        val firstGroup = clean.length % 3
        for (i in clean.indices) {
            if (i > 0 && (i - firstGroup) % 3 == 0) {
                result.append('.')
            }
            result.append(clean[i])
        }
        return result.toString()
    }

    fun parseDigitsToAmount(raw: String): Long {
        val sanitized = sanitizeDigits(raw)
        if (sanitized.isEmpty()) return 0L
        return sanitized.toLongOrNull() ?: 0L
    }

    private fun formatUnsignedLong(value: Long): String {
        return formatDigitsWithDots(value.toString())
    }
}
