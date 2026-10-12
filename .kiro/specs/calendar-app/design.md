# Design Document

## Overview

This document describes the architecture and design of the Calendar App — a simple Android application built with Kotlin and Jetpack Compose. The app provides a monthly calendar view, event management (CRUD), a task list with completion tracking, and local push notification reminders. All data is stored locally using Room database, with an in-memory implementation used during initial development.

The design follows MVVM architecture (ViewModel + Repository) and prioritizes simplicity appropriate for a course work project.

## Architecture

```
┌─────────────────────────────────────────────────┐
│                   UI Layer                       │
│  (Jetpack Compose Screens + Navigation)         │
├─────────────────────────────────────────────────┤
│                ViewModel Layer                   │
│  (CalendarVM, EventVM, TaskVM)                  │
├─────────────────────────────────────────────────┤
│               Repository Layer                  │
│  (EventRepository, TaskRepository)              │
├─────────────────────────────────────────────────┤
│                Data Layer                        │
│  (Room DB / In-Memory Implementation)           │
├─────────────────────────────────────────────────┤
│             System Services                     │
│  (NotificationService, AlarmManager)            │
└─────────────────────────────────────────────────┘
```

Data flows top-down: UI observes ViewModel state, ViewModels call Repository methods, Repositories access the data layer. The notification service is invoked by the Repository layer when events are created/updated/deleted.

## Implementation Phases

1. **Phase 1 — UI + Navigation**: Build all Compose screens and navigation graph with in-memory data.
2. **Phase 2 — Events and Tasks Logic**: Implement ViewModels, Repository interfaces, and in-memory repository implementations.
3. **Phase 3 — Reminders/Notifications**: Add AlarmManager scheduling and NotificationCompat delivery.
4. **Phase 4 — Room Database**: Replace in-memory repositories with Room-backed implementations.

## Data Models

```kotlin
data class Event(
    val id: Long = 0,
    val title: String,
    val date: LocalDate,
    val time: LocalTime,
    val description: String = ""
)

data class Task(
    val id: Long = 0,
    val title: String,
    val date: LocalDate,
    val isDone: Boolean = false
)
```

## Components and Interfaces

### Repository Interfaces

```kotlin
interface EventRepository {
    fun getAllEvents(): Flow<List<Event>>
    fun getEventsForDate(date: LocalDate): Flow<List<Event>>
    fun getEventById(id: Long): Flow<Event?>
    suspend fun insertEvent(event: Event): Long
    suspend fun updateEvent(event: Event)
    suspend fun deleteEvent(event: Event)
}

interface TaskRepository {
    fun getAllTasks(): Flow<List<Task>>
    fun getTasksForDate(date: LocalDate): Flow<List<Task>>
    suspend fun insertTask(task: Task): Long
    suspend fun updateTask(task: Task)
    suspend fun deleteTask(task: Task)
}
```

Both interfaces have two implementations:
- `InMemoryEventRepository` / `InMemoryTaskRepository` — used during Phases 1–3
- `RoomEventRepository` / `RoomTaskRepository` — added in Phase 4

### ViewModels

**CalendarViewModel:**
- Holds the currently selected `YearMonth`
- Exposes `daysInMonth: List<Int>` — day numbers for the grid
- Exposes `daysWithItems: Set<Int>` — days that have at least one event or task (for indicators)
- Methods: `nextMonth()`, `previousMonth()`

**EventViewModel:**
- Handles event creation, editing, deletion
- Exposes form state (title, date, time, description) and validation errors
- Method: `saveEvent()` — validates, then calls repository insert or update
- Method: `deleteEvent()` — calls repository delete

**TaskViewModel:**
- Exposes `tasks: StateFlow<List<Task>>`
- Methods: `addTask(title, date)`, `toggleTask(task)`, `deleteTask(task)`
- Validates that task title is non-blank and date is non-null before creation
- Exposes `tasksForDate(date): StateFlow<List<Task>>` for the day view

### Screens (Compose)

| Screen | Route | Purpose |
|--------|-------|---------|
| CalendarScreen | `calendar` | Monthly grid, day-of-week headers, month navigation |
| DayEventsScreen | `day/{date}` | List of events and tasks for a selected day |
| EventFormScreen | `event/new?date={date}` or `event/{id}/edit` | Create/edit event form |
| TaskListScreen | `tasks` | Scrollable task list with checkboxes, grouped/sorted by date |

### Navigation

Using Navigation Compose with a `NavHost`:
- Bottom navigation bar with two entries: Calendar, Tasks
- Stack-based navigation for detail/form screens
- Back navigation via system back button and toolbar back arrow

```kotlin
sealed class Screen(val route: String) {
    object Calendar : Screen("calendar")
    object Tasks : Screen("tasks")
    object DayEvents : Screen("day/{date}")
    object EventForm : Screen("event/{id}")
}
```

### Notification Service

**ReminderScheduler** — responsible for scheduling/cancelling alarms:

```kotlin
interface ReminderScheduler {
    fun scheduleReminder(event: Event)
    fun cancelReminder(eventId: Long)
}
```

Implementation uses `AlarmManager.setExactAndAllowWhileIdle()` with a `PendingIntent` that triggers a `BroadcastReceiver`.

**ReminderReceiver** — `BroadcastReceiver` that builds and shows the notification via `NotificationCompat.Builder`.

**BootReceiver** — `BroadcastReceiver` registered for `BOOT_COMPLETED` that queries all future events and reschedules their reminders.

Reminder time: notification is delivered 15 minutes before the event start time.

### Validation Logic

Event validation function (used by EventViewModel):

```kotlin
data class EventValidationResult(
    val titleError: String? = null,
    val dateError: String? = null,
    val timeError: String? = null
) {
    val isValid: Boolean get() = titleError == null && dateError == null && timeError == null
}

fun validateEvent(title: String, date: LocalDate?, time: LocalTime?): EventValidationResult {
    return EventValidationResult(
        titleError = if (title.isBlank()) "Title is required" else null,
        dateError = if (date == null) "Date is required" else null,
        timeError = if (time == null) "Time is required" else null
    )
}
```

Task validation is simpler — check that the title is not blank and that a date is provided.

### Calendar Date Utilities

```kotlin
fun getDaysInMonth(yearMonth: YearMonth): List<Int> {
    return (1..yearMonth.lengthOfMonth()).toList()
}

fun getNextMonth(yearMonth: YearMonth): YearMonth {
    return yearMonth.plusMonths(1)
}

fun getPreviousMonth(yearMonth: YearMonth): YearMonth {
    return yearMonth.minusMonths(1)
}
```

### Room Database (Phase 4)

```kotlin
@Database(entities = [EventEntity::class, TaskEntity::class], version = 1)
abstract class CalendarDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun taskDao(): TaskDao
}
```

Entity classes map directly to the `Event` and `Task` data models with `@Entity` annotations. DAOs provide the queries that back the Room repository implementations.

## Error Handling

- **Validation errors**: Displayed inline on form fields (title, date, time). ViewModel holds error state.
- **Database errors** (Phase 4): Repository methods catch exceptions and propagate them as UI state. The ViewModel exposes an `errorMessage: String?` that the screen displays as a Snackbar or dialog.
- **Notification permission** (Android 13+): The app requests `POST_NOTIFICATIONS` permission at runtime. If denied, reminders are silently skipped.
- **AlarmManager exact alarm permission** (Android 12+): The app checks `canScheduleExactAlarms()` and falls back gracefully if not permitted.

## Data Flow Example: Creating an Event

1. User fills in event form and taps Save
2. `EventViewModel.saveEvent()` is called
3. ViewModel runs `validateEvent(title, date, time)`
4. If invalid → ViewModel updates form error state → UI shows errors
5. If valid → ViewModel calls `eventRepository.insertEvent(event)`
6. Repository saves to data source (in-memory or Room)
7. Repository triggers `reminderScheduler.scheduleReminder(event)`
8. ViewModel sets navigation flag → UI navigates back

## Testing Strategy

- **Unit tests**: Verify specific examples, edge cases, and error conditions (validation logic, date utilities, ViewModel behavior).
- **Property-based tests**: Verify universal properties across randomized inputs (repository CRUD round-trips, calendar date computations, task toggle idempotence).
- **Integration tests**: Verify Room database operations, notification scheduling with AlarmManager, and screen navigation flows.
- **UI tests**: Compose UI tests for form interactions, calendar grid rendering, and navigation transitions.

Property-based tests target pure logic (validation functions, date utilities, repository contracts) where input variation reveals edge cases. Integration and UI tests cover Android framework interactions that are not suitable for PBT.

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: Days in month correctness

For any valid `YearMonth` value, the `getDaysInMonth()` function shall return a list of integers from 1 to N where N equals the actual number of days in that month (28, 29, 30, or 31).

**Validates: Requirements 1.1**

### Property 2: Month navigation round-trip

For any valid `YearMonth`, navigating to the next month and then back to the previous month shall return to the original `YearMonth` value.

**Validates: Requirements 2.1, 2.2**

### Property 3: Calendar indicators match days with items

For any list of events and tasks and any `YearMonth`, the set of day numbers marked with indicators shall equal exactly the set of day numbers that have at least one event or task scheduled on that date within the given month.

**Validates: Requirements 1.3**

### Property 4: Event creation round-trip

For any valid event (non-blank title, non-null date, non-null time), after inserting it into the repository, querying the repository for that event's ID shall return an event with matching title, date, time, and description.

**Validates: Requirements 3.1**

### Property 5: Event validation rejects blank titles

For any string composed entirely of whitespace (including empty string), the `validateEvent()` function shall return a result with a non-null `titleError`.

**Validates: Requirements 3.2, 4.3**

### Property 6: Event update persists new values

For any event stored in the repository and any valid set of updated field values, after calling `updateEvent()` with the new values, querying the event by ID shall return the updated values.

**Validates: Requirements 4.2**

### Property 7: Event deletion removes from repository

For any event stored in the repository, after calling `deleteEvent()`, querying the repository for that event's ID shall return null (no result).

**Validates: Requirements 5.1**

### Property 8: Events filter correctly by date

For any list of events in the repository and any `LocalDate`, calling `getEventsForDate(date)` shall return exactly the events whose date field matches the given date, and no others.

**Validates: Requirements 6.1**

### Property 9: Task creation with default status and date

For any non-blank task title and any valid LocalDate, after inserting a new task into the repository, the stored task shall have `isDone = false` and the specified date.

**Validates: Requirements 7.1**

### Property 10: Task validation rejects blank titles and missing dates

For any string composed entirely of whitespace (including empty string) or a null date, the task validation shall reject it and not insert a task into the repository.

**Validates: Requirements 7.2, 7.3**

### Property 11: Task toggle round-trip

For any task in the repository, toggling its completion status twice shall return the task to its original `isDone` value.

**Validates: Requirements 8.1, 8.2**

### Property 12: Task deletion removes from repository

For any task stored in the repository, after calling `deleteTask()`, the task shall no longer appear in the list returned by `getAllTasks()`.

**Validates: Requirements 9.1**

### Property 13: Task list completeness

For any set of tasks inserted into the repository, `getAllTasks()` shall return a list containing all inserted tasks (no task is lost).

**Validates: Requirements 10.1**

### Property 17: Tasks filter correctly by date

For any list of tasks in the repository and any `LocalDate`, calling `getTasksForDate(date)` shall return exactly the tasks whose date field matches the given date, and no others.

**Validates: Requirements 6.1**

### Property 14: Reminder scheduled for new events

For any event with a date/time in the future, after inserting it into the repository, the `ReminderScheduler` shall have a pending reminder scheduled for a time before the event's start time.

**Validates: Requirements 11.1**

### Property 15: Reminder rescheduled on event time update

For any event whose date or time is updated to a new future value, the `ReminderScheduler` shall cancel the old reminder and schedule a new reminder matching the updated event time.

**Validates: Requirements 11.2**

### Property 16: Reminder cancelled on event deletion

For any event that is deleted from the repository, the `ReminderScheduler` shall have no pending reminder for that event's ID.

**Validates: Requirements 11.3**
