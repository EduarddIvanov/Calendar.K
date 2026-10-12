package com.example.calendarapp.ui.navigation

sealed class Screen(val route: String) {
    object Calendar : Screen("calendar")
    object Tasks : Screen("tasks")
    object DayEvents : Screen("day/{date}") {
        fun createRoute(date: String) = "day/$date"
    }
    object EventForm : Screen("event/{id}") {
        fun createRoute(id: Long) = "event/$id"
        fun createNewRoute(date: String) = "event/0?date=$date"
    }
}
