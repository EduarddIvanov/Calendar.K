package com.example.calendarapp.viewmodel

import com.example.calendarapp.data.model.Event
import com.example.calendarapp.data.model.Task
import com.example.calendarapp.data.repository.InMemoryEventRepository
import com.example.calendarapp.data.repository.InMemoryTaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * Unit-тести для CalendarViewModel.
 * Перевіряють навігацію по місяцях та коректність індикаторів.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var eventRepository: InMemoryEventRepository
    private lateinit var taskRepository: InMemoryTaskRepository
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        eventRepository = InMemoryEventRepository()
        taskRepository = InMemoryTaskRepository()
        viewModel = CalendarViewModel(eventRepository, taskRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial month is current month`() {
        assertEquals(YearMonth.now(), viewModel.currentYearMonth.value)
    }

    @Test
    fun `nextMonth advances month by one`() {
        val initial = viewModel.currentYearMonth.value
        viewModel.nextMonth()
        assertEquals(initial.plusMonths(1), viewModel.currentYearMonth.value)
    }

    @Test
    fun `previousMonth goes back by one`() {
        val initial = viewModel.currentYearMonth.value
        viewModel.previousMonth()
        assertEquals(initial.minusMonths(1), viewModel.currentYearMonth.value)
    }

    @Test
    fun `nextMonth then previousMonth returns to original`() {
        val initial = viewModel.currentYearMonth.value
        viewModel.nextMonth()
        viewModel.previousMonth()
        assertEquals(initial, viewModel.currentYearMonth.value)
    }

    @Test
    fun `daysWithItems includes days with events`() = runTest {
        val today = LocalDate.now()
        eventRepository.insertEvent(
            Event(title = "Тест", date = today, time = LocalTime.of(10, 0))
        )

        val daysWithItems = viewModel.daysWithItems.first()
        assertTrue(today.dayOfMonth in daysWithItems)
    }

    @Test
    fun `daysWithItems includes days with tasks`() = runTest {
        val today = LocalDate.now()
        taskRepository.insertTask(
            Task(title = "Задача", date = today, isDone = false)
        )

        val daysWithItems = viewModel.daysWithItems.first()
        assertTrue(today.dayOfMonth in daysWithItems)
    }

    @Test
    fun `daysWithItems is empty when no events or tasks`() = runTest {
        val daysWithItems = viewModel.daysWithItems.first()
        assertTrue(daysWithItems.isEmpty())
    }
}
