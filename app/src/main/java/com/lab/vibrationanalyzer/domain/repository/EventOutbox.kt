package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.StateEvent
import kotlinx.coroutines.flow.Flow

/** ЛР7. Черга подій на відправку (Outbox). Інтерфейс — щоб EventSyncManager тестувався з фейком. */
interface EventOutbox {
    fun observeUnsyncedCount(): Flow<Int>
    suspend fun unsynced(limit: Int): List<StateEvent>
    suspend fun markSynced(ids: List<Long>)
    suspend fun markFailed(ids: List<Long>)
}
