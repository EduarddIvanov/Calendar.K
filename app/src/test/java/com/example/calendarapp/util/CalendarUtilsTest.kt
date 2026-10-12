package com.example.calendarapp.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

/**
 * Unit-тести для утиліт роботи з календарними датами.
 */
class CalendarUtilsTest {

    // --- Property 1: Days in month correctness ---

    @Test
    fun `getDaysInMonth returns 31 days for January`() {
        val result = getDaysInMonth(YearMonth.of(2024, 1))
        assertEquals((1..31).toList(), result)
    }

    @Test
    fun `getDaysInMonth returns 28 days for February in non-leap year`() {
        val result = getDaysInMonth(YearMonth.of(2023, 2))
        assertEquals((1..28).toList(), result)
    }

    @Test
    fun `getDaysInMonth returns 29 days for February in leap year`() {
        val result = getDaysInMonth(YearMonth.of(2024, 2))
        assertEquals((1..29).toList(), result)
    }

    @Test
    fun `getDaysInMonth returns 30 days for April`() {
        val result = getDaysInMonth(YearMonth.of(2024, 4))
        assertEquals((1..30).toList(), result)
    }

    @Test
    fun `getDaysInMonth first element is always 1`() {
        for (month in 1..12) {
            val result = getDaysInMonth(YearMonth.of(2024, month))
            assertEquals(1, result.first())
        }
    }

    // --- Property 2: Month navigation round-trip ---

    @Test
    fun `getNextMonth advances by one month`() {
        val jan = YearMonth.of(2024, 1)
        assertEquals(YearMonth.of(2024, 2), getNextMonth(jan))
    }

    @Test
    fun `getPreviousMonth goes back by one month`() {
        val march = YearMonth.of(2024, 3)
        assertEquals(YearMonth.of(2024, 2), getPreviousMonth(march))
    }

    @Test
    fun `next then previous returns original month`() {
        val original = YearMonth.of(2024, 6)
        val result = getPreviousMonth(getNextMonth(original))
        assertEquals(original, result)
    }

    @Test
    fun `previous then next returns original month`() {
        val original = YearMonth.of(2024, 1)
        val result = getNextMonth(getPreviousMonth(original))
        assertEquals(original, result)
    }

    @Test
    fun `getNextMonth handles year boundary December to January`() {
        val december = YearMonth.of(2024, 12)
        assertEquals(YearMonth.of(2025, 1), getNextMonth(december))
    }

    @Test
    fun `getPreviousMonth handles year boundary January to December`() {
        val january = YearMonth.of(2025, 1)
        assertEquals(YearMonth.of(2024, 12), getPreviousMonth(january))
    }
}
