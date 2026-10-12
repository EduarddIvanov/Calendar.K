package com.example.calendarapp.data.repository

import com.example.calendarapp.data.model.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class InMemoryEventRepository : EventRepository {

    private val events = MutableStateFlow<List<Event>>(emptyList())
    private var nextId = 1L

    override fun getAllEvents(): Flow<List<Event>> = events

    override fun getEventsForDate(date: LocalDate): Flow<List<Event>> {
        return events.map { list -> list.filter { it.date == date } }
    }

    override fun getEventById(id: Long): Flow<Event?> {
        return events.map { list -> list.find { it.id == id } }
    }

    override suspend fun insertEvent(event: Event): Long {
        val id = nextId++
        val newEvent = event.copy(id = id)
        events.update { it + newEvent }
        return id
    }

    override suspend fun updateEvent(event: Event) {
        events.update { list ->
            list.map { if (it.id == event.id) event else it }
        }
    }

    override suspend fun deleteEvent(event: Event) {
        events.update { list ->
            list.filter { it.id != event.id }
        }
    }
}
