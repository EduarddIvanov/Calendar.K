package com.example.calendarapp.data.repository

import com.example.calendarapp.data.model.Event
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface EventRepository {
    fun getAllEvents(): Flow<List<Event>>
    fun getEventsForDate(date: LocalDate): Flow<List<Event>>
    fun getEventById(id: Long): Flow<Event?>
    suspend fun insertEvent(event: Event): Long
    suspend fun updateEvent(event: Event)
    suspend fun deleteEvent(event: Event)
}
