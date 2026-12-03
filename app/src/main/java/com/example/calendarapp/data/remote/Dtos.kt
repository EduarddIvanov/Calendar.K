package com.example.calendarapp.data.remote

/** DTO події для обміну з сервером синхронізації (JSON). */
data class EventDto(
    val id: Long? = null,
    val title: String,
    val date: String,        // yyyy-MM-dd
    val time: String,        // HH:mm[:ss]
    val description: String = ""
)

/** DTO задачі для обміну з сервером синхронізації (JSON). */
data class TaskDto(
    val id: Long? = null,
    val title: String,
    val date: String,        // yyyy-MM-dd
    val isDone: Boolean = false
)

/** Державне свято з публічного API Nager.Date (зайві поля ігноруються). */
data class HolidayDto(
    val date: String,        // yyyy-MM-dd
    val localName: String,
    val name: String
)
