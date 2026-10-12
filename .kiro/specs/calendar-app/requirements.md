# Requirements Document

## Introduction

A simple Android calendar mobile application built as a course work project using Kotlin and Jetpack Compose. The application provides a monthly calendar view, event management (create, edit, delete), a task list with completion tracking and date binding to the calendar, and local push notification reminders (15 minutes before an event). Development follows a phased approach: all data is stored in-memory initially, and Room database persistence is added at the final stage. The app is a single-module monolithic project and does not integrate with external calendar services. UI follows Material 3 design guidelines.

## Glossary

- **Calendar_App**: The Android calendar mobile application as a whole
- **Calendar_View**: The monthly grid screen displaying days of a selected month
- **Event**: A user-created calendar entry consisting of a title, date, time, and description
- **Task**: A user-created to-do item with a title, an assigned date, and a completion status (done or not done). Tasks are displayed on their assigned date in the Calendar_View alongside Events.
- **Reminder**: A local push notification triggered 15 minutes before a scheduled event
- **Data_Repository**: The data access layer responsible for storing and retrieving events and tasks. Initially implemented as an in-memory store; Room database is added as the final development step.
- **Navigation_Controller**: The component responsible for routing between screens using Navigation Compose
- **Notification_Service**: The component responsible for scheduling and delivering local push notifications via AlarmManager and NotificationCompat
- **User**: The person interacting with the Calendar_App on an Android device

## Requirements

### Requirement 1: Monthly Calendar View Display

**User Story:** As a User, I want to see a monthly calendar grid, so that I can view all days in the selected month at a glance.

#### Acceptance Criteria

1. WHEN the Calendar_View screen is opened, THE Calendar_App SHALL display a grid of all days for the current month with day numbers visible.
2. WHEN the Calendar_View screen is opened, THE Calendar_App SHALL display the name of the currently selected month and year as a header.
3. WHEN a day in the Calendar_View contains one or more Events or Tasks, THE Calendar_App SHALL display a visual indicator on that day cell.
4. THE Calendar_App SHALL display day-of-week headers (Monday through Sunday) above the calendar grid.

### Requirement 2: Month Navigation

**User Story:** As a User, I want to switch between months, so that I can view events and days in past or future months.

#### Acceptance Criteria

1. WHEN the User taps the "next month" control, THE Calendar_App SHALL display the calendar grid for the following month.
2. WHEN the User taps the "previous month" control, THE Calendar_App SHALL display the calendar grid for the preceding month.
3. WHEN the month changes, THE Calendar_App SHALL update the month and year header to reflect the newly selected month.

### Requirement 3: Event Creation

**User Story:** As a User, I want to create a new event, so that I can record upcoming activities on specific dates and times.

#### Acceptance Criteria

1. WHEN the User submits the event creation form with a valid title, date, and time, THE Calendar_App SHALL save the new Event to the Data_Repository.
2. WHEN the User submits the event creation form without a title, THE Calendar_App SHALL display a validation error message indicating that the title is required.
3. WHEN the User submits the event creation form without a date, THE Calendar_App SHALL display a validation error message indicating that the date is required.
4. WHEN the User submits the event creation form without a time, THE Calendar_App SHALL display a validation error message indicating that the time is required.
5. THE Calendar_App SHALL allow the User to enter an optional description when creating an Event.
6. WHEN a new Event is successfully saved, THE Calendar_App SHALL navigate the User back to the previous screen.

### Requirement 4: Event Editing

**User Story:** As a User, I want to edit an existing event, so that I can update event details when plans change.

#### Acceptance Criteria

1. WHEN the User opens an existing Event for editing, THE Calendar_App SHALL pre-populate the form fields with the current Event title, date, time, and description.
2. WHEN the User submits the edited event form with valid data, THE Calendar_App SHALL update the Event in the Data_Repository with the new values.
3. WHEN the User submits the edited event form without a title, THE Calendar_App SHALL display a validation error message indicating that the title is required.
4. WHEN an Event is successfully updated, THE Calendar_App SHALL navigate the User back to the previous screen.

### Requirement 5: Event Deletion

**User Story:** As a User, I want to delete an event, so that I can remove events that are no longer relevant.

#### Acceptance Criteria

1. WHEN the User confirms deletion of an Event, THE Calendar_App SHALL remove the Event from the Data_Repository.
2. WHEN the User requests to delete an Event, THE Calendar_App SHALL display a confirmation dialog before performing the deletion.
3. WHEN an Event is successfully deleted, THE Calendar_App SHALL navigate the User back to the previous screen.

### Requirement 6: Event List for a Selected Day

**User Story:** As a User, I want to see all events and tasks for a selected day, so that I can review my schedule for that day.

#### Acceptance Criteria

1. WHEN the User taps a day cell in the Calendar_View, THE Calendar_App SHALL navigate to a screen displaying all Events and Tasks scheduled for the selected date.
2. WHEN no Events or Tasks exist for the selected date, THE Calendar_App SHALL display an empty state message indicating no events or tasks for that day.
3. WHEN the User taps an Event in the day list, THE Calendar_App SHALL navigate to the Event detail or edit screen.
4. WHEN the User taps a Task in the day list, THE Calendar_App SHALL allow toggling the Task completion status directly.

### Requirement 7: Task Creation

**User Story:** As a User, I want to create tasks assigned to a specific date, so that I can track my to-do items on the calendar alongside events.

#### Acceptance Criteria

1. WHEN the User submits the task creation form with a valid title and date, THE Calendar_App SHALL save the new Task to the Data_Repository with a completion status of "not done".
2. WHEN the User submits the task creation form without a title, THE Calendar_App SHALL display a validation error message indicating that the title is required.
3. WHEN the User submits the task creation form without a date, THE Calendar_App SHALL display a validation error message indicating that the date is required.

### Requirement 8: Task Completion Toggle

**User Story:** As a User, I want to mark tasks as done or not done, so that I can track my progress on to-do items.

#### Acceptance Criteria

1. WHEN the User taps the checkbox of a Task with status "not done", THE Calendar_App SHALL update the Task status to "done" in the Data_Repository.
2. WHEN the User taps the checkbox of a Task with status "done", THE Calendar_App SHALL update the Task status to "not done" in the Data_Repository.
3. WHEN a Task status changes, THE Calendar_App SHALL visually reflect the updated status immediately in the task list.

### Requirement 9: Task Deletion

**User Story:** As a User, I want to delete a task, so that I can remove tasks that are no longer needed.

#### Acceptance Criteria

1. WHEN the User confirms deletion of a Task, THE Calendar_App SHALL remove the Task from the Data_Repository.
2. WHEN the User requests to delete a Task, THE Calendar_App SHALL display a confirmation dialog before performing the deletion.

### Requirement 10: Task List Display

**User Story:** As a User, I want to see all my tasks in one list, so that I can quickly review what needs to be done.

#### Acceptance Criteria

1. WHEN the User navigates to the tasks screen, THE Calendar_App SHALL display all Tasks from the Data_Repository as a scrollable list with checkboxes, grouped or sorted by date.
2. THE Calendar_App SHALL display each Task with its title, assigned date, and current completion status in the task list.

### Requirement 11: Event Reminder Scheduling

**User Story:** As a User, I want to receive a reminder notification 15 minutes before an event, so that I do not miss upcoming activities.

#### Acceptance Criteria

1. WHEN a new Event is saved to the Data_Repository, THE Notification_Service SHALL schedule a local push notification to be delivered 15 minutes before the Event start time.
2. WHEN an Event date or time is updated, THE Notification_Service SHALL cancel the previously scheduled reminder and schedule a new reminder 15 minutes before the updated Event time.
3. WHEN an Event is deleted, THE Notification_Service SHALL cancel the scheduled reminder for the deleted Event.
4. IF the Event start time is less than 15 minutes away at the moment of creation, THE Notification_Service SHALL schedule the reminder for immediate delivery.

### Requirement 12: Reminder Notification Delivery

**User Story:** As a User, I want the reminder notification to appear on my device, so that I am alerted about upcoming events even when the app is not open.

#### Acceptance Criteria

1. WHEN the scheduled reminder time arrives, THE Notification_Service SHALL deliver a local push notification displaying the Event title.
2. WHEN the User taps the delivered notification, THE Calendar_App SHALL open and navigate to the corresponding Event detail screen.
3. IF the device is restarted before the scheduled reminder time, THEN THE Notification_Service SHALL re-schedule all pending reminders after device boot completes.

### Requirement 13: Screen Navigation

**User Story:** As a User, I want to navigate between different sections of the app, so that I can access the calendar, events, and tasks easily.

#### Acceptance Criteria

1. THE Calendar_App SHALL provide a bottom navigation bar with entries for the Calendar_View screen and the Tasks screen.
2. WHEN the User taps a bottom navigation entry, THE Navigation_Controller SHALL navigate to the corresponding screen.
3. THE Calendar_App SHALL provide a back navigation mechanism to return to the previous screen from any detail or form screen.

### Requirement 14: Local Data Persistence

**User Story:** As a User, I want my events and tasks to be saved on my device, so that data is not lost when I close or restart the app.

#### Acceptance Criteria

1. THE Data_Repository SHALL initially store all Events and Tasks in-memory for rapid development and testing.
2. THE Data_Repository SHALL be designed with a repository interface so that the in-memory implementation can be replaced with Room database persistence at a later stage.
3. WHEN Room database is integrated, THE Data_Repository SHALL persist all Events and Tasks in the local Room database on the device.
4. WHEN the Calendar_App is restarted with Room enabled, THE Data_Repository SHALL load all previously saved Events and Tasks from the Room database.
5. IF the Room database operation fails, THEN THE Calendar_App SHALL display an error message to the User indicating that data could not be saved or loaded.

### Requirement 15: Technology Stack and Architecture

**User Story:** As a User, I want the app to run on Android 7.0 and above, so that the app is accessible on a wide range of devices.

#### Acceptance Criteria

1. THE Calendar_App SHALL set a minimum SDK level of 24 (Android 7.0).
2. THE Calendar_App SHALL be written in Kotlin.
3. THE Calendar_App SHALL use Jetpack Compose with Material 3 for all user interface rendering.
4. THE Calendar_App SHALL use MVVM architecture with ViewModel and Repository pattern for separation of concerns.
5. THE Calendar_App SHALL be structured as a single-module monolithic project.
