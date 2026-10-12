package com.example.calendarapp.data.model

import java.time.LocalDate
import java.time.LocalTime

data class Event(
    val id: Long = 0,
    val title: String,
    val date: LocalDate,
    val time: LocalTime,
    val description: String = ""
)
