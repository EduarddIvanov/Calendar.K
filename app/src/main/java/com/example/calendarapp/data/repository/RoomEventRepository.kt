package com.example.calendarapp.data.repository

import com.example.calendarapp.data.local.EventDao
import com.example.calendarapp.data.local.EventEntity
import com.example.calendarapp.data.model.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Room-backed implementation of [EventRepository].
 */
class RoomEventRepository(
    private val eventDao: EventDao
) : EventRepository {

    override fun getAllEvents(): Flow<List<Event>> {
        return eventDao.getAllEvents().map { entities ->
            entities.map { it.toEvent() }
        }
    }

    override fun getEventsForDate(date: LocalDate): Flow<List<Event>> {
        return eventDao.getEventsForDate(date.toString()).map { entities ->
            entities.map { it.toEvent() }
        }
    }

    override fun getEventById(id: Long): Flow<Event?> {
        return eventDao.getEventById(id).map { it?.toEvent() }
    }

    override suspend fun insertEvent(event: Event): Long {
        return eventDao.insertEvent(EventEntity.fromEvent(event))
    }

    override suspend fun updateEvent(event: Event) {
        eventDao.updateEvent(EventEntity.fromEvent(event))
    }

    override suspend fun deleteEvent(event: Event) {
        eventDao.deleteEvent(EventEntity.fromEvent(event))
    }
}
