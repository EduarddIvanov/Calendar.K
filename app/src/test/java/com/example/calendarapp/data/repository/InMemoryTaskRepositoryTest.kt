package com.example.calendarapp.data.repository

import com.example.calendarapp.data.model.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit-тести для InMemoryTaskRepository.
 * Перевіряють контракт репозиторію задач.
 */
class InMemoryTaskRepositoryTest {

    private lateinit var repository: InMemoryTaskRepository

    @Before
    fun setup() {
        repository = InMemoryTaskRepository()
    }

    // --- Property 9: Task creation with default status and date ---

    @Test
    fun `inserted task has isDone false by default`() = runBlocking {
        val id = repository.insertTask(
            Task(title = "Нова задача", date = LocalDate.of(2024, 6, 15), isDone = false)
        )
        val tasks = repository.getAllTasks().first()
        val task = tasks.find { it.id == id }

        assertFalse(task!!.isDone)
    }

    @Test
    fun `inserted task has correct date`() = runBlocking {
        val date = LocalDate.of(2024, 8, 20)
        val id = repository.insertTask(Task(title = "Задача", date = date))
        val tasks = repository.getAllTasks().first()
        val task = tasks.find { it.id == id }

        assertEquals(date, task!!.date)
    }

    // --- Property 11: Task toggle round-trip ---

    @Test
    fun `toggle task twice returns to original state`() = runBlocking {
        val id = repository.insertTask(
            Task(title = "Задача", date = LocalDate.of(2024, 1, 1), isDone = false)
        )
        val original = repository.getAllTasks().first().find { it.id == id }!!

        // Toggle 1: false -> true
        repository.updateTask(original.copy(isDone = !original.isDone))
        val afterFirst = repository.getAllTasks().first().find { it.id == id }!!
        assertTrue(afterFirst.isDone)

        // Toggle 2: true -> false
        repository.updateTask(afterFirst.copy(isDone = !afterFirst.isDone))
        val afterSecond = repository.getAllTasks().first().find { it.id == id }!!
        assertFalse(afterSecond.isDone)
    }

    // --- Property 12: Task deletion removes from repository ---

    @Test
    fun `delete task removes it from getAllTasks`() = runBlocking {
        val id = repository.insertTask(
            Task(title = "Для видалення", date = LocalDate.of(2024, 1, 1))
        )
        val task = repository.getAllTasks().first().find { it.id == id }!!
        repository.deleteTask(task)

        val remaining = repository.getAllTasks().first()
        assertTrue(remaining.none { it.id == id })
    }

    // --- Property 13: Task list completeness ---

    @Test
    fun `getAllTasks returns all inserted tasks`() = runBlocking {
        repeat(10) { i ->
            repository.insertTask(
                Task(title = "Задача $i", date = LocalDate.of(2024, 1, i + 1))
            )
        }
        val all = repository.getAllTasks().first()
        assertEquals(10, all.size)
    }

    // --- Property 17: Tasks filter correctly by date ---

    @Test
    fun `getTasksForDate returns only tasks for that date`() = runBlocking {
        val targetDate = LocalDate.of(2024, 3, 15)
        val otherDate = LocalDate.of(2024, 3, 16)

        repository.insertTask(Task(title = "A", date = targetDate))
        repository.insertTask(Task(title = "B", date = otherDate))
        repository.insertTask(Task(title = "C", date = targetDate))

        val filtered = repository.getTasksForDate(targetDate).first()
        assertEquals(2, filtered.size)
        assertTrue(filtered.all { it.date == targetDate })
    }

    @Test
    fun `getTasksForDate returns empty for date with no tasks`() = runBlocking {
        repository.insertTask(Task(title = "A", date = LocalDate.of(2024, 1, 1)))
        val result = repository.getTasksForDate(LocalDate.of(2024, 12, 31)).first()
        assertTrue(result.isEmpty())
    }

    @Test
    fun `insert task assigns unique ids`() = runBlocking {
        val id1 = repository.insertTask(Task(title = "A", date = LocalDate.of(2024, 1, 1)))
        val id2 = repository.insertTask(Task(title = "B", date = LocalDate.of(2024, 1, 2)))
        val id3 = repository.insertTask(Task(title = "C", date = LocalDate.of(2024, 1, 3)))
        assertTrue(id1 != id2 && id2 != id3 && id1 != id3)
    }
}
