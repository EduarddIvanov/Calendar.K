package com.example.calendarapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    // ---- Запити для UI (soft-deleted записи приховані) ----

    @Query("SELECT * FROM tasks WHERE deleted = 0")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE date = :date AND deleted = 0")
    fun getTasksForDate(date: String): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    // ---- Запити для синхронізації ----

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskByIdOnce(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE serverId = :serverId LIMIT 1")
    suspend fun getByServerId(serverId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE serverId IS NULL AND deleted = 0")
    suspend fun getPendingCreate(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE serverId IS NOT NULL AND dirty = 1 AND deleted = 0")
    suspend fun getPendingUpdate(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE deleted = 1")
    suspend fun getPendingDelete(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE serverId IS NOT NULL AND dirty = 0 AND deleted = 0")
    suspend fun getSynced(): List<TaskEntity>

    @Query("UPDATE tasks SET serverId = :serverId WHERE id = :id")
    suspend fun setServerId(id: Long, serverId: Long)

    @Query("UPDATE tasks SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: Long)
}
