package com.example.calendarapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calendarapp.data.model.Task
import java.time.LocalDate

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: String,      // ISO format: yyyy-MM-dd
    val isDone: Boolean = false
) {
    fun toTask(): Task = Task(
        id = id,
        title = title,
        date = LocalDate.parse(date),
        isDone = isDone
    )

    companion object {
        fun fromTask(task: Task): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            date = task.date.toString(),
            isDone = task.isDone
        )
    }
}
