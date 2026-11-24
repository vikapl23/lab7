package com.lab.vibrationanalyzer.presentation.hub

import androidx.lifecycle.ViewModel
import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.BleException
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.testutil.FakeBleConnector
import com.lab.vibrationanalyzer.testutil.FakeBleScanner
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import com.lab.vibrationanalyzer.testutil.runVmTest
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HubViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val live = VibrationRepositoryImpl()
    private val other = BleDevice("Band", "AA:BB", -80, listOf(UUID.randomUUID()))
    private val hub = VibroHubProfile.virtualDevice
    private val scanner = FakeBleScanner(listOf(hub, other, hub.copy(rssi = -40)))
    private val connector = FakeBleConnector()
    private val settings = SystemSettings(InMemorySettingsStorage())
    private val logger = RecordingLogger()

    private fun TestScope.vm(track: (ViewModel) -> Unit) =
        HubViewModel(live, scanner, connector, settings, ErrorHandler(logger)).also(track).also { runCurrent() }

    private fun TestScope.events(vm: HubViewModel): List<HubEvent> {
        val list = mutableListOf<HubEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(list) }
        return list
    }

    @Test
    fun scanAsksPermissionsThenFindsDevicesWithoutDuplicates() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        vm.onAction(HubAction.ScanClick)
        runCurrent()
        assertEquals(listOf<HubEvent>(HubEvent.RequestBlePermissions), ev)

        vm.onAction(HubAction.PermissionsResult(granted = false))
        assertTrue(vm.state.value.isScanning)
        assertTrue(vm.state.value.terminal.any { it.kind == BleLogKind.ERR })
        vm.onAction(HubAction.PermissionsResult(granted = true))   // повторний старт ігнорується
        advanceTimeBy(1_000)
        runCurrent()
        assertFalse(vm.state.value.isScanning)
        assertEquals(1, scanner.scans)
        assertEquals(2, vm.state.value.devices.size)
        assertEquals(-40, vm.state.value.devices.first { it.address == hub.address }.rssi)
    }

    @Test
    fun connectSuccessShowsMessageAndDisconnectResets() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        assertEquals(BleConnectionState.CONNECTED, vm.state.value.connection)
        assertEquals(hub, vm.state.value.connectedDevice)
        assertTrue(vm.state.value.canSend)
        assertEquals(listOf<HubEvent>(HubEvent.ShowMessage("Підключено до ${hub.name}")), ev)

        vm.onAction(HubAction.ConnectClick(other))    // вже підключено — ігнор
        assertEquals(hub, vm.state.value.connectedDevice)

        vm.onAction(HubAction.DisconnectClick)
        runCurrent()
        assertNull(vm.state.value.connectedDevice)
        assertEquals(1, connector.disconnects)
    }

    @Test
    fun businessConnectErrorKeepsTextTechnicalIsGeneric() = runVmTest { track ->
        val vm = vm(track)
        val ev = events(vm)
        connector.connectResult = Result.failure(BleException("Пристрій не відповідає"))
        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        connector.connectResult = Result.failure(IOException("GATT 133"))
        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        assertNull(vm.state.value.connectedDevice)
        assertEquals(
            listOf<HubEvent>(HubEvent.ShowError("Пристрій не відповідає"), HubEvent.ShowError("Something went wrong")),
            ev
        )
        assertTrue(logger.errors.any { it.throwable is IOException })
    }

    @Test
    fun commandsAreSentAndCounted() = runVmTest { track ->
        val vm = vm(track)
        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        vm.onAction(HubAction.PingClick)
        vm.onAction(HubAction.RelayToggled(true))
        vm.onAction(HubAction.RelayToggled(false))
        vm.onAction(HubAction.CommandTextChanged("  alarm:on "))
        vm.onAction(HubAction.SendCommandClick)
        vm.onAction(HubAction.SendCommandClick)     // порожній рядок — нічого
        runCurrent()
        assertEquals(
            listOf(VibroHubProfile.CMD_PING, VibroHubProfile.CMD_RELAY_ON, VibroHubProfile.CMD_RELAY_OFF, "ALARM:ON"),
            connector.sent
        )
        assertEquals("", vm.state.value.commandText)
        assertEquals(4, vm.state.value.packetsDelivered)

        connector.sendResult = Result.failure(BleException("lost"))
        vm.onAction(HubAction.PingClick)
        runCurrent()
        assertEquals(1, vm.state.value.packetsFailed)
    }

    @Test
    fun telemetryIsSentEverySecondWhenConnected() = runVmTest { track ->
        val vm = vm(track)
        live.publish(reading(1.5f))
        advanceTimeBy(1_500)
        assertTrue(connector.sent.isEmpty())          // не підключено

        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        advanceTimeBy(2_100)
        assertEquals(2, connector.sent.size)

        vm.onAction(HubAction.AutoTelemetryToggled(false))
        advanceTimeBy(2_000)
        assertEquals(2, connector.sent.size)
        assertFalse(vm.state.value.autoTelemetry)
    }

    @Test
    fun notificationsLogsAndToggles() = runVmTest { track ->
        val vm = vm(track)
        connector.connectionState.value = BleConnectionState.CONNECTED     // підключив оркестратор
        runCurrent()
        assertNotNull(vm.state.value.connectedDevice)

        connector.notifications.emit("STATUS:relay=ON;battery=87;rx=3;alarm=ON")
        connector.notifications.emit("garbage")
        connector.logs.emit(BleLogEntry(BleLogKind.TX, "PING"))
        connector.logs.emit(BleLogEntry(BleLogKind.ERR, "CRC"))
        runCurrent()
        val status = vm.state.value.hubStatus!!
        assertTrue(status.relayOn && status.alarmOn)
        assertEquals(87, status.batteryPercent)
        assertEquals(2, vm.state.value.terminal.size)

        vm.onAction(HubAction.InterferenceToggled(true))
        assertTrue(connector.interference && vm.state.value.interference)
        vm.onAction(HubAction.InterferenceToggled(false))
        assertFalse(connector.interference)

        vm.onAction(HubAction.AutoProtectToggled(false))
        runCurrent()
        assertFalse(settings.bleAutoProtect.value)
        assertFalse(vm.state.value.autoProtect)

        vm.onAction(HubAction.ClearTerminalClick)
        assertTrue(vm.state.value.terminal.isEmpty())
    }

    @Test
    fun connectStopsRunningScan() = runVmTest { track ->
        val vm = vm(track)
        vm.onAction(HubAction.PermissionsResult(true))
        advanceTimeBy(150)
        assertTrue(vm.state.value.isScanning)
        vm.onAction(HubAction.ConnectClick(hub))
        runCurrent()
        assertFalse(vm.state.value.isScanning)
        assertEquals(1, vm.state.value.devices.size)
    }
}
