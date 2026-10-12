package com.example.calendarapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.calendarapp.data.model.Task
import com.example.calendarapp.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TaskViewModel(
    private val taskRepository: TaskRepository
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = taskRepository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Form state for inline task creation
    private val _newTaskTitle = MutableStateFlow("")
    val newTaskTitle: StateFlow<String> = _newTaskTitle.asStateFlow()

    private val _newTaskDate = MutableStateFlow<LocalDate?>(null)
    val newTaskDate: StateFlow<LocalDate?> = _newTaskDate.asStateFlow()

    // Validation errors
    private val _titleError = MutableStateFlow<String?>(null)
    val titleError: StateFlow<String?> = _titleError.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    fun updateNewTaskTitle(value: String) {
        _newTaskTitle.value = value
        _titleError.value = null
    }

    fun updateNewTaskDate(value: LocalDate) {
        _newTaskDate.value = value
        _dateError.value = null
    }

    fun addTask() {
        val title = _newTaskTitle.value
        val date = _newTaskDate.value

        _titleError.value = if (title.isBlank()) "Назва обов'язкова" else null
        _dateError.value = if (date == null) "Дата обов'язкова" else null

        if (title.isBlank() || date == null) return

        viewModelScope.launch {
            taskRepository.insertTask(
                Task(
                    title = title.trim(),
                    date = date,
                    isDone = false
                )
            )
            _newTaskTitle.value = ""
            _newTaskDate.value = null
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(isDone = !task.isDone))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun tasksForDate(date: LocalDate) = taskRepository.getTasksForDate(date)

    class Factory(
        private val taskRepository: TaskRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TaskViewModel(taskRepository) as T
        }
    }
}
