package com.example.calendarapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.calendarapp.data.repository.EventRepository
import com.example.calendarapp.data.repository.TaskRepository
import com.example.calendarapp.util.getDaysInMonth
import com.example.calendarapp.util.getNextMonth
import com.example.calendarapp.util.getPreviousMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.YearMonth

class CalendarViewModel(
    private val eventRepository: EventRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _currentYearMonth = MutableStateFlow(YearMonth.now())
    val currentYearMonth: StateFlow<YearMonth> = _currentYearMonth.asStateFlow()

    val daysInMonth = _currentYearMonth.map { getDaysInMonth(it) }

    /**
     * Set of day numbers in the current month that have at least one event or task.
     */
    val daysWithItems = _currentYearMonth.flatMapLatest { yearMonth ->
        combine(
            eventRepository.getAllEvents(),
            taskRepository.getAllTasks()
        ) { events, tasks ->
            val eventDays = events
                .filter { YearMonth.from(it.date) == yearMonth }
                .map { it.date.dayOfMonth }
                .toSet()
            val taskDays = tasks
                .filter { YearMonth.from(it.date) == yearMonth }
                .map { it.date.dayOfMonth }
                .toSet()
            eventDays + taskDays
        }
    }

    fun nextMonth() {
        _currentYearMonth.value = getNextMonth(_currentYearMonth.value)
    }

    fun previousMonth() {
        _currentYearMonth.value = getPreviousMonth(_currentYearMonth.value)
    }

    fun goToToday() {
        _currentYearMonth.value = YearMonth.now()
    }

    class Factory(
        private val eventRepository: EventRepository,
        private val taskRepository: TaskRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(eventRepository, taskRepository) as T
        }
    }
}
