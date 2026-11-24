package com.lab.vibrationanalyzer.presentation.control

import androidx.lifecycle.ViewModel
import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.model.CommandSource
import com.lab.vibrationanalyzer.domain.model.ControlCommand
import com.lab.vibrationanalyzer.domain.model.ManualMode
import com.lab.vibrationanalyzer.domain.model.RemoteControlState
import com.lab.vibrationanalyzer.domain.model.RuleOutputs
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.repository.ControlRepository
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.testutil.FakeActuator
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import com.lab.vibrationanalyzer.testutil.runVmTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ControlViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    /** Канал команд без мережі: listen() «висить», поки його не скасують. */
    private class FakeControlRepository(override val isConfigured: Boolean = true) : ControlRepository {
        override val availableModes = listOf(ChannelMode.EVENT_DRIVEN, ChannelMode.POLLING)
        override val state = MutableStateFlow(RemoteControlState())
        val listens = mutableListOf<ChannelMode>()
        val reports = mutableListOf<ActuatorReport>()
        val logs = mutableListOf<String>()
        var listenFailure: Throwable? = null

        override suspend fun listen(mode: ChannelMode) {
            listens += mode
            listenFailure?.let { listenFailure = null; throw it }
            awaitCancellation()
        }
        override suspend fun report(report: ActuatorReport): Result<Unit> { reports += report; return Result.success(Unit) }
        override fun addLog(text: String, isError: Boolean) { logs += text }
    }

    private val live = VibrationRepositoryImpl()
    private val control = FakeControlRepository()
    private val actuator = FakeActuator()
    private val thresholds = FakeThresholdsRepository()
    private val logger = RecordingLogger()

    private fun TestScope.vm(track: (ViewModel) -> Unit, repo: ControlRepository = control, act: FakeActuator = actuator) =
        ControlViewModel(live, repo, act, ObserveThresholdsUseCase(thresholds), ErrorHandler(logger))
            .also(track).also { runCurrent() }

    private fun TestScope.events(vm: ControlViewModel): List<ControlEvent> {
        val list = mutableListOf<ControlEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(list) }
        return list
    }

    @Test
    fun initStartsChannelAndAppliesUserThresholds() = runVmTest { track ->
        thresholds.thresholds.value = AlarmThresholds.DEFAULT.copy(criticalRms = 2f, hysteresisPercent = 25)
        val vm = vm(track)
        assertEquals(listOf(ChannelMode.EVENT_DRIVEN), control.listens)
        assertTrue(vm.state.value.channelEnabled)
        assertEquals(2f, vm.state.value.threshold)
        assertEquals(1.5f, vm.state.value.releaseThreshold, 0.001f)
        assertEquals(25, vm.state.value.hysteresisPercent)
    }

    @Test
    fun highRmsTriggersAlarmAndTorchThenReleasesWithHysteresis() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        val critical = AlarmThresholds.DEFAULT.criticalRms
        live.publish(reading(critical + 0.5f))
        runCurrent()
        val d = vm.state.value.decision!!
        assertTrue(d.alarmActive && d.torchOn)
        assertEquals(CommandSource.AUTO, d.alarmSource)
        assertEquals(1, actuator.alarms)
        assertTrue(actuator.torchOn.value)
        assertTrue(live.actuatorActive.value)
        assertTrue(ev.single() is ControlEvent.ShowMessage)
        assertTrue(control.reports.last().alarm)

        live.publish(reading(critical * 0.95f))       // зона гістерезису — тривога тримається
        runCurrent()
        assertTrue(vm.state.value.decision!!.alarmActive)

        live.publish(reading(0.1f))
        runCurrent()
        assertFalse(vm.state.value.decision!!.alarmActive)
        assertEquals(1, actuator.stops)
        assertFalse(live.actuatorActive.value)
    }

    @Test
    fun manualModesOverrideAutomation() = runVmTest { track ->
        val vm = vm(track)
        vm.onAction(ControlAction.ManualTorchChanged(ManualMode.ON))
        assertTrue(actuator.torchOn.value)
        assertEquals(CommandSource.MANUAL, vm.state.value.decision!!.torchSource)
        live.publish(reading(AlarmThresholds.DEFAULT.criticalRms + 1f))
        vm.onAction(ControlAction.ManualAlarmChanged(ManualMode.OFF))
        runCurrent()
        assertFalse(vm.state.value.decision!!.alarmActive)

        vm.onAction(ControlAction.AutoToggled(false))
        vm.onAction(ControlAction.ManualAlarmChanged(ManualMode.AUTO))
        runCurrent()
        assertFalse(vm.state.value.autoEnabled)
        assertFalse(vm.state.value.decision!!.alarmActive)
    }

    @Test
    fun cloudCommandAndCloudThresholdApplyOnlyWhileChannelOn() = runVmTest { track ->
        val vm = vm(track)
        control.state.value = RemoteControlState(command = ControlCommand(ledStatus = true, threshold = 0.5f))
        runCurrent()
        assertEquals(0.5f, vm.state.value.threshold)
        assertTrue(vm.state.value.thresholdFromCloud)
        assertEquals(CommandSource.CLOUD, vm.state.value.decision!!.torchSource)

        vm.onAction(ControlAction.ChannelToggled(false))
        runCurrent()
        assertFalse(vm.state.value.channelEnabled)
        assertFalse(vm.state.value.thresholdFromCloud)
        assertEquals(AlarmThresholds.DEFAULT.criticalRms, vm.state.value.threshold)
        assertFalse(actuator.torchOn.value)

        vm.onAction(ControlAction.ChannelModeChanged(ChannelMode.POLLING))   // канал вимкнено — ігнор
        vm.onAction(ControlAction.ChannelToggled(true))
        vm.onAction(ControlAction.ChannelModeChanged(ChannelMode.POLLING))
        runCurrent()
        assertEquals(listOf(ChannelMode.EVENT_DRIVEN, ChannelMode.EVENT_DRIVEN, ChannelMode.POLLING), control.listens)
    }

    @Test
    fun aiAnomalyAndRulesDriveActuators() = runVmTest { track ->
        val vm = vm(track)
        live.publishAiInsight(
            AiInsight(VibrationClass.TAMPER, 0.9f, VibrationClass.entries.associateWith { 0.1f }, VibrationClass.TAMPER,
                anomaly = true, highActivity = true, inferenceMs = 1f, timestampMs = 0, count = 1)
        )
        runCurrent()
        assertTrue(vm.state.value.aiAnomaly)
        assertEquals(CommandSource.AI, vm.state.value.decision!!.alarmSource)
        live.publishAiInsight(null)
        live.publishRuleOutputs(RuleOutputs(vibrate = true, torch = false, activeRuleNames = listOf("R1")))
        runCurrent()
        assertEquals(listOf("R1"), vm.state.value.activeRules)
        assertEquals(CommandSource.RULE, vm.state.value.decision!!.alarmSource)
        assertFalse(vm.state.value.decision!!.torchOn)
    }

    @Test
    fun testVibrationWithoutMotorShowsHint() = runVmTest { track ->
        val noMotor = FakeActuator(hasVibrator = false)
        val vm = vm(track, act = noMotor)
        val ev = events(vm)
        vm.onAction(ControlAction.TestVibrationClick)
        runCurrent()
        assertEquals(1, noMotor.alarms)
        assertEquals(1, vm.state.value.vibrationCount)
        assertTrue((ev.single() as ControlEvent.ShowMessage).text.startsWith("Вібромотора немає"))
    }

    @Test
    fun channelCrashIsGenericErrorAndUnconfiguredChannelNeverStarts() = runVmTest { track ->
        control.listenFailure = IllegalStateException("SSE parser")
        val vm = vm(track)
        val ev = events(vm)
        runCurrent()
        assertFalse(vm.state.value.channelEnabled)
        assertEquals(listOf<ControlEvent>(ControlEvent.ShowError("Something went wrong")), ev)
        assertTrue(logger.errors.any { it.throwable is IllegalStateException })

        val offline = FakeControlRepository(isConfigured = false)
        val vm2 = vm(track, repo = offline)
        vm2.onAction(ControlAction.ChannelToggled(true))
        assertTrue(offline.listens.isEmpty())
        assertNull(vm2.state.value.decision?.torchSource)
    }
}
