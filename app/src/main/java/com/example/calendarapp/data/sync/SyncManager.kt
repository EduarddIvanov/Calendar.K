package com.example.calendarapp.data.sync

import com.example.calendarapp.data.local.EventDao
import com.example.calendarapp.data.local.EventEntity
import com.example.calendarapp.data.local.TaskDao
import com.example.calendarapp.data.local.TaskEntity
import com.example.calendarapp.data.remote.CalendarApi
import com.example.calendarapp.notification.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Двостороння синхронізація Room ↔ сервер.
 *
 * Модель: офлайн-first. UI завжди читає лише Room (Flow); мережа змінює лише Room,
 * а UI оновлюється сам. Синхронізація складається з двох фаз:
 *  1. PUSH — відправка локальних змін: видалення → створення → оновлення;
 *  2. PULL — отримання повного стану сервера та злиття в Room (сервер — джерело істини).
 * Якщо PUSH не вдався (напр., немає мережі), PULL не виконується, щоб не втратити локальні зміни.
 */
class SyncManager(
    private val api: CalendarApi,
    private val eventDao: EventDao,
    private val taskDao: TaskDao,
    private val reminderScheduler: ReminderScheduler
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<SyncState>(SyncState.Idle)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    /** Запускає синхронізацію; одночасно виконується лише один запуск. */
    suspend fun sync() {
        if (!mutex.tryLock()) return // синхронізація вже триває
        try {
            _state.value = SyncState.Syncing
            _state.value = try {
                withContext(Dispatchers.IO) {
                    pushEvents()
                    pushTasks()
                    pullEvents()
                    pullTasks()
                }
                SyncState.Success(LocalTime.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SyncState.Error(e.message ?: e.javaClass.simpleName)
            }
        } finally {
            mutex.unlock()
        }
    }

    // ------------------------------ PUSH ------------------------------

    private suspend fun pushEvents() {
        for (e in eventDao.getPendingDelete()) {
            val serverId = e.serverId
            if (serverId == null) {
                eventDao.deleteEvent(e)
                continue
            }
            val response = api.deleteEvent(serverId)
            if (response.isSuccessful || response.code() == 404) {
                eventDao.deleteEvent(e)
            } else {
                throw IOException("DELETE /events/$serverId: HTTP ${response.code()}")
            }
        }
        for (e in eventDao.getPendingCreate()) {
            val created = api.createEvent(e.toDto())
            eventDao.setServerId(e.id, created.id ?: throw IOException("Server returned no id"))
        }
        for (e in eventDao.getPendingUpdate()) {
            val serverId = e.serverId ?: continue
            try {
                api.updateEvent(serverId, e.toDto())
            } catch (ex: HttpException) {
                if (ex.code() != 404) throw ex
                // На сервері запису вже немає — створюємо його заново
                val created = api.createEvent(e.toDto().copy(id = null))
                eventDao.setServerId(e.id, created.id ?: throw IOException("Server returned no id"))
            }
            eventDao.clearDirty(e.id)
        }
    }

    private suspend fun pushTasks() {
        for (t in taskDao.getPendingDelete()) {
            val serverId = t.serverId
            if (serverId == null) {
                taskDao.deleteTask(t)
                continue
            }
            val response = api.deleteTask(serverId)
            if (response.isSuccessful || response.code() == 404) {
                taskDao.deleteTask(t)
            } else {
                throw IOException("DELETE /tasks/$serverId: HTTP ${response.code()}")
            }
        }
        for (t in taskDao.getPendingCreate()) {
            val created = api.createTask(t.toDto())
            taskDao.setServerId(t.id, created.id ?: throw IOException("Server returned no id"))
        }
        for (t in taskDao.getPendingUpdate()) {
            val serverId = t.serverId ?: continue
            try {
                api.updateTask(serverId, t.toDto())
            } catch (ex: HttpException) {
                if (ex.code() != 404) throw ex
                val created = api.createTask(t.toDto().copy(id = null))
                taskDao.setServerId(t.id, created.id ?: throw IOException("Server returned no id"))
            }
            taskDao.clearDirty(t.id)
        }
    }

    // ------------------------------ PULL ------------------------------

    private suspend fun pullEvents() {
        val remote = api.getEvents()
        val remoteIds = HashSet<Long>()
        for (dto in remote) {
            val serverId = dto.id ?: continue
            remoteIds += serverId
            val local = eventDao.getByServerId(serverId)
            if (local == null) {
                val entity = EventEntity.fromDto(dto)
                val newId = eventDao.insertEvent(entity)
                scheduleIfFuture(entity.copy(id = newId))
            } else if (!local.dirty && !local.deleted) {
                val fresh = EventEntity.fromDto(dto, local.id)
                if (fresh != local) {
                    eventDao.updateEvent(fresh)
                    reminderScheduler.cancelReminder(local.id)
                    scheduleIfFuture(fresh)
                }
            }
        }
        // Записи, яких більше немає на сервері, видаляємо локально
        for (local in eventDao.getSynced()) {
            val serverId = local.serverId ?: continue
            if (serverId !in remoteIds) {
                eventDao.deleteEvent(local)
                reminderScheduler.cancelReminder(local.id)
            }
        }
    }

    private suspend fun pullTasks() {
        val remote = api.getTasks()
        val remoteIds = HashSet<Long>()
        for (dto in remote) {
            val serverId = dto.id ?: continue
            remoteIds += serverId
            val local = taskDao.getByServerId(serverId)
            if (local == null) {
                taskDao.insertTask(TaskEntity.fromDto(dto))
            } else if (!local.dirty && !local.deleted) {
                val fresh = TaskEntity.fromDto(dto, local.id)
                if (fresh != local) taskDao.updateTask(fresh)
            }
        }
        for (local in taskDao.getSynced()) {
            val serverId = local.serverId ?: continue
            if (serverId !in remoteIds) taskDao.deleteTask(local)
        }
    }

    /** Нагадування планується лише для майбутніх подій (інакше планувальник спрацює одразу). */
    private fun scheduleIfFuture(entity: EventEntity) {
        val event = entity.toEvent()
        if (LocalDateTime.of(event.date, event.time).isAfter(LocalDateTime.now())) {
            reminderScheduler.scheduleReminder(event)
        }
    }
}
