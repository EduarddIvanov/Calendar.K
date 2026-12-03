package com.example.calendarapp.viewmodel

import com.example.calendarapp.data.model.Task
import com.example.calendarapp.data.repository.InMemoryTaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit-тести для TaskViewModel.
 * Перевіряють додавання, валідацію, toggle та видалення задач.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var taskRepository: InMemoryTaskRepository
    private lateinit var viewModel: TaskViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        taskRepository = InMemoryTaskRepository()
        viewModel = TaskViewModel(taskRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `addTask with blank title shows error`() = runTest {
        viewModel.updateNewTaskTitle("")
        viewModel.updateNewTaskDate(LocalDate.of(2024, 6, 15))

        viewModel.addTask()
        advanceUntilIdle()

        assertNotNull(viewModel.titleError.value)
    }

    @Test
    fun `addTask with null date shows error`() = runTest {
        viewModel.updateNewTaskTitle("Задача")
        // Date not set (null by default)

        viewModel.addTask()
        advanceUntilIdle()

        assertNotNull(viewModel.dateError.value)
    }

    @Test
    fun `addTask with valid data inserts task`() = runTest {
        viewModel.updateNewTaskTitle("Тестова задача")
        viewModel.updateNewTaskDate(LocalDate.of(2024, 6, 15))

        viewModel.addTask()
        advanceUntilIdle()

        assertNull(viewModel.titleError.value)
        assertNull(viewModel.dateError.value)
        assertEquals("", viewModel.newTaskTitle.value) // form cleared
    }

    @Test
    fun `toggleTask changes isDone status`() = runTest {
        // tasks — stateIn(WhileSubscribed): без підписника .value не оновлюється
        backgroundScope.launch { viewModel.tasks.collect { } }
        taskRepository.insertTask(
            Task(title = "Задача", date = LocalDate.of(2024, 1, 1), isDone = false)
        )
        advanceUntilIdle()

        val task = viewModel.tasks.value.first()
        assertFalse(task.isDone)

        viewModel.toggleTask(task)
        advanceUntilIdle()

        val updatedTask = viewModel.tasks.value.first()
        assertTrue(updatedTask.isDone)
    }

    @Test
    fun `deleteTask removes task from list`() = runTest {
        // tasks — stateIn(WhileSubscribed): без підписника .value не оновлюється
        backgroundScope.launch { viewModel.tasks.collect { } }
        taskRepository.insertTask(
            Task(title = "Для видалення", date = LocalDate.of(2024, 1, 1))
        )
        advanceUntilIdle()

        val task = viewModel.tasks.value.first()
        viewModel.deleteTask(task)
        advanceUntilIdle()

        assertTrue(viewModel.tasks.value.isEmpty())
    }

    @Test
    fun `updateNewTaskTitle clears title error`() = runTest {
        // Trigger error first
        viewModel.addTask()
        advanceUntilIdle()
        assertNotNull(viewModel.titleError.value)

        // Type new title — error should clear
        viewModel.updateNewTaskTitle("Нова")
        assertNull(viewModel.titleError.value)
    }

    @Test
    fun `addTask with whitespace-only title shows error`() = runTest {
        viewModel.updateNewTaskTitle("   ")
        viewModel.updateNewTaskDate(LocalDate.of(2024, 1, 1))

        viewModel.addTask()
        advanceUntilIdle()

        assertNotNull(viewModel.titleError.value)
    }
}
