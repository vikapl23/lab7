package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.domain.model.StorageHealth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * ЛР7. Журнал подій (таблиця state_events): запис подій оркестратора, черга на відправку
 * в хмару (Outbox) і захист від переповнення пам'яті.
 */
interface StateEventRepository : EventLog, EventOutbox {
    val storage: StateFlow<StorageHealth>
    /** Профілактичне прибирання. Повертає кількість видалених рядків. */
    suspend fun cleanup(): Int
    fun observeLast(limit: Int): Flow<List<StateEvent>>
    fun observeCount(): Flow<Int>
    suspend fun clear(): Int
}
