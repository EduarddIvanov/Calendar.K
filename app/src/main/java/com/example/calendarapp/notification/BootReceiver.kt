package com.example.calendarapp.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.calendarapp.CalendarApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * BroadcastReceiver that re-schedules all future event reminders after a device reboot.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val app = context.applicationContext as CalendarApplication
        val eventRepository = app.eventRepository
        val reminderScheduler = app.reminderScheduler

        CoroutineScope(Dispatchers.IO).launch {
            val events = eventRepository.getAllEvents().first()
            val now = LocalDateTime.now()

            events.filter { event ->
                val eventDateTime = LocalDateTime.of(event.date, event.time)
                eventDateTime.isAfter(now)
            }.forEach { event ->
                reminderScheduler.scheduleReminder(event)
            }
        }
    }
}
