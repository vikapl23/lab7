package com.lab.vibrationanalyzer.testutil

import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import com.lab.vibrationanalyzer.domain.repository.SensorRecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Таблиця sensor_records у пам'яті. */
class FakeSensorRecordRepository(initial: List<SensorRecord> = emptyList()) : SensorRecordRepository {
    val rows = MutableStateFlow(initial)
    var failSave: Throwable? = null
    var failClear: Throwable? = null
    var failDeleteOld: Throwable? = null
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override suspend fun save(value: Float, actionTriggered: Boolean, timestampMs: Long): Long {
        failSave?.let { throw it }
        val id = nextId++
        rows.value = rows.value + SensorRecord(id, timestampMs, value, actionTriggered)
        return id
    }

    override fun observeLast(limit: Int): Flow<List<SensorRecord>> = rows.map { it.takeLast(limit) }
    override fun observeSince(sinceMs: Long): Flow<List<SensorRecord>> =
        rows.map { list -> list.filter { it.timestamp > sinceMs } }
    override fun observeTriggered(limit: Int): Flow<List<SensorRecord>> =
        rows.map { list -> list.filter { it.actionTriggered }.takeLast(limit) }
    override fun observeStats(sinceMs: Long): Flow<RecordStats> = rows.map { all ->
        val list = all.filter { it.timestamp > sinceMs }
        if (list.isEmpty()) RecordStats.EMPTY
        else RecordStats(list.size, list.map { it.sensorValue }.average().toFloat(),
            list.maxOf { it.sensorValue }, list.count { it.actionTriggered })
    }
    override fun observeCount(): Flow<Int> = rows.map { it.size }

    override suspend fun deleteOlderThan(retentionMs: Long, nowMs: Long): Int {
        failDeleteOld?.let { throw it }
        val before = rows.value.size
        rows.value = rows.value.filter { it.timestamp >= nowMs - retentionMs }
        return before - rows.value.size
    }

    override suspend fun deleteOldest(n: Int): Int {
        val before = rows.value.size
        rows.value = rows.value.drop(n)
        return before - rows.value.size
    }

    override suspend fun clear(): Int {
        failClear?.let { throw it }
        val n = rows.value.size
        rows.value = emptyList()
        return n
    }
}
