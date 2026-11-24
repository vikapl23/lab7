package com.lab.vibrationanalyzer.data.repository

import kotlinx.coroutines.flow.map

import com.lab.vibrationanalyzer.domain.repository.StateEventRepository

import com.lab.vibrationanalyzer.domain.model.StorageMode

import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.domain.model.EventType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Питання захисту: «Що буде, якщо закінчиться місце для БД?» */
@OptIn(ExperimentalCoroutinesApi::class)
class StateEventRepositoryTest {

    private fun event(i: Int, type: EventType = EventType.STATUS, synced: Boolean = false) = StateEvent(
        timestamp = i.toLong(), type = type.name, status = "NORMAL", rms = 0f, message = "e$i", synced = synced
    )

    private fun repo(dao: FakeStateEventDao, dispatcher: kotlinx.coroutines.CoroutineDispatcher, maxRows: Int = 10_000, extra: suspend () -> Int = { 0 }) =
        StateEventRepository(
            dao = dao, ioDispatcher = dispatcher, maxRows = maxRows, trimEvery = 1,
            isDiskFull = { it is DiskFullException }, extraCleanup = extra
        )

    @Test
    fun normalInsertGoesToDb() = runTest {
        val dao = FakeStateEventDao()
        val r = repo(dao, StandardTestDispatcher(testScheduler))
        assertEquals(1L, r.log(event(1)))
        assertEquals(StorageMode.OK, r.storage.value.mode)
        assertEquals(1, r.observeUnsyncedCount().first())
    }

    @Test
    fun diskFullTriggersCleanupOfSyncedAndHeartbeatThenRetries() = runTest {
        val dao = FakeStateEventDao()
        val r = repo(dao, StandardTestDispatcher(testScheduler))
        r.log(event(1, synced = true))
        r.log(event(2, EventType.HEARTBEAT))
        r.log(event(3, EventType.CRITICAL))
        dao.diskFull = true

        val id = r.log(event(4, EventType.RULE))

        assertTrue("подію записано після прибирання", id != null && id > 0)
        assertEquals(StorageMode.CLEANED, r.storage.value.mode)
        val types = dao.rows.value.map { it.type }
        assertTrue("критична подія збережена", EventType.CRITICAL.name in types)
        assertTrue("нова подія збережена", EventType.RULE.name in types)
        assertTrue("пульс видалено", EventType.HEARTBEAT.name !in types)
    }

    @Test
    fun whenNothingCanBeFreedEventsWaitInRamAndAreFlushedLater() = runTest {
        val dao = FakeStateEventDao()
        val r = repo(dao, StandardTestDispatcher(testScheduler))
        r.log(event(1, EventType.CRITICAL))
        dao.diskFull = true

        assertEquals(-1L, r.log(event(2, EventType.RULE)))
        assertEquals(-1L, r.log(event(3, EventType.RULE)))
        assertEquals(StorageMode.MEMORY_FALLBACK, r.storage.value.mode)
        assertEquals(2, r.storage.value.inMemory)

        dao.diskFull = false                       // користувач звільнив місце
        r.log(event(4, EventType.STATUS))
        assertEquals(StorageMode.OK, r.storage.value.mode)
        assertEquals(listOf("e1", "e2", "e3", "e4"), dao.rows.value.map { it.message })   // порядок збережено
    }

    @Test
    fun ramBufferIsBounded() = runTest {
        val dao = FakeStateEventDao().apply { diskFull = true }
        val r = StateEventRepository(dao, StandardTestDispatcher(testScheduler), memoryLimit = 3, isDiskFull = { it is DiskFullException })
        repeat(10) { r.log(event(it)) }
        assertEquals(3, r.storage.value.inMemory)
    }

    @Test
    fun rotationDeletesOnlySyncedEvents() = runTest {
        val dao = FakeStateEventDao()
        val r = repo(dao, StandardTestDispatcher(testScheduler), maxRows = 3)
        r.log(event(1, synced = true))
        r.log(event(2, synced = true))
        r.log(event(3))
        r.log(event(4))
        r.log(event(5))
        assertEquals(listOf("e3", "e4", "e5"), dao.rows.value.map { it.message })
    }

    @Test
    fun extraCleanupIsCalledOnDiskFull() = runTest {
        val dao = FakeStateEventDao()
        var called = false
        val r = repo(dao, StandardTestDispatcher(testScheduler)) { called = true; 0 }
        dao.diskFull = true
        r.log(event(1))
        assertTrue(called)
    }
}
