package com.lab.vibrationanalyzer.data.local.dao

import com.lab.vibrationanalyzer.data.local.entity.StateEventEntity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * ЛР7. DAO журналу подій (таблиця `state_events`). Використовується трьома частинами системи:
 *  - SmartSystemOrchestrator пише події (insert);
 *  - Dashboard показує останні 5 (observeLast);
 *  - EventSyncManager бере чергу на відправку (getUnsynced) і позначає відправлені (markSynced).
 */
@Dao
interface StateEventDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: StateEventEntity): Long

    /** Останні [limit] подій, найновіші зверху (Dashboard: «Останні 5 записів із БД»). */
    @Query("SELECT * FROM state_events ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeLast(limit: Int): Flow<List<StateEventEntity>>

    /** Черга Outbox: найстаріші несинхронізовані події (порядок у хмарі = порядок подій). */
    @Query("SELECT * FROM state_events WHERE synced = 0 ORDER BY id ASC LIMIT :limit")
    suspend fun getUnsynced(limit: Int): List<StateEventEntity>

    /** Скільки подій чекає на відправку — «живий» лічильник для Dashboard. */
    @Query("SELECT COUNT(*) FROM state_events WHERE synced = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("UPDATE state_events SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>): Int

    @Query("UPDATE state_events SET syncAttempts = syncAttempts + 1 WHERE id IN (:ids)")
    suspend fun incrementAttempts(ids: List<Long>): Int

    @Query("SELECT COUNT(*) FROM state_events")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM state_events")
    fun observeCount(): Flow<Int>

    /** Ротація: видалити [n] найстаріших УЖЕ відправлених подій (несинхронізовані не чіпаємо). */
    @Query(
        "DELETE FROM state_events WHERE id IN " +
            "(SELECT id FROM state_events WHERE synced = 1 ORDER BY id ASC LIMIT :n)"
    )
    suspend fun deleteOldestSynced(n: Int): Int

    /**
     * Аварійне прибирання при переповненні пам'яті: видалити [n] найстаріших подій типу [type]
     * (спершу «пульс» — він найменш цінний), навіть якщо вони ще не в хмарі.
     */
    @Query(
        "DELETE FROM state_events WHERE id IN " +
            "(SELECT id FROM state_events WHERE type = :type ORDER BY id ASC LIMIT :n)"
    )
    suspend fun deleteOldestOfType(type: String, n: Int): Int

    @Query("DELETE FROM state_events")
    suspend fun deleteAll(): Int
}
