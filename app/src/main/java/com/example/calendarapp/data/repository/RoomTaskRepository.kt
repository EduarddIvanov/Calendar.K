package com.example.calendarapp.data.repository

import com.example.calendarapp.data.local.TaskDao
import com.example.calendarapp.data.local.TaskEntity
import com.example.calendarapp.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Room-backed implementation of [TaskRepository].
 */
class RoomTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toTask() }
        }
    }

    override fun getTasksForDate(date: LocalDate): Flow<List<Task>> {
        return taskDao.getTasksForDate(date.toString()).map { entities ->
            entities.map { it.toTask() }
        }
    }

    override suspend fun insertTask(task: Task): Long {
        return taskDao.insertTask(TaskEntity.fromTask(task))
    }

    override suspend fun updateTask(task: Task) {
        val existing = taskDao.getTaskByIdOnce(task.id)
        taskDao.updateTask(
            TaskEntity.fromTask(task).copy(
                serverId = existing?.serverId,
                dirty = existing?.serverId != null
            )
        )
    }

    override suspend fun deleteTask(task: Task) {
        val existing = taskDao.getTaskByIdOnce(task.id) ?: return
        if (existing.serverId == null) {
            taskDao.deleteTask(existing)
        } else {
            taskDao.updateTask(existing.copy(deleted = true, dirty = true))
        }
    }
}
