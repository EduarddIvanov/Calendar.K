package com.example.calendarapp.notification

import com.example.calendarapp.data.model.Event

/**
 * Interface for scheduling and cancelling event reminders.
 */
interface ReminderScheduler {
    fun scheduleReminder(event: Event)
    fun cancelReminder(eventId: Long)
}
