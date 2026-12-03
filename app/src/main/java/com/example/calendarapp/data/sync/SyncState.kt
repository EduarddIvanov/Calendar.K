package com.example.calendarapp.data.sync

/** Стан синхронізації для відображення в UI. */
sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Success(val at: java.time.LocalTime) : SyncState
    data class Error(val message: String) : SyncState
}
