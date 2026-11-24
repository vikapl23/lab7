package com.lab.vibrationanalyzer.presentation.dashboard

import androidx.lifecycle.ViewModel
import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.data.repository.FakeStateEventDao
import com.lab.vibrationanalyzer.data.repository.StateEventRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.IStorageMonitor
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.OutboxState
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.repository.EventSyncRepository
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.system.StorageWatchdog
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.testutil.FakeBleConnector
import com.lab.vibrationanalyzer.testutil.FakeCloudRepository
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import com.lab.vibrationanalyzer.testutil.runVmTest
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private class FakeSync : EventSyncRepository {
        override val state = MutableStateFlow(OutboxState())
        var syncRequests = 0
        override fun start() = Unit
        override fun requestSync() { syncRequests++ }
    }

    private class Env(test: TestScope) {
        val live = VibrationRepositoryImpl()
        val dao = FakeStateEventDao()
        val events = StateEventRepositoryImpl(dao, StandardTestDispatcher(test.testScheduler))
        val ble = FakeBleConnector()
        val settings = SystemSettings(InMemorySettingsStorage())
        val orchestrator = SmartSystemOrchestrator(
            live = live, eventLog = events, rules = MutableStateFlow(emptyList()), ble = ble,
            settings = settings, scope = test.backgroundScope
        )
        val cloud = FakeCloudRepository()
        val sync = FakeSync()
        val thresholds = FakeThresholdsRepository()
        val watchdog = StorageWatchdog(object : IStorageMonitor {
            override fun freeBytes() = 500L * 1024 * 1024
            override fun databaseBytes() = 64L * 1024
        }, test.backgroundScope, cleanup = { 0 })
        val logger = RecordingLogger()

        fun vm() = DashboardViewModel(
            live, events, cloud, sync, orchestrator, ble, settings, watchdog,
            ObserveThresholdsUseCase(thresholds), ErrorHandler(logger)
        )
    }

    private fun TestScope.env(track: (ViewModel) -> Unit): Pair<Env, DashboardViewModel> {
        val env = Env(this)
        env.orchestrator.start()
        val vm = env.vm().also(track)
        runCurrent()
        return env to vm
    }

    private fun TestScope.events(vm: DashboardViewModel): List<DashboardEvent> {
        val list = mutableListOf<DashboardEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(list) }
        return list
    }

    @Test
    fun collectsStateFromAllModules() = runVmTest { track ->
        val (env, vm) = env(track)
        env.live.publish(reading(0.7f))
        env.live.publishActuatorState(true)
        env.live.publishAiInsight(
            AiInsight(VibrationClass.TAMPER, 0.8f, VibrationClass.entries.associateWith { 0.1f },
                VibrationClass.TAMPER, anomaly = true, highActivity = true, inferenceMs = 1f, timestampMs = 0, count = 1)
        )
        env.sync.state.value = OutboxState(online = true, pending = 3)
        env.ble.connectionState.value = BleConnectionState.CONNECTED
        env.ble.notifications.emit("STATUS:relay=OFF;battery=55;rx=1")
        env.thresholds.thresholds.value = AlarmThresholds.DEFAULT.copy(criticalRms = 4f)
        runCurrent()

        val s = vm.state.value
        assertEquals(0.7f, s.rms)
        assertTrue(s.actuatorActive)
        assertEquals(VibrationClass.TAMPER, s.aiClass)
        assertTrue(s.aiAnomaly)
        assertTrue(s.online)
        assertEquals(3, s.outbox.pending)
        assertEquals(BleConnectionState.CONNECTED, s.bleConnection)
        assertEquals(55, s.hubStatus!!.batteryPercent)
        assertEquals(4f, s.thresholds.criticalRms)
    }

    @Test
    fun noiseFilterToggleIsSavedAndLogged() = runVmTest { track ->
        val (env, vm) = env(track)
        vm.onAction(DashboardAction.NoiseFilterToggled(false))
        runCurrent()
        assertFalse(env.settings.noiseFilter.value)
        assertFalse(vm.state.value.noiseFilter)
        assertTrue(env.dao.rows.value.any { it.type == EventType.SYSTEM.name })

        vm.onAction(DashboardAction.AutoProtectToggled(false))
        runCurrent()
        assertFalse(vm.state.value.bleAutoProtect)

        vm.onAction(DashboardAction.SyncNowClick)
        assertEquals(1, env.sync.syncRequests)
    }

    @Test
    fun connectHubSuccessFailureAndCrash() = runVmTest { track ->
        val (env, vm) = env(track)
        val ev = events(vm)
        vm.onAction(DashboardAction.ConnectHubClick)
        runCurrent()
        assertTrue(env.settings.bleAutoConnect.value)
        assertEquals(DashboardEvent.ShowMessage("${VibroHubProfile.virtualDevice.name} підключено"), ev.last())

        env.ble.disconnect()
        env.ble.connectResult = Result.failure(IOException("no"))
        vm.onAction(DashboardAction.ConnectHubClick)
        runCurrent()
        assertTrue(ev.last() is DashboardEvent.ShowError)
        assertTrue((ev.last() as DashboardEvent.ShowError).text.startsWith("Не вдалося"))

        env.ble.connectThrows = IllegalStateException("BluetoothAdapter null")
        vm.onAction(DashboardAction.ConnectHubClick)
        runCurrent()
        assertEquals(DashboardEvent.ShowError("Something went wrong"), ev.last())
        assertTrue(env.logger.errors.any { it.throwable is IllegalStateException })
    }

    @Test
    fun hubButtonsGoThroughOrchestrator() = runVmTest { track ->
        val (env, vm) = env(track)
        env.ble.connectionState.value = BleConnectionState.CONNECTED
        vm.onAction(DashboardAction.RelayOffClick)
        vm.onAction(DashboardAction.RelayOnClick)
        vm.onAction(DashboardAction.HubAlarmOffClick)
        runCurrent()
        assertEquals(
            listOf(VibroHubProfile.CMD_RELAY_OFF, VibroHubProfile.CMD_RELAY_ON, VibroHubProfile.CMD_ALARM_OFF),
            env.ble.sent
        )
        assertEquals(VibroHubProfile.CMD_ALARM_OFF, vm.state.value.lastBleCommand?.substringBefore(' '))
    }
}
