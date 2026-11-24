package com.lab.vibrationanalyzer.data.sync

import com.lab.vibrationanalyzer.data.remote.source.EventReport
import com.lab.vibrationanalyzer.data.remote.source.IEventUploader
import com.lab.vibrationanalyzer.data.repository.FakeStateEventDao
import com.lab.vibrationanalyzer.data.repository.StateEventRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.model.DeviceStatusReport
import com.lab.vibrationanalyzer.domain.model.StateEvent
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Сценарій «Втрата зв'язку»: дані накопичуються в БД і відправляються після відновлення мережі. */
@OptIn(ExperimentalCoroutinesApi::class)
class EventSyncManagerTest {

    private class FakeNetwork(online: Boolean) : INetworkMonitor {
        override val isOnline = MutableStateFlow(online)
    }

    private class FakeUploader : IEventUploader {
        override val backendName = "fake"
        override val endpoint = "fake://"
        val batches = mutableListOf<List<EventReport>>()
        var failuresLeft = 0
        override suspend fun uploadBatch(events: List<EventReport>, status: DeviceStatusReport?) {
            if (failuresLeft > 0) {
                failuresLeft--
                throw IOException("HTTP 503")
            }
            batches += events
        }
    }

    private fun event(i: Int) = StateEvent(timestamp = i.toLong(), type = "STATUS", status = "NORMAL", rms = 0f, message = "e$i")

    @Test
    fun offlineEventsAccumulateAndAreSentInOrderWhenNetworkReturns() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeStateEventDao()
        val repo = StateEventRepositoryImpl(dao, dispatcher)
        val network = FakeNetwork(online = false)
        val uploader = FakeUploader()
        val sync = EventSyncManager(repo, uploader, network, "vibro-15", backgroundScope, clock = { 0L }, batchSize = 20)
        sync.start()

        repeat(5) { repo.log(event(it)) }        // Wi-Fi вимкнено
        runCurrent()
        assertTrue("офлайн нічого не відправлено", uploader.batches.isEmpty())
        assertEquals(5, sync.state.value.pending)

        network.isOnline.value = true            // Wi-Fi увімкнено
        runCurrent()

        assertEquals(1, uploader.batches.size)   // одна пачка
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), uploader.batches.single().map { it.localId })
        assertEquals(0, dao.rows.value.count { !it.synced })
        assertEquals(0, sync.state.value.pending)
        assertEquals(5, sync.state.value.sentTotal)
    }

    @Test
    fun largeBacklogIsSentInBatches() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeStateEventDao()
        val repo = StateEventRepositoryImpl(dao, dispatcher)
        val network = FakeNetwork(online = false)
        val uploader = FakeUploader()
        val sync = EventSyncManager(repo, uploader, network, "vibro-15", backgroundScope, batchSize = 20)
        sync.start()
        repeat(45) { repo.log(event(it)) }
        network.isOnline.value = true
        runCurrent()
        assertEquals(listOf(20, 20, 5), uploader.batches.map { it.size })
    }

    @Test
    fun serverErrorKeepsEventsAndRetriesWithBackoff() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeStateEventDao()
        val repo = StateEventRepositoryImpl(dao, dispatcher)
        val uploader = FakeUploader().apply { failuresLeft = 2 }
        val sync = EventSyncManager(
            repo, uploader, FakeNetwork(true), "vibro-15", backgroundScope,
            retryDelaysMs = listOf(2_000, 5_000)
        )
        sync.start()
        repo.log(event(1))
        runCurrent()
        assertTrue(uploader.batches.isEmpty())
        assertNotNull(sync.state.value.lastError)
        assertEquals(1, dao.rows.value.single().syncAttempts)   // подія лишилась у БД

        advanceTimeBy(2_001); runCurrent()                     // друга спроба (теж помилка)
        assertTrue(uploader.batches.isEmpty())
        advanceTimeBy(5_001); runCurrent()                     // третя — успіх
        assertEquals(1, uploader.batches.size)
        assertTrue(uploader.batches.single().single().delayed)  // позначена як «відкладена»
        assertTrue(dao.rows.value.single().synced)
    }

    @Test
    fun goingOfflineDuringBackoffStopsRetrying() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = StateEventRepositoryImpl(FakeStateEventDao(), dispatcher)
        val network = FakeNetwork(true)
        val uploader = FakeUploader().apply { failuresLeft = 100 }
        val sync = EventSyncManager(repo, uploader, network, "vibro-15", backgroundScope, retryDelaysMs = listOf(1_000))
        sync.start()
        repo.log(event(1))
        runCurrent()
        network.isOnline.value = false
        advanceTimeBy(10_000); runCurrent()
        assertEquals(99, uploader.failuresLeft)   // лише одна спроба, далі мережі немає — чекаємо
    }

    @Test
    fun firebaseKeyIsStableForIdempotency() {
        val r = EventReport(42, "vibro-15", 0, "RULE", "NORMAL", 0f, null, null, false, "", false)
        assertEquals("evt_000042", r.key)
    }
}
