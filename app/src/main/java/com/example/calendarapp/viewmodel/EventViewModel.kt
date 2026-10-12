package com.example.calendarapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.calendarapp.data.model.Event
import com.example.calendarapp.data.repository.EventRepository
import com.example.calendarapp.notification.ReminderScheduler
import com.example.calendarapp.util.validateEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class EventViewModel(
    private val eventRepository: EventRepository,
    private val reminderScheduler: ReminderScheduler,
    private val eventId: Long,
    private val initialDateString: String
) : ViewModel() {

    val isEditMode: Boolean = eventId > 0

    // Form state
    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _description = MutableStateFlow("")
    val description: StateFlow<String> = _description.asStateFlow()

    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    val selectedDate: StateFlow<LocalDate?> = _selectedDate.asStateFlow()

    private val _selectedTime = MutableStateFlow<LocalTime?>(null)
    val selectedTime: StateFlow<LocalTime?> = _selectedTime.asStateFlow()

    // Validation errors
    private val _titleError = MutableStateFlow<String?>(null)
    val titleError: StateFlow<String?> = _titleError.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    private val _timeError = MutableStateFlow<String?>(null)
    val timeError: StateFlow<String?> = _timeError.asStateFlow()

    // Navigation signal
    private val _navigateBack = MutableStateFlow(false)
    val navigateBack: StateFlow<Boolean> = _navigateBack.asStateFlow()

    // Current event for edit mode
    private val _existingEvent = MutableStateFlow<Event?>(null)
    val existingEvent: StateFlow<Event?> = _existingEvent.asStateFlow()

    init {
        if (isEditMode) {
            loadEvent()
        } else if (initialDateString.isNotBlank()) {
            _selectedDate.value = LocalDate.parse(initialDateString)
        }
    }

    private fun loadEvent() {
        viewModelScope.launch {
            eventRepository.getEventById(eventId).collect { event ->
                event?.let {
                    _existingEvent.value = it
                    _title.value = it.title
                    _description.value = it.description
                    _selectedDate.value = it.date
                    _selectedTime.value = it.time
                }
            }
        }
    }

    fun updateTitle(value: String) {
        _title.value = value
        _titleError.value = null
    }

    fun updateDescription(value: String) {
        _description.value = value
    }

    fun updateDate(value: LocalDate) {
        _selectedDate.value = value
        _dateError.value = null
    }

    fun updateTime(value: LocalTime) {
        _selectedTime.value = value
        _timeError.value = null
    }

    fun saveEvent() {
        val result = validateEvent(_title.value, _selectedDate.value, _selectedTime.value)
        _titleError.value = result.titleError
        _dateError.value = result.dateError
        _timeError.value = result.timeError

        if (!result.isValid) return

        viewModelScope.launch {
            val event = Event(
                id = if (isEditMode) eventId else 0,
                title = _title.value.trim(),
                date = _selectedDate.value!!,
                time = _selectedTime.value!!,
                description = _description.value.trim()
            )
            if (isEditMode) {
                eventRepository.updateEvent(event)
                // Reschedule reminder with updated time
                reminderScheduler.cancelReminder(event.id)
                reminderScheduler.scheduleReminder(event)
            } else {
                val newId = eventRepository.insertEvent(event)
                // Schedule reminder for the newly created event
                reminderScheduler.scheduleReminder(event.copy(id = newId))
            }
            _navigateBack.value = true
        }
    }

    fun deleteEvent() {
        viewModelScope.launch {
            _existingEvent.value?.let {
                reminderScheduler.cancelReminder(it.id)
                eventRepository.deleteEvent(it)
            }
            _navigateBack.value = true
        }
    }

    fun onNavigateBackHandled() {
        _navigateBack.value = false
    }

    class Factory(
        private val eventRepository: EventRepository,
        private val reminderScheduler: ReminderScheduler,
        private val eventId: Long,
        private val initialDateString: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EventViewModel(eventRepository, reminderScheduler, eventId, initialDateString) as T
        }
    }
}
