package com.example.calendarapp.util

import java.time.LocalDate
import java.time.LocalTime

/**
 * Result of event form validation.
 */
data class EventValidationResult(
    val titleError: String? = null,
    val dateError: String? = null,
    val timeError: String? = null
) {
    val isValid: Boolean get() = titleError == null && dateError == null && timeError == null
}

/**
 * Validates event form fields.
 * Returns an [EventValidationResult] with error messages for any invalid fields.
 */
fun validateEvent(title: String, date: LocalDate?, time: LocalTime?): EventValidationResult {
    return EventValidationResult(
        titleError = if (title.isBlank()) "Назва обов'язкова" else null,
        dateError = if (date == null) "Дата обов'язкова" else null,
        timeError = if (time == null) "Час обов'язковий" else null
    )
}
