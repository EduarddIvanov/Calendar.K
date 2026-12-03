package com.example.calendarapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    // ---- Запити для UI (soft-deleted записи приховані) ----

    @Query("SELECT * FROM events WHERE deleted = 0")
    fun getAllEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE date = :date AND deleted = 0")
    fun getEventsForDate(date: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id AND deleted = 0")
    fun getEventById(id: Long): Flow<EventEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    // ---- Запити для синхронізації ----

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventByIdOnce(id: Long): EventEntity?

    @Query("SELECT * FROM events WHERE serverId = :serverId LIMIT 1")
    suspend fun getByServerId(serverId: Long): EventEntity?

    /** Нові локальні записи, яких ще немає на сервері. */
    @Query("SELECT * FROM events WHERE serverId IS NULL AND deleted = 0")
    suspend fun getPendingCreate(): List<EventEntity>

    /** Записи, змінені локально після останньої синхронізації. */
    @Query("SELECT * FROM events WHERE serverId IS NOT NULL AND dirty = 1 AND deleted = 0")
    suspend fun getPendingUpdate(): List<EventEntity>

    /** Записи, видалені локально, але ще не видалені на сервері. */
    @Query("SELECT * FROM events WHERE deleted = 1")
    suspend fun getPendingDelete(): List<EventEntity>

    /** Записи, повністю синхронізовані з сервером. */
    @Query("SELECT * FROM events WHERE serverId IS NOT NULL AND dirty = 0 AND deleted = 0")
    suspend fun getSynced(): List<EventEntity>

    @Query("UPDATE events SET serverId = :serverId WHERE id = :id")
    suspend fun setServerId(id: Long, serverId: Long)

    @Query("UPDATE events SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: Long)
}
