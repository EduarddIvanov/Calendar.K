package com.example.calendarapp.data.repository

import com.example.calendarapp.data.model.Event
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Unit-тести для InMemoryEventRepository.
 * Перевіряють контракт репозиторію (CRUD операції).
 */
class InMemoryEventRepositoryTest {

    private lateinit var repository: InMemoryEventRepository

    @Before
    fun setup() {
        repository = InMemoryEventRepository()
    }

    // --- Property 4: Event creation round-trip ---

    @Test
    fun `insert event and retrieve by id returns matching event`() = runBlocking {
        val event = Event(
            title = "Тестова подія",
            date = LocalDate.of(2024, 6, 15),
            time = LocalTime.of(14, 30),
            description = "Опис"
        )
        val id = repository.insertEvent(event)
        val retrieved = repository.getEventById(id).first()

        assertNotNull(retrieved)
        assertEquals("Тестова подія", retrieved!!.title)
        assertEquals(LocalDate.of(2024, 6, 15), retrieved.date)
        assertEquals(LocalTime.of(14, 30), retrieved.time)
        assertEquals("Опис", retrieved.description)
    }

    @Test
    fun `insert multiple events assigns unique ids`() = runBlocking {
        val id1 = repository.insertEvent(
            Event(title = "A", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(10, 0))
        )
        val id2 = repository.insertEvent(
            Event(title = "B", date = LocalDate.of(2024, 1, 2), time = LocalTime.of(11, 0))
        )
        assertTrue(id1 != id2)
    }

    // --- Property 8: Events filter correctly by date ---

    @Test
    fun `getEventsForDate returns only events for that date`() = runBlocking {
        val date1 = LocalDate.of(2024, 6, 15)
        val date2 = LocalDate.of(2024, 6, 16)

        repository.insertEvent(Event(title = "A", date = date1, time = LocalTime.of(10, 0)))
        repository.insertEvent(Event(title = "B", date = date2, time = LocalTime.of(11, 0)))
        repository.insertEvent(Event(title = "C", date = date1, time = LocalTime.of(12, 0)))

        val eventsForDate1 = repository.getEventsForDate(date1).first()
        assertEquals(2, eventsForDate1.size)
        assertTrue(eventsForDate1.all { it.date == date1 })
    }

    @Test
    fun `getEventsForDate returns empty list for date with no events`() = runBlocking {
        repository.insertEvent(
            Event(title = "A", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(10, 0))
        )
        val result = repository.getEventsForDate(LocalDate.of(2024, 12, 31)).first()
        assertTrue(result.isEmpty())
    }

    // --- Property 6: Event update persists new values ---

    @Test
    fun `update event persists new values`() = runBlocking {
        val id = repository.insertEvent(
            Event(title = "Оригінал", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(9, 0))
        )
        repository.updateEvent(
            Event(id = id, title = "Оновлено", date = LocalDate.of(2024, 2, 2), time = LocalTime.of(15, 0), description = "Нові деталі")
        )
        val updated = repository.getEventById(id).first()

        assertNotNull(updated)
        assertEquals("Оновлено", updated!!.title)
        assertEquals(LocalDate.of(2024, 2, 2), updated.date)
        assertEquals(LocalTime.of(15, 0), updated.time)
        assertEquals("Нові деталі", updated.description)
    }

    // --- Property 7: Event deletion removes from repository ---

    @Test
    fun `delete event removes it from repository`() = runBlocking {
        val id = repository.insertEvent(
            Event(title = "Для видалення", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(10, 0))
        )
        val event = repository.getEventById(id).first()!!
        repository.deleteEvent(event)

        val afterDelete = repository.getEventById(id).first()
        assertNull(afterDelete)
    }

    @Test
    fun `delete event does not affect other events`() = runBlocking {
        val id1 = repository.insertEvent(
            Event(title = "Залишити", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(10, 0))
        )
        val id2 = repository.insertEvent(
            Event(title = "Видалити", date = LocalDate.of(2024, 1, 2), time = LocalTime.of(11, 0))
        )
        val eventToDelete = repository.getEventById(id2).first()!!
        repository.deleteEvent(eventToDelete)

        val remaining = repository.getAllEvents().first()
        assertEquals(1, remaining.size)
        assertEquals(id1, remaining[0].id)
    }

    // --- Property 13: Task list completeness (applied to events) ---

    @Test
    fun `getAllEvents returns all inserted events`() = runBlocking {
        repeat(5) { i ->
            repository.insertEvent(
                Event(title = "Подія $i", date = LocalDate.of(2024, 1, i + 1), time = LocalTime.of(10, 0))
            )
        }
        val all = repository.getAllEvents().first()
        assertEquals(5, all.size)
    }
}
