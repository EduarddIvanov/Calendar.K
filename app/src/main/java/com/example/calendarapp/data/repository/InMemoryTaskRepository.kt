package com.example.calendarapp.data.repository

import com.example.calendarapp.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class InMemoryTaskRepository : TaskRepository {

    private val tasks = MutableStateFlow<List<Task>>(emptyList())
    private var nextId = 1L

    override fun getAllTasks(): Flow<List<Task>> = tasks

    override fun getTasksForDate(date: LocalDate): Flow<List<Task>> {
        return tasks.map { list -> list.filter { it.date == date } }
    }

    override suspend fun insertTask(task: Task): Long {
        val id = nextId++
        val newTask = task.copy(id = id)
        tasks.update { it + newTask }
        return id
    }

    override suspend fun updateTask(task: Task) {
        tasks.update { list ->
            list.map { if (it.id == task.id) task else it }
        }
    }

    override suspend fun deleteTask(task: Task) {
        tasks.update { list ->
            list.filter { it.id != task.id }
        }
    }
}
