package com.example.calendarapp.util

import java.time.YearMonth

/**
 * Returns a list of day numbers (1..N) for the given month.
 */
fun getDaysInMonth(yearMonth: YearMonth): List<Int> {
    return (1..yearMonth.lengthOfMonth()).toList()
}

/**
 * Returns the next month relative to the given YearMonth.
 */
fun getNextMonth(yearMonth: YearMonth): YearMonth {
    return yearMonth.plusMonths(1)
}

/**
 * Returns the previous month relative to the given YearMonth.
 */
fun getPreviousMonth(yearMonth: YearMonth): YearMonth {
    return yearMonth.minusMonths(1)
}
