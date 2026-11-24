package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import kotlinx.coroutines.flow.Flow

/** ЛР5. Історія вимірів для графіка «Аналітика». Реалізація — data.repository.SensorRecordRepositoryImpl (Room). */
interface SensorRecordRepository {
    /** Зберегти один вимір. Повертає id нового рядка. */
    suspend fun save(value: Float, actionTriggered: Boolean, timestampMs: Long): Long
    /** Останні [limit] записів, від старих до нових. */
    fun observeLast(limit: Int): Flow<List<SensorRecord>>
    /** Записи, новіші за [sinceMs]. */
    fun observeSince(sinceMs: Long): Flow<List<SensorRecord>>
    /** Останні [limit] спрацювань актуатора. */
    fun observeTriggered(limit: Int): Flow<List<SensorRecord>>
    fun observeStats(sinceMs: Long): Flow<RecordStats>
    fun observeCount(): Flow<Int>
    /** Видалити записи, старші за [retentionMs]. */
    suspend fun deleteOlderThan(retentionMs: Long, nowMs: Long = System.currentTimeMillis()): Int
    /** Видалити [n] найстаріших записів (аварійне звільнення пам'яті). */
    suspend fun deleteOldest(n: Int): Int
    suspend fun clear(): Int
}
