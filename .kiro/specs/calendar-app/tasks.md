# Implementation Plan: Calendar App

## Overview

Implementation follows the four phases defined in the design document: UI + Navigation with in-memory data, Events and Tasks logic (ViewModels/Repositories), Reminders/Notifications via AlarmManager, and finally Room database integration. Each task is a discrete coding step that builds on previous work. Kotlin and Jetpack Compose are used throughout.

## Tasks

- [x] 1. Phase 1 — Project Setup and UI Scaffolding
  - [x] 1.1 Set up Android project structure and dependencies
    - Create the Android project with minSdk 24
    - Add dependencies: Jetpack Compose, Navigation Compose, Material3, Room (for later), lifecycle-viewmodel-compose
    - Define the package structure: `ui`, `viewmodel`, `data`, `data.repository`, `notification`
    - Create the `MainActivity` with a Compose `setContent` block
    - _Requirements: 15.1, 15.2, 15.3_

  - [x] 1.2 Define data models and repository interfaces
    - Create `Event` data class (id, title, date, time, description)
    - Create `Task` data class (id, title, date, isDone)
    - Create `EventRepository` interface with Flow-based methods (getAllEvents, getEventsForDate, getEventById, insertEvent, updateEvent, deleteEvent)
    - Create `TaskRepository` interface with Flow-based methods (getAllTasks, getTasksForDate, insertTask, updateTask, deleteTask)
    - _Requirements: 14.1, 3.1, 7.1_

  - [x] 1.3 Implement in-memory repositories
    - Create `InMemoryEventRepository` implementing `EventRepository` using a MutableStateFlow of a list
    - Create `InMemoryTaskRepository` implementing `TaskRepository` using a MutableStateFlow of a list
    - Implement `getTasksForDate(date)` filtering tasks by date field
    - Auto-increment IDs on insert
    - _Requirements: 14.1_

  - [x] 1.4 Implement navigation graph and bottom navigation bar
    - Define `Screen` sealed class with routes (Calendar, Tasks, DayEvents, EventForm)
    - Create `NavHost` with composable destinations for each screen route
    - Implement bottom navigation bar with Calendar and Tasks entries
    - Wire back navigation for detail/form screens
    - _Requirements: 13.1, 13.2, 13.3_

  - [x] 1.5 Build CalendarScreen composable
    - Display month/year header with navigation arrows (previous/next month)
    - Render day-of-week headers (Mon–Sun)
    - Render a grid of day number cells for the current month
    - Highlight days that have events or tasks with a visual indicator (dot)
    - Handle day cell tap → navigate to DayEventsScreen
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 2.1, 2.2, 2.3_

  - [x] 1.6 Build DayEventsScreen composable
    - Accept a date route argument
    - Display list of events and tasks for the selected date
    - Show empty state message when no events or tasks exist
    - FAB or button to create a new event (navigates to EventFormScreen with date pre-filled)
    - Handle event tap → navigate to EventFormScreen in edit mode
    - Allow toggling task completion status directly from the list
    - _Requirements: 6.1, 6.2, 6.3, 6.4_

  - [x] 1.7 Build EventFormScreen composable
    - Text fields for title, description
    - Date and time picker inputs
    - Save button that triggers validation and save
    - Display inline validation errors for title, date, time
    - Support both create mode (new event) and edit mode (pre-populated fields)
    - Delete button visible in edit mode with confirmation dialog
    - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 4.1, 4.2, 4.3, 4.4, 5.1, 5.2, 5.3_

  - [x] 1.8 Build TaskListScreen composable
    - Display all tasks as a scrollable list with checkboxes, grouped/sorted by date
    - Each row shows task title, assigned date, and completion status
    - Input field + date picker + add button for creating new tasks
    - Display validation error if title is blank or date is missing
    - Swipe-to-delete or delete icon with confirmation dialog
    - Toggle checkbox to change completion status
    - _Requirements: 7.1, 7.2, 7.3, 8.1, 8.2, 8.3, 9.1, 9.2, 10.1, 10.2_

- [x] 2. Phase 2 — ViewModels and Business Logic
  - [x] 2.1 Implement calendar date utility functions
    - Create `getDaysInMonth(yearMonth: YearMonth): List<Int>`
    - Create `getNextMonth(yearMonth: YearMonth): YearMonth`
    - Create `getPreviousMonth(yearMonth: YearMonth): YearMonth`
    - _Requirements: 1.1, 2.1, 2.2_

  - [x]* 2.2 Write property tests for calendar date utilities
    - **Property 1: Days in month correctness** — for any valid YearMonth, getDaysInMonth returns 1..N where N is the correct month length
    - **Property 2: Month navigation round-trip** — nextMonth then previousMonth returns original YearMonth
    - **Validates: Requirements 1.1, 2.1, 2.2**

  - [x] 2.3 Implement event validation function
    - Create `validateEvent(title, date, time): EventValidationResult`
    - Return non-null titleError if title is blank
    - Return non-null dateError if date is null
    - Return non-null timeError if time is null
    - _Requirements: 3.2, 3.3, 3.4, 4.3_

  - [x]* 2.4 Write property test for event validation
    - **Property 5: Event validation rejects blank titles** — for any whitespace-only string, validateEvent returns a non-null titleError
    - **Validates: Requirements 3.2, 4.3**

  - [x] 2.5 Implement CalendarViewModel
    - Hold currentYearMonth as StateFlow
    - Expose daysInMonth derived from date utilities
    - Expose daysWithItems computed from EventRepository.getEventsForDate and TaskRepository.getTasksForDate
    - Methods: nextMonth(), previousMonth()
    - _Requirements: 1.1, 1.3, 2.1, 2.2, 2.3_

  - [x] 2.6 Implement EventViewModel
    - Expose form state (title, date, time, description) and validation errors
    - Method saveEvent(): validate → insert or update via repository
    - Method deleteEvent(): delete via repository
    - Load existing event data in edit mode
    - Set navigation flag on successful save/delete
    - _Requirements: 3.1, 3.6, 4.1, 4.2, 4.4, 5.1_

  - [x] 2.7 Implement TaskViewModel
    - Expose tasks as StateFlow from TaskRepository.getAllTasks()
    - Method addTask(title, date): validate non-blank title and non-null date, then insert with isDone=false
    - Method toggleTask(task): update task with flipped isDone
    - Method deleteTask(task): delete from repository
    - Expose tasksForDate(date) for the day view
    - _Requirements: 7.1, 7.2, 7.3, 8.1, 8.2, 9.1, 10.1_

  - [ ]* 2.8 Write property tests for repository contracts
    - **Property 4: Event creation round-trip** — insert then query by ID returns matching event
    - **Property 8: Events filter correctly by date** — getEventsForDate returns exactly the events with matching date
    - **Property 9: Task creation with default status and date** — insert task results in isDone=false and correct date
    - **Property 10: Task validation rejects blank titles and missing dates** — blank title or null date not inserted
    - **Property 11: Task toggle round-trip** — toggle twice returns original isDone
    - **Property 17: Tasks filter correctly by date** — getTasksForDate returns exactly the tasks with matching date
    - **Validates: Requirements 3.1, 6.1, 7.1, 7.2, 7.3, 8.1, 8.2**

  - [x]* 2.9 Write unit tests for ViewModels
    - Test CalendarViewModel month navigation updates state correctly
    - Test CalendarViewModel daysWithItems includes days with tasks
    - Test EventViewModel validation error display
    - Test EventViewModel successful save navigates back
    - Test TaskViewModel addTask with blank title shows error
    - Test TaskViewModel addTask with missing date shows error
    - Test TaskViewModel toggleTask updates status
    - _Requirements: 2.1, 2.2, 3.2, 7.2, 7.3, 8.1_

- [x] 3. Checkpoint — Phase 1 & 2 verification
  - Ensure all tests pass, ask the user if questions arise.

- [x] 4. Phase 3 — Reminders and Notifications
  - [x] 4.1 Implement ReminderScheduler interface and AlarmManager implementation
    - Define `ReminderScheduler` interface with `scheduleReminder(event)` and `cancelReminder(eventId)`
    - Implement using `AlarmManager.setExactAndAllowWhileIdle()` with PendingIntent
    - Schedule reminder 15 minutes before event start time
    - Handle Android 12+ exact alarm permission check
    - _Requirements: 11.1, 11.2, 11.3_

  - [x] 4.2 Implement ReminderReceiver BroadcastReceiver
    - Create BroadcastReceiver that triggers on alarm
    - Build notification using NotificationCompat.Builder with event title
    - Create notification channel (required for Android 8+)
    - Set PendingIntent on notification tap → open EventFormScreen for the event
    - Handle POST_NOTIFICATIONS permission for Android 13+
    - _Requirements: 12.1, 12.2_

  - [x] 4.3 Implement BootReceiver for rescheduling reminders
    - Register BroadcastReceiver for BOOT_COMPLETED
    - On boot, query all future events from repository and reschedule reminders
    - _Requirements: 12.3_

  - [x] 4.4 Wire ReminderScheduler into event save/update/delete flow
    - NOTE: implemented in `EventViewModel` (scheduleReminder on insert, cancel+reschedule
      on update, cancel on delete) rather than inside the repository — keeps the repository
      a pure data layer. Runtime permissions (POST_NOTIFICATIONS on API 33+,
      SCHEDULE_EXACT_ALARM on API 31+) are requested in `MainActivity`.
    - Call scheduleReminder when a new event is inserted
    - Call cancelReminder + scheduleReminder when event time is updated
    - Call cancelReminder when an event is deleted
    - _Requirements: 11.1, 11.2, 11.3_

  - [ ]* 4.5 Write unit tests for reminder scheduling logic
    - **Property 14: Reminder scheduled for new events** — after insert, scheduler has pending reminder
    - **Property 15: Reminder rescheduled on event time update** — old cancelled, new scheduled
    - **Property 16: Reminder cancelled on event deletion** — no pending reminder after delete
    - **Validates: Requirements 11.1, 11.2, 11.3**

- [x] 5. Checkpoint — Phase 3 verification
  - Ensure all tests pass, ask the user if questions arise.

- [x] 6. Phase 4 — Room Database Integration
  - [x] 6.1 Create Room entities and DAOs
    - Create `EventEntity` with @Entity annotation, mapping to Event data class fields
    - Create `TaskEntity` with @Entity annotation, mapping to Task data class fields (including date)
    - Create `EventDao` with @Insert, @Update, @Delete, @Query methods matching repository interface
    - Create `TaskDao` with @Insert, @Update, @Delete, @Query methods (including getTasksForDate query)
    - _Requirements: 14.1_

  - [x] 6.2 Create CalendarDatabase and migration setup
    - Create `CalendarDatabase` abstract class extending RoomDatabase
    - Define entities list and version
    - Provide abstract dao accessors
    - Create database singleton with Room.databaseBuilder
    - _Requirements: 14.1, 14.2_

  - [x] 6.3 Implement Room-backed repositories
    - Create `RoomEventRepository` implementing `EventRepository` using EventDao
    - Create `RoomTaskRepository` implementing `TaskRepository` using TaskDao
    - Map between Entity and domain model classes
    - Handle database errors with try/catch, propagate as error state
    - _Requirements: 14.1, 14.2, 14.3_

  - [x] 6.4 Replace in-memory repositories with Room repositories
    - Update dependency provision (manual DI or simple singleton) to provide Room repositories
    - Ensure ViewModels receive Room-backed repositories
    - Verify app data persists across restarts
    - _Requirements: 14.1, 14.2_

  - [ ]* 6.5 Write property tests for Room repository implementations
    - **Property 4: Event creation round-trip** — Room insert then query returns matching event
    - **Property 6: Event update persists new values** — update then query returns new values
    - **Property 7: Event deletion removes from repository** — delete then query returns null
    - **Property 12: Task deletion removes from repository** — delete then getAllTasks excludes it
    - **Property 13: Task list completeness** — all inserted tasks appear in getAllTasks
    - **Property 17: Tasks filter correctly by date** — getTasksForDate returns matching tasks only
    - **Validates: Requirements 3.1, 4.2, 5.1, 6.1, 9.1, 10.1, 14.1**

- [x] 7. Final Checkpoint — Full integration verification
  - Ensure all tests pass, ask the user if questions arise.

## Notes

- Tasks marked with `*` are optional and can be skipped for faster MVP
- Each task references specific requirements for traceability
- Checkpoints ensure incremental validation after each phase
- Property tests validate universal correctness properties from the design document
- Unit tests validate specific examples and edge cases
- In-memory repositories are used in Phases 1–3; Room replaces them in Phase 4
- The ReminderScheduler integration in Phase 3 uses a mock/fake in tests to verify scheduling logic without AlarmManager

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1"] },
    { "id": 1, "tasks": ["1.2"] },
    { "id": 2, "tasks": ["1.3", "1.4"] },
    { "id": 3, "tasks": ["1.5", "1.6", "1.7", "1.8"] },
    { "id": 4, "tasks": ["2.1", "2.3"] },
    { "id": 5, "tasks": ["2.2", "2.4", "2.5", "2.6", "2.7"] },
    { "id": 6, "tasks": ["2.8", "2.9"] },
    { "id": 7, "tasks": ["4.1"] },
    { "id": 8, "tasks": ["4.2", "4.3"] },
    { "id": 9, "tasks": ["4.4"] },
    { "id": 10, "tasks": ["4.5"] },
    { "id": 11, "tasks": ["6.1"] },
    { "id": 12, "tasks": ["6.2"] },
    { "id": 13, "tasks": ["6.3"] },
    { "id": 14, "tasks": ["6.4"] },
    { "id": 15, "tasks": ["6.5"] }
  ]
}
```
