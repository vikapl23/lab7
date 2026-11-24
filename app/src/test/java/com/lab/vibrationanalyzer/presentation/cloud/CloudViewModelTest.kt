package com.lab.vibrationanalyzer.presentation.cloud

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.model.CloudRecord
import com.lab.vibrationanalyzer.domain.model.CloudSyncState
import com.lab.vibrationanalyzer.domain.model.OfferResult
import com.lab.vibrationanalyzer.domain.model.SensorData
import com.lab.vibrationanalyzer.testutil.FakeCloudRepository
import com.lab.vibrationanalyzer.testutil.FakeNetworkMonitor
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CloudViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val live = VibrationRepositoryImpl()
    private val cloud = FakeCloudRepository()
    private val network = FakeNetworkMonitor()
    private val logger = RecordingLogger()

    private fun TestScope.vmWithEvents(): Pair<CloudViewModel, List<CloudEvent>> {
        val vm = CloudViewModel(live, cloud, network, ErrorHandler(logger))
        val events = mutableListOf<CloudEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
        return vm to events
    }

    @Test
    fun initialStateComesFromRepository() = runTest {
        val (vm, _) = vmWithEvents()
        val s = vm.state.value
        assertEquals(5, s.intervalSec)
        assertEquals("vibro-test", s.deviceId)
        assertTrue(s.isOnline)
    }

    @Test
    fun readingsAreOfferedAndLastSentJsonShown() = runTest {
        val (vm, _) = vmWithEvents()
        cloud.nextOffer = OfferResult.Sent("id-1")
        live.publish(reading(rms = 0.42f))
        assertEquals(1, cloud.offered.size)
        val data = SensorData("vibro-test", 1, "accelerometer", 0.42f, 0f, 0f, 9.8f, "NORMAL", 0f)
        cloud.state.value = CloudSyncState(log = listOf(CloudRecord(data, "таймер", CloudRecord.Result.SENT, "id-1")))
        assertTrue(vm.state.value.lastJson!!.contains("\"value\": 0.42"))
    }

    @Test
    fun syncToggleStopsOffers() = runTest {
        val (vm, _) = vmWithEvents()
        vm.onAction(CloudAction.SyncToggled(false))
        live.publish(reading(rms = 0.5f))
        assertTrue(cloud.offered.isEmpty())
    }

    @Test
    fun failedOfferShowsGenericErrorOnce() = runTest {
        val (_, events) = vmWithEvents()
        cloud.nextOffer = OfferResult.Failed("HTTP 500: <html>…")
        live.publish(reading(rms = 0.5f, timestampMs = 1))
        live.publish(reading(rms = 0.6f, timestampMs = 2))
        runCurrent()
        assertEquals(listOf(CloudEvent.ShowError(ErrorMapper.GENERIC_MESSAGE)), events)
    }

    @Test
    fun offlineAndBackOnline() = runTest {
        val (vm, events) = vmWithEvents()
        cloud.flushResult = Result.success(3)
        network.isOnline.value = false
        runCurrent()
        assertFalse(vm.state.value.isOnline)
        assertEquals(1, cloud.networkLostCalls)

        cloud.nextOffer = OfferResult.Queued
        live.publish(reading(rms = 0.5f))   // повторне «немає інтернету» не показується
        network.isOnline.value = true
        runCurrent()
        assertEquals(2, events.size)
        assertTrue((events[1] as CloudEvent.ShowMessage).text.contains("3"))
    }

    @Test
    fun settingsAreClamped() = runTest {
        val (vm, _) = vmWithEvents()
        vm.onAction(CloudAction.IntervalChanged(500))
        vm.onAction(CloudAction.DeltaChanged(-3f))
        assertEquals(60, vm.state.value.intervalSec)
        assertEquals(60_000L, cloud.policy.intervalMs)
        assertEquals(0.1f, vm.state.value.delta)
    }

    @Test
    fun retryFlushesQueueOrReportsErrors() = runTest {
        val (_, events) = vmWithEvents().let { (vm, ev) ->
            cloud.flushResult = Result.success(2)
            vm.onAction(CloudAction.RetryClick)
            runCurrent()
            cloud.flushResult = Result.failure(IOException("timeout"))
            vm.onAction(CloudAction.RetryClick)
            runCurrent()
            network.isOnline.value = false
            runCurrent()
            vm.onAction(CloudAction.RetryClick)
            runCurrent()
            vm to ev
        }
        assertEquals(CloudEvent.ShowMessage("Досилано записів: 2"), events[0])
        assertEquals(CloudEvent.ShowError(ErrorMapper.GENERIC_MESSAGE), events[1])
        assertTrue((events.last() as CloudEvent.ShowMessage).text.startsWith("Немає інтернету"))
        assertTrue(logger.entries.single().throwable is IOException)
    }
}
