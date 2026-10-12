package com.example.calendarapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calendarapp.data.model.Event
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: String,      // ISO format: yyyy-MM-dd
    val time: String,      // ISO format: HH:mm
    val description: String = ""
) {
    fun toEvent(): Event = Event(
        id = id,
        title = title,
        date = LocalDate.parse(date),
        time = LocalTime.parse(time),
        description = description
    )

    companion object {
        fun fromEvent(event: Event): EventEntity = EventEntity(
            id = event.id,
            title = event.title,
            date = event.date.toString(),
            time = event.time.toString(),
            description = event.description
        )
    }
}
