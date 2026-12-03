package com.example.calendarapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calendarapp.data.model.Event
import com.example.calendarapp.data.remote.EventDto
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: String,      // ISO format: yyyy-MM-dd
    val time: String,      // ISO format: HH:mm
    val description: String = "",
    /** Ідентифікатор запису на сервері; null — запис ще не відправлено. */
    val serverId: Long? = null,
    /** true — запис змінено локально після останньої синхронізації. */
    @ColumnInfo(defaultValue = "0")
    val dirty: Boolean = false,
    /** true — запис видалено локально, видалення ще не передано на сервер (soft delete). */
    @ColumnInfo(defaultValue = "0")
    val deleted: Boolean = false
) {
    fun toEvent(): Event = Event(
        id = id,
        title = title,
        date = LocalDate.parse(date),
        time = LocalTime.parse(time),
        description = description
    )

    fun toDto(): EventDto = EventDto(
        id = serverId,
        title = title,
        date = date,
        time = time,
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

        /** Створює локальний запис із відповіді сервера (час нормалізується до HH:mm). */
        fun fromDto(dto: EventDto, localId: Long = 0): EventEntity = EventEntity(
            id = localId,
            title = dto.title,
            date = LocalDate.parse(dto.date).toString(),
            time = LocalTime.parse(dto.time).toString(),
            description = dto.description,
            serverId = dto.id
        )
    }
}
