package com.lab.vibrationanalyzer.presentation.monitor

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.AccelSample
import com.lab.vibrationanalyzer.domain.device.ISensorReader
import com.lab.vibrationanalyzer.domain.engine.DemoPattern
import com.lab.vibrationanalyzer.domain.engine.MedianNoiseFilter
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.CloudSyncState
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.testutil.FakeCloudRepository
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonitorViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private class FakeSensor(override val isAvailable: Boolean = true) : ISensorReader {
        val samples = MutableSharedFlow<AccelSample>(extraBufferCapacity = 1_000)
        var failWith: Exception? = null
        override fun readings(): Flow<AccelSample> = failWith?.let { e -> flow { throw e } } ?: samples
    }

    private val sensor = FakeSensor()
    private val live = VibrationRepositoryImpl()
    private val cloud = FakeCloudRepository()
    private val settings = SystemSettings(InMemorySettingsStorage())
    private val thresholds = FakeThresholdsRepository()
    private val logger = RecordingLogger()

    private fun TestScope.create(s: ISensorReader = sensor): Pair<MonitorViewModel, List<MonitorEvent>> {
        val vm = MonitorViewModel(s, live, cloud, settings, MedianNoiseFilter(), ObserveThresholdsUseCase(thresholds), ErrorHandler(logger))
        val events = mutableListOf<MonitorEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
        return vm to events
    }

    private fun emit(n: Int, x: Float = 0.1f, startNs: Long = 0) {
        repeat(n) { i -> sensor.samples.tryEmit(AccelSample(x, 9.81f, 0.1f, startNs + i * 20_000_000L)) }
    }

    @Test
    fun startPublishesSnapshotsAndStopUnsubscribes() = runTest {
        val (vm, _) = create()
        vm.onAction(MonitorAction.Start)
        vm.onAction(MonitorAction.Start)   // повторний Start нічого не ламає
        assertTrue(vm.state.value.isRunning)
        emit(30)
        assertNotNull(vm.state.value.snapshot)
        assertNotNull(live.latest.value)

        vm.onAction(MonitorAction.Stop)
        assertFalse(vm.state.value.isRunning)
        val before = vm.state.value.snapshot
        emit(5, startNs = 10_000_000_000)
        assertEquals(before, vm.state.value.snapshot)
    }

    @Test
    fun unavailableSensorDoesNotStart() = runTest {
        val (vm, _) = create(FakeSensor(isAvailable = false))
        vm.onAction(MonitorAction.Start)
        assertFalse(vm.state.value.sensorAvailable)
        assertFalse(vm.state.value.isRunning)
    }

    @Test
    fun sensorErrorShowsGenericMessage() = runTest {
        sensor.failWith = IllegalStateException("SensorManager died")
        val (vm, events) = create()
        vm.onAction(MonitorAction.Start)
        runCurrent()
        assertFalse(vm.state.value.isRunning)
        assertEquals(listOf(MonitorEvent.ShowError(ErrorMapper.GENERIC_MESSAGE)), events)
        assertTrue(logger.entries.single().throwable is IllegalStateException)
    }

    @Test
    fun noiseFilterSuppressesSingleSpike() = runTest {
        val (vm, _) = create()
        vm.onAction(MonitorAction.Start)
        emit(60)
        vm.onAction(MonitorAction.InjectSpikeClick)
        emit(1, startNs = 2_000_000_000)
        assertEquals(1, vm.state.value.spikesInjected)
        assertTrue(vm.state.value.rawX > 20f)                  // сире значення зі сплеском
        assertTrue(vm.state.value.snapshot!!.x < 1f)           // після медіани викид прибрано

        vm.onAction(MonitorAction.NoiseFilterToggled(false))
        assertFalse(settings.noiseFilter.value)
        assertFalse(vm.state.value.noiseFilterEnabled)
        vm.onAction(MonitorAction.InjectSpikeClick)
        emit(1, startNs = 3_000_000_000)
        assertTrue(vm.state.value.snapshot!!.x > 20f)          // без фільтра викид проходить
    }

    @Test
    fun simulationPatternAndWearActions() = runTest {
        val (vm, events) = create()
        vm.onAction(MonitorAction.Start)
        vm.onAction(MonitorAction.SimulationToggled(true))
        vm.onAction(MonitorAction.WearLevelChanged(7f))
        assertEquals(1f, vm.state.value.simulatedWear)
        vm.onAction(MonitorAction.DemoPatternChanged(DemoPattern.MACHINE))
        assertEquals(DemoPattern.MACHINE, vm.state.value.demoPattern)
        emit(100)
        assertTrue(vm.state.value.snapshot!!.rms > 0f)

        vm.onAction(MonitorAction.ResetWearClick)
        runCurrent()
        assertEquals(0f, vm.state.value.snapshot!!.wearPercent)
        assertEquals(MonitorEvent.ShowMessage("Знос скинуто"), events.single())
    }

    @Test
    fun followsThresholdsAndCloudStatus() = runTest {
        val (vm, _) = create()
        val custom = AlarmThresholds(warningRms = 0.8f, criticalRms = 3f)
        thresholds.thresholds.value = custom
        cloud.state.value = CloudSyncState(status = SyncStatus.SYNCED, lastRequestOk = true)
        assertEquals(custom, vm.state.value.thresholds)
        assertEquals(SyncStatus.SYNCED, vm.state.value.cloudStatus)
        assertEquals(true, vm.state.value.cloudOk)
    }
}
