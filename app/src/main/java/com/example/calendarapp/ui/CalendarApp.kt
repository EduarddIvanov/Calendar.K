package com.example.calendarapp.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.calendarapp.CalendarApplication
import com.example.calendarapp.data.repository.EventRepository
import com.example.calendarapp.data.repository.TaskRepository
import com.example.calendarapp.notification.ReminderScheduler
import com.example.calendarapp.ui.navigation.Screen
import com.example.calendarapp.ui.screens.CalendarScreen
import com.example.calendarapp.ui.screens.DayEventsScreen
import com.example.calendarapp.ui.screens.EventFormScreen
import com.example.calendarapp.ui.screens.TaskListScreen
import com.example.calendarapp.viewmodel.CalendarViewModel
import com.example.calendarapp.viewmodel.EventViewModel
import com.example.calendarapp.viewmodel.TaskViewModel

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val screen: Screen
)

@Composable
fun CalendarApp() {
    val navController = rememberNavController()

    // Get dependencies from Application class
    val context = LocalContext.current
    val app = context.applicationContext as CalendarApplication
    val eventRepository: EventRepository = app.eventRepository
    val taskRepository: TaskRepository = app.taskRepository
    val reminderScheduler: ReminderScheduler = app.reminderScheduler

    // Shared ViewModels
    val calendarViewModel: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(
            eventRepository, taskRepository, app.syncManager, app.holidayRepository
        )
    )
    val taskViewModel: TaskViewModel = viewModel(
        factory = TaskViewModel.Factory(taskRepository)
    )

    val holidays by calendarViewModel.holidays.collectAsState()

    val bottomNavItems = listOf(
        BottomNavItem("Календар", Icons.Default.CalendarMonth, Screen.Calendar),
        BottomNavItem("Задачі", Icons.Default.CheckBox, Screen.Tasks)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route in listOf(
        Screen.Calendar.route,
        Screen.Tasks.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = currentDestination?.hierarchy?.any {
                                it.route == item.screen.route
                            } == true,
                            onClick = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Calendar.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Calendar.route) {
                CalendarScreen(
                    viewModel = calendarViewModel,
                    onDayClick = { date ->
                        navController.navigate(Screen.DayEvents.createRoute(date.toString()))
                    }
                )
            }

            composable(Screen.Tasks.route) {
                TaskListScreen(viewModel = taskViewModel)
            }

            composable(
                route = "day/{date}",
                arguments = listOf(navArgument("date") { type = NavType.StringType })
            ) { backStackEntry ->
                val dateStr = backStackEntry.arguments?.getString("date") ?: ""
                DayEventsScreen(
                    dateString = dateStr,
                    holidayName = runCatching { holidays[java.time.LocalDate.parse(dateStr)] }.getOrNull(),
                    eventRepository = eventRepository,
                    taskViewModel = taskViewModel,
                    onEventClick = { eventId ->
                        navController.navigate(Screen.EventForm.createRoute(eventId))
                    },
                    onAddEventClick = {
                        navController.navigate(Screen.EventForm.createNewRoute(dateStr))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "event/{id}?date={date}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("date") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getLong("id") ?: 0L
                val dateStr = backStackEntry.arguments?.getString("date") ?: ""

                val eventViewModel: EventViewModel = viewModel(
                    factory = EventViewModel.Factory(eventRepository, reminderScheduler, eventId, dateStr)
                )

                EventFormScreen(
                    viewModel = eventViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
