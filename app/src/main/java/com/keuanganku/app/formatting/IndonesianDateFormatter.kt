package com.keuanganku.app.formatting

import java.time.LocalDate
import java.time.YearMonth

object IndonesianDateFormatter {
    private val FULL_MONTHS = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val SHORT_MONTHS = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    fun formatMonthYear(yearMonth: YearMonth): String {
        val monthName = FULL_MONTHS[yearMonth.monthValue - 1]
        return "$monthName ${yearMonth.year}"
    }

    fun formatSectionDate(epochDay: Long, todayEpochDay: Long): String {
        return when (epochDay) {
            todayEpochDay -> "Hari ini"
            todayEpochDay - 1L -> "Kemarin"
            else -> formatFullDate(epochDay)
        }
    }

    fun formatFullDate(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val monthShort = SHORT_MONTHS[date.monthValue - 1]
        return "${date.dayOfMonth} $monthShort ${date.year}"
    }

    fun monthEpochDayRange(yearMonth: YearMonth): LongRange {
        val start = yearMonth.atDay(1).toEpochDay()
        val end = yearMonth.atEndOfMonth().toEpochDay()
        return start..end
    }
}
