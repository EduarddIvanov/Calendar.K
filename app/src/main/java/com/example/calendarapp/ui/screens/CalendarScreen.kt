package com.example.calendarapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.calendarapp.data.sync.SyncState
import com.example.calendarapp.viewmodel.CalendarViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onDayClick: (LocalDate) -> Unit
) {
    val currentYearMonth by viewModel.currentYearMonth.collectAsState()
    val daysInMonth by viewModel.daysInMonth.collectAsState(initial = emptyList())
    val daysWithItems by viewModel.daysWithItems.collectAsState(initial = emptySet())

    val syncState by viewModel.syncState.collectAsState()
    val holidays by viewModel.holidays.collectAsState()
    val firstDayOfWeek = currentYearMonth.atDay(1).dayOfWeek
    val offset = firstDayOfWeek.value - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Sync status + manual sync button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusText = when (val s = syncState) {
                is SyncState.Idle -> ""
                is SyncState.Syncing -> "Синхронізація…"
                is SyncState.Success -> "Синхронізовано о ${s.at.format(DateTimeFormatter.ofPattern("HH:mm"))}"
                is SyncState.Error -> "Сервер недоступний (працюємо офлайн)"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (syncState is SyncState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            IconButton(
                onClick = { viewModel.syncNow() },
                enabled = syncState !is SyncState.Syncing
            ) {
                Icon(Icons.Filled.Sync, contentDescription = "Синхронізувати")
            }
        }
        // Month/Year header with navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.previousMonth() }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Попередній місяць"
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${
                        currentYearMonth.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale("uk"))
                            .ifBlank { currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale("uk")) }
                    } ${currentYearMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (currentYearMonth != YearMonth.now()) {
                    TextButton(
                        onClick = { viewModel.goToToday() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            Icons.Filled.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "Сьогодні",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            IconButton(onClick = { viewModel.nextMonth() }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Наступний місяць"
                )
            }
        }

        // Day-of-week headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            val daysOfWeek = listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            )
            daysOfWeek.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale("uk")).uppercase(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Calendar grid
        val gridItems = buildList {
            repeat(offset) { add(0) }
            addAll(daysInMonth)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(gridItems) { day ->
                if (day == 0) {
                    Box(modifier = Modifier.aspectRatio(1f))
                } else {
                    val today = LocalDate.now()
                    val isToday = currentYearMonth.atDay(day) == today
                    val hasItems = day in daysWithItems
                    val isHoliday = currentYearMonth.atDay(day) in holidays

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .then(
                                if (isToday) Modifier.background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    CircleShape
                                ) else Modifier
                            )
                            .clickable {
                                onDayClick(currentYearMonth.atDay(day))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isHoliday) {
                                    MaterialTheme.colorScheme.error
                                } else if (isToday) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (hasItems) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
