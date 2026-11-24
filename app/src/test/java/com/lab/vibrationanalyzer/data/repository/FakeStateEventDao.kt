package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.data.local.dao.StateEventDao
import com.lab.vibrationanalyzer.data.local.entity.StateEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** ЛР7. «Таблиця» state_events у пам'яті для JVM-тестів (поводиться як Room: Flow оновлюється після змін). */
class FakeStateEventDao : StateEventDao {
    val rows = MutableStateFlow<List<StateEventEntity>>(emptyList())
    private var nextId = 1L

    /** Імітація повного диска: поки true, insert кидає [DiskFullException]. */
    var diskFull = false
    /** Скільки ще insert'ів вдадуться, перш ніж диск «заповниться» (null — без обмеження). */
    var insertsBeforeFull: Int? = null

    override suspend fun insert(event: StateEventEntity): Long {
        insertsBeforeFull?.let { left ->
            if (left <= 0) diskFull = true else insertsBeforeFull = left - 1
        }
        if (diskFull) throw DiskFullException()
        val id = nextId++
        rows.value = rows.value + event.copy(id = id)
        return id
    }

    override fun observeLast(limit: Int): Flow<List<StateEventEntity>> =
        rows.map { list -> list.sortedWith(compareByDescending<StateEventEntity> { it.timestamp }.thenByDescending { it.id }).take(limit) }

    override suspend fun getUnsynced(limit: Int) = rows.value.filter { !it.synced }.sortedBy { it.id }.take(limit)

    override fun observeUnsyncedCount(): Flow<Int> = rows.map { list -> list.count { !it.synced } }

    override suspend fun markSynced(ids: List<Long>): Int {
        rows.value = rows.value.map { if (it.id in ids) it.copy(synced = true) else it }
        return ids.size
    }

    override suspend fun incrementAttempts(ids: List<Long>): Int {
        rows.value = rows.value.map { if (it.id in ids) it.copy(syncAttempts = it.syncAttempts + 1) else it }
        return ids.size
    }

    override suspend fun count() = rows.value.size
    override fun observeCount(): Flow<Int> = rows.map { it.size }

    override suspend fun deleteOldestSynced(n: Int): Int {
        val victims = rows.value.filter { it.synced }.sortedBy { it.id }.take(n).map { it.id }.toSet()
        rows.value = rows.value.filterNot { it.id in victims }
        if (victims.isNotEmpty()) diskFull = false   // місце звільнилось
        return victims.size
    }

    override suspend fun deleteOldestOfType(type: String, n: Int): Int {
        val victims = rows.value.filter { it.type == type }.sortedBy { it.id }.take(n).map { it.id }.toSet()
        rows.value = rows.value.filterNot { it.id in victims }
        if (victims.isNotEmpty()) diskFull = false
        return victims.size
    }

    override suspend fun deleteAll(): Int {
        val n = rows.value.size
        rows.value = emptyList()
        return n
    }
}

/** Аналог android.database.sqlite.SQLiteFullException для JVM. */
class DiskFullException : RuntimeException("database or disk is full (code 13 SQLITE_FULL)")
