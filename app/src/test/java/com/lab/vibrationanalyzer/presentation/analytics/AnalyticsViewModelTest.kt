package com.lab.vibrationanalyzer.presentation.analytics

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.engine.RecordingMode
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.testutil.FakeSensorRecordRepository
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import com.lab.vibrationanalyzer.testutil.runVmTest
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val live = VibrationRepositoryImpl()
    private val now = System.currentTimeMillis()
    private val records = FakeSensorRecordRepository(
        listOf(
            SensorRecord(1, now - 2 * AnalyticsViewModel.RETENTION_MS, 0.1f, false),  // застарілий
            SensorRecord(2, now - 10_000, 0.5f, false),
            SensorRecord(3, now - 5_000, 2.5f, true)
        )
    )
    private val thresholds = FakeThresholdsRepository()
    private val logger = RecordingLogger()

    private fun TestScope.vm(track: (androidx.lifecycle.ViewModel) -> Unit) =
        AnalyticsViewModel(live, records, ObserveThresholdsUseCase(thresholds), ErrorHandler(logger))
            .also(track).also { runCurrent() }

    private fun TestScope.events(vm: AnalyticsViewModel): List<AnalyticsEvent> {
        val list = mutableListOf<AnalyticsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(list) }
        return list
    }

    private fun insight(high: Boolean) = AiInsight(
        top = VibrationClass.entries.first(), confidence = 0.9f,
        probabilities = VibrationClass.entries.associateWith { 0.1f },
        rawTop = VibrationClass.entries.first(), anomaly = false, highActivity = high,
        inferenceMs = 1f, timestampMs = 0, count = 1
    )

    @Test
    fun initDeletesOldRowsAndShowsChartStatsAndHistory() = runVmTest { track ->
        val s = vm(track).state.value
        assertEquals(2, s.totalRecords)
        assertEquals(2, s.points.size)
        assertEquals(1, s.triggeredHistory.size)
        assertEquals(2, s.hourStats.count)
        assertEquals(AlarmThresholds.DEFAULT.criticalRms, s.threshold)
    }

    @Test
    fun thresholdLineFollowsUserSettings() = runVmTest { track ->
        val vm = vm(track)
        thresholds.thresholds.value = AlarmThresholds.DEFAULT.copy(criticalRms = 3.3f)
        runCurrent()
        assertEquals(3.3f, vm.state.value.threshold)
    }

    @Test
    fun readingIsSavedAndUpdatesSession() = runVmTest { track ->
        val vm = vm(track)
        live.publish(reading(1.2f, timestampMs = now))
        runCurrent()
        assertEquals(1.2f, vm.state.value.liveValue)
        assertEquals(1, vm.state.value.savedThisSession)
        assertEquals(now, vm.state.value.lastSavedAtMs)
        assertEquals(3, records.rows.value.size)
    }

    @Test
    fun pausedRecordingDoesNotWrite() = runVmTest { track ->
        val vm = vm(track)
        vm.onAction(AnalyticsAction.RecordingToggled(false))
        live.publish(reading(1.2f, timestampMs = now))
        runCurrent()
        assertFalse(vm.state.value.recordingEnabled)
        assertEquals(0, vm.state.value.savedThisSession)
        vm.onAction(AnalyticsAction.RecordingToggled(true))
        assertTrue(vm.state.value.recordingEnabled)
    }

    @Test
    fun writeErrorShowsGenericMessageOnlyOnce() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        records.failSave = IllegalStateException("disk I/O")
        live.publish(reading(1f, timestampMs = now))
        runCurrent()
        live.publish(reading(2f, timestampMs = now + 1_000))
        runCurrent()
        assertEquals(listOf(AnalyticsEvent.ShowError("Something went wrong")), ev)
        assertTrue(logger.errors.size >= 2)
    }

    @Test
    fun modeAndRangeChangesUpdateState() = runVmTest { track ->
        val vm = vm(track)
        vm.onAction(AnalyticsAction.ModeChanged(RecordingMode.TIMER))
        assertEquals(RecordingMode.TIMER, vm.state.value.mode)
        assertEquals(1_000L, vm.state.value.writeIntervalMs)
        vm.onAction(AnalyticsAction.RangeChanged(ChartRange.LAST_HOUR))
        runCurrent()
        assertEquals(ChartRange.LAST_HOUR, vm.state.value.range)
        assertEquals(2, vm.state.value.points.size)
    }

    @Test
    fun aiHighActivityBoostsRecording() = runVmTest { track ->
        val vm = vm(track)
        live.publishAiInsight(insight(high = true))
        runCurrent()
        assertTrue(vm.state.value.aiBoosted)
        assertEquals(50L, vm.state.value.writeIntervalMs)
        live.publishAiInsight(null)
        runCurrent()
        assertFalse(vm.state.value.aiBoosted)
        assertEquals(200L, vm.state.value.writeIntervalMs)
    }

    @Test
    fun actuatorStateIsMirrored() = runVmTest { track ->
        val vm = vm(track)
        live.publishActuatorState(true)
        runCurrent()
        assertTrue(vm.state.value.actuatorActive)
    }

    @Test
    fun clearDeletesAllAndReports() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        vm.onAction(AnalyticsAction.ClearClick)
        runCurrent()
        assertEquals(0, vm.state.value.totalRecords)
        assertEquals(listOf(AnalyticsEvent.ShowMessage("Видалено записів: 2")), ev)
    }

    @Test
    fun clearFailureIsGenericError() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        records.failClear = IOException("boom")
        vm.onAction(AnalyticsAction.ClearClick)
        runCurrent()
        assertEquals(listOf(AnalyticsEvent.ShowError("Something went wrong")), ev)
    }

    @Test
    fun cleanupFailureIsOnlyLogged() = runVmTest { track ->
        records.failDeleteOld = IOException("locked")
        val previous = AppLog.logger
        AppLog.install(logger)
        try {
            vm(track)
            assertTrue(logger.errors.any { it.throwable is IOException })
        } finally {
            AppLog.install(previous)
        }
    }
}
