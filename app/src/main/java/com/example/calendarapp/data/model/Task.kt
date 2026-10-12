package com.example.calendarapp.data.model

import java.time.LocalDate

data class Task(
    val id: Long = 0,
    val title: String,
    val date: LocalDate,
    val isDone: Boolean = false
)
