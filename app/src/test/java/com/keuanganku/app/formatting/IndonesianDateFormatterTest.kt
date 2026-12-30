package com.keuanganku.app.formatting

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class IndonesianDateFormatterTest {
    @Test
    fun formatMonthYear_indonesianMonthNames() {
        assertEquals("Januari 2026", IndonesianDateFormatter.formatMonthYear(YearMonth.of(2026, 1)))
        assertEquals("Desember 2026", IndonesianDateFormatter.formatMonthYear(YearMonth.of(2026, 12)))
    }

    @Test
    fun formatSectionDate_todayYesterdayAndOlder() {
        val today = LocalDate.of(2026, 12, 30).toEpochDay()
        assertEquals("Hari ini", IndonesianDateFormatter.formatSectionDate(today, today))
        assertEquals("Kemarin", IndonesianDateFormatter.formatSectionDate(today - 1, today))
        assertEquals(
            "27 Des 2026",
            IndonesianDateFormatter.formatSectionDate(LocalDate.of(2026, 12, 27).toEpochDay(), today)
        )
    }

    @Test
    fun monthEpochDayRange_handlesLeapYearAndYearBoundary() {
        val febLeap = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2024, 2))
        assertEquals(LocalDate.of(2024, 2, 1).toEpochDay(), febLeap.first)
        assertEquals(LocalDate.of(2024, 2, 29).toEpochDay(), febLeap.last)

        val dec = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2026, 12))
        val jan = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2027, 1))
        assertEquals(dec.last + 1, jan.first)
    }
}
