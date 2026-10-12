package com.example.calendarapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Unit-тести для валідації подій.
 */
class EventValidationTest {

    // --- Property 5: Event validation rejects blank titles ---

    @Test
    fun `valid event passes validation`() {
        val result = validateEvent("Зустріч", LocalDate.of(2024, 6, 15), LocalTime.of(10, 0))
        assertTrue(result.isValid)
        assertNull(result.titleError)
        assertNull(result.dateError)
        assertNull(result.timeError)
    }

    @Test
    fun `blank title fails validation`() {
        val result = validateEvent("", LocalDate.of(2024, 6, 15), LocalTime.of(10, 0))
        assertFalse(result.isValid)
        assertNotNull(result.titleError)
    }

    @Test
    fun `whitespace-only title fails validation`() {
        val result = validateEvent("   ", LocalDate.of(2024, 6, 15), LocalTime.of(10, 0))
        assertFalse(result.isValid)
        assertNotNull(result.titleError)
    }

    @Test
    fun `null date fails validation`() {
        val result = validateEvent("Зустріч", null, LocalTime.of(10, 0))
        assertFalse(result.isValid)
        assertNotNull(result.dateError)
    }

    @Test
    fun `null time fails validation`() {
        val result = validateEvent("Зустріч", LocalDate.of(2024, 6, 15), null)
        assertFalse(result.isValid)
        assertNotNull(result.timeError)
    }

    @Test
    fun `all fields invalid returns all errors`() {
        val result = validateEvent("", null, null)
        assertFalse(result.isValid)
        assertNotNull(result.titleError)
        assertNotNull(result.dateError)
        assertNotNull(result.timeError)
    }

    @Test
    fun `title with only newlines fails validation`() {
        val result = validateEvent("\n\n", LocalDate.of(2024, 1, 1), LocalTime.of(9, 0))
        assertFalse(result.isValid)
        assertNotNull(result.titleError)
    }

    @Test
    fun `title with tabs only fails validation`() {
        val result = validateEvent("\t\t", LocalDate.of(2024, 1, 1), LocalTime.of(9, 0))
        assertFalse(result.isValid)
        assertNotNull(result.titleError)
    }

    @Test
    fun `valid title with special characters passes`() {
        val result = validateEvent("Зустріч @10:00!", LocalDate.of(2024, 3, 1), LocalTime.of(10, 0))
        assertTrue(result.isValid)
    }
}
