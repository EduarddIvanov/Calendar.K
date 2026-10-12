package com.example.calendarapp

import android.app.Application
import com.example.calendarapp.data.local.CalendarDatabase
import com.example.calendarapp.data.repository.EventRepository
import com.example.calendarapp.data.repository.RoomEventRepository
import com.example.calendarapp.data.repository.RoomTaskRepository
import com.example.calendarapp.data.repository.TaskRepository
import com.example.calendarapp.notification.AlarmReminderScheduler
import com.example.calendarapp.notification.ReminderScheduler

/**
 * Application class providing app-wide singletons for repositories and services.
 * Uses Room-backed repositories for persistent data storage.
 */
class CalendarApplication : Application() {

    lateinit var eventRepository: EventRepository
        private set

    lateinit var taskRepository: TaskRepository
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    private lateinit var database: CalendarDatabase

    override fun onCreate() {
        super.onCreate()
        database = CalendarDatabase.getInstance(this)
        eventRepository = RoomEventRepository(database.eventDao())
        taskRepository = RoomTaskRepository(database.taskDao())
        reminderScheduler = AlarmReminderScheduler(this)
    }
}
