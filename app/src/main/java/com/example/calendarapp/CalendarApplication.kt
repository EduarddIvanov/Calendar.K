package com.example.calendarapp

import android.app.Application
import com.example.calendarapp.data.local.CalendarDatabase
import com.example.calendarapp.data.remote.NetworkModule
import com.example.calendarapp.data.repository.EventRepository
import com.example.calendarapp.data.repository.HolidayRepository
import com.example.calendarapp.data.repository.RoomEventRepository
import com.example.calendarapp.data.repository.RoomTaskRepository
import com.example.calendarapp.data.repository.TaskRepository
import com.example.calendarapp.data.sync.SyncManager
import com.example.calendarapp.notification.AlarmReminderScheduler
import com.example.calendarapp.notification.ReminderScheduler

/**
 * Application class providing app-wide singletons for repositories and services.
 * Uses Room-backed repositories for persistent data storage; [syncManager] synchronises
 * Room with the REST server and [holidayRepository] loads public holidays from a 3rd-party API.
 */
class CalendarApplication : Application() {

    lateinit var eventRepository: EventRepository
        private set

    lateinit var taskRepository: TaskRepository
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    lateinit var syncManager: SyncManager
        private set

    lateinit var holidayRepository: HolidayRepository
        private set

    private lateinit var database: CalendarDatabase

    override fun onCreate() {
        super.onCreate()
        database = CalendarDatabase.getInstance(this)
        eventRepository = RoomEventRepository(database.eventDao())
        taskRepository = RoomTaskRepository(database.taskDao())
        reminderScheduler = AlarmReminderScheduler(this)
        syncManager = SyncManager(
            api = NetworkModule.calendarApi,
            eventDao = database.eventDao(),
            taskDao = database.taskDao(),
            reminderScheduler = reminderScheduler
        )
        holidayRepository = HolidayRepository(NetworkModule.holidayApi)
    }
}
