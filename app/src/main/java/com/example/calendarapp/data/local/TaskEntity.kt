package com.example.calendarapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calendarapp.data.model.Task
import com.example.calendarapp.data.remote.TaskDto
import java.time.LocalDate

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: String,      // ISO format: yyyy-MM-dd
    val isDone: Boolean = false,
    /** Ідентифікатор запису на сервері; null — запис ще не відправлено. */
    val serverId: Long? = null,
    /** true — запис змінено локально після останньої синхронізації. */
    @ColumnInfo(defaultValue = "0")
    val dirty: Boolean = false,
    /** true — запис видалено локально, видалення ще не передано на сервер (soft delete). */
    @ColumnInfo(defaultValue = "0")
    val deleted: Boolean = false
) {
    fun toTask(): Task = Task(
        id = id,
        title = title,
        date = LocalDate.parse(date),
        isDone = isDone
    )

    fun toDto(): TaskDto = TaskDto(
        id = serverId,
        title = title,
        date = date,
        isDone = isDone
    )

    companion object {
        fun fromTask(task: Task): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            date = task.date.toString(),
            isDone = task.isDone
        )

        /** Створює локальний запис із відповіді сервера. */
        fun fromDto(dto: TaskDto, localId: Long = 0): TaskEntity = TaskEntity(
            id = localId,
            title = dto.title,
            date = LocalDate.parse(dto.date).toString(),
            isDone = dto.isDone,
            serverId = dto.id
        )
    }
}
