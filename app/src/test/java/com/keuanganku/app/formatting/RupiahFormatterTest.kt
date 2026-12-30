package com.keuanganku.app.formatting

import org.junit.Assert.assertEquals
import org.junit.Test

class RupiahFormatterTest {
    @Test
    fun formatRupiah_positiveZeroAndNegative() {
        assertEquals("Rp 0", RupiahFormatter.formatRupiah(0L))
        assertEquals("Rp 35.000", RupiahFormatter.formatRupiah(35_000L))
        assertEquals("Rp 3.450.000", RupiahFormatter.formatRupiah(3_450_000L))
        assertEquals("-Rp 150.000", RupiahFormatter.formatRupiah(-150_000L))
    }

    @Test
    fun formatSignedRupiah_incomeAndExpense() {
        assertEquals("+Rp 5.000.000", RupiahFormatter.formatSignedRupiah(5_000_000L, isIncome = true))
        assertEquals("-Rp 35.000", RupiahFormatter.formatSignedRupiah(35_000L, isIncome = false))
    }

    @Test
    fun sanitizeAndParse_handlesPastedFormattingZerosAndOverflow() {
        assertEquals("15000000", RupiahFormatter.sanitizeDigits("Rp 15.000.000"))
        assertEquals("", RupiahFormatter.sanitizeDigits("0000"))
        assertEquals(15, RupiahFormatter.sanitizeDigits("9".repeat(30)).length)
        assertEquals(0L, RupiahFormatter.parseDigitsToAmount("abc"))
        assertEquals(0L, RupiahFormatter.parseDigitsToAmount("0000"))
        assertEquals(999_999_999_999_999L, RupiahFormatter.parseDigitsToAmount("9".repeat(30)))
        assertEquals("3.450.000", RupiahFormatter.formatDigitsWithDots("3450000"))
        assertEquals("", RupiahFormatter.formatDigitsWithDots(""))
    }
}
