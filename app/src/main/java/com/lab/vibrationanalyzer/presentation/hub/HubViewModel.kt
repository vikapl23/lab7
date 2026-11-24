package com.lab.vibrationanalyzer.presentation.hub

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.domain.device.ble.IBleScanner
import com.lab.vibrationanalyzer.data.device.ble.MockBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * «Мозок» екрана Смарт-хаб: сканування, підключення, команди, телеметрія.
 *
 * Bluetooth-логіка живе в помічниках helpers/ble (IBleScanner, IBleConnector).
 * Щоб перейти з емуляції на реальний пристрій, достатньо
 * підставити інші реалізації цих інтерфейсів — екран і State не змінюються.
 *
 * ЛР7: з'єднання [connector] тепер СПІЛЬНЕ (живе в AppContainer у applicationScope):
 * ним користуються і цей екран, і оркестратор, який у критичному стані сам шле
 * RELAY:OFF / ALARM:ON. Тому при закритті екрана з'єднання НЕ розриваємо.
 * Автозахист перенесено в SmartSystemOrchestrator, тут лише перемикач у [settings].
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    private val repository: VibrationRepository,
    private val scanner: IBleScanner,
    private val connector: IBleConnector,
    private val settings: SystemSettings,
    private val errorHandler: ErrorHandler
) : ViewModel() {

    private val _state = MutableStateFlow(
        HubState(
            autoProtect = settings.bleAutoProtect.value,
            interference = connector.interference,
            connection = connector.connectionState.value,
            connectedDevice = if (connector.connectionState.value.isConnected) VibroHubProfile.virtualDevice else null
        )
    )
    val state: StateFlow<HubState> = _state.asStateFlow()

    private val _events = Channel<HubEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var scanJob: Job? = null

    init {
        // Стан з'єднання з помічника → State
        viewModelScope.launch {
            connector.connectionState.collect { connection ->
                _state.update {
                    if (connection == BleConnectionState.DISCONNECTED) {
                        it.copy(connection = connection, connectedDevice = null, hubStatus = null)
                    } else {
                        // ЛР7: підключення міг зробити оркестратор (автопідключення) — показуємо хаб
                        it.copy(connection = connection, connectedDevice = it.connectedDevice ?: VibroHubProfile.virtualDevice)
                    }
                }
            }
        }
        viewModelScope.launch {
            settings.bleAutoProtect.collect { on -> _state.update { it.copy(autoProtect = on) } }
        }
        // Журнал обміну → Logcat + термінал на екрані
        viewModelScope.launch { connector.logs.collect(::appendLog) }
        // Notify від хаба → стан хаба
        viewModelScope.launch {
            connector.notifications.collect { message ->
                VibroHubProfile.parseStatus(message)?.let { status ->
                    _state.update { it.copy(hubStatus = status) }
                }
            }
        }
        // Раз на секунду: телеметрія на хаб і автозахист
        viewModelScope.launch {
            while (isActive) {
                delay(TELEMETRY_PERIOD_MS)
                telemetryTick()
            }
        }
    }

    // ЄДИНИЙ вхід у ViewModel
    fun onAction(action: HubAction) {
        when (action) {
            HubAction.ScanClick ->
                if (!_state.value.isScanning) sendEvent(HubEvent.RequestBlePermissions)
            is HubAction.PermissionsResult -> {
                if (!action.granted) {
                    appendLog(BleLogEntry(BleLogKind.ERR, "Дозволи BLUETOOTH_SCAN/CONNECT не надано — працює лише емуляція"))
                }
                startScan()
            }
            is HubAction.ConnectClick -> connect(action.device)
            HubAction.DisconnectClick -> connector.disconnect()
            HubAction.PingClick -> send(VibroHubProfile.CMD_PING)
            is HubAction.RelayToggled ->
                send(if (action.on) VibroHubProfile.CMD_RELAY_ON else VibroHubProfile.CMD_RELAY_OFF)
            is HubAction.AutoTelemetryToggled ->
                _state.update { it.copy(autoTelemetry = action.enabled) }
            is HubAction.AutoProtectToggled -> settings.setBleAutoProtect(action.enabled)
            is HubAction.InterferenceToggled -> setInterference(action.enabled)
            is HubAction.CommandTextChanged ->
                _state.update { it.copy(commandText = action.text) }
            HubAction.SendCommandClick -> {
                val command = _state.value.commandText.trim().uppercase()
                if (command.isNotEmpty()) {
                    send(command)
                    _state.update { it.copy(commandText = "") }
                }
            }
            HubAction.ClearTerminalClick -> _state.update { it.copy(terminal = emptyList()) }
        }
    }

    private fun startScan() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _state.update { it.copy(isScanning = true, devices = emptyList()) }
            appendLog(BleLogEntry(BleLogKind.SYS, "startScan(): пошук BLE-пристроїв…"))
            try {
                scanner.scan().collect { device ->
                    appendLog(
                        BleLogEntry(BleLogKind.SYS, "onScanResult: ${device.name} ${device.address} RSSI ${device.rssi} дБм")
                    )
                    _state.update { s ->
                        s.copy(devices = s.devices.filterNot { it.address == device.address } + device)
                    }
                }
                appendLog(BleLogEntry(BleLogKind.SYS, "stopScan(): знайдено пристроїв — ${_state.value.devices.size}"))
            } finally {
                _state.update { it.copy(isScanning = false) }
            }
        }
    }

    private fun connect(device: BleDevice) {
        if (_state.value.connection != BleConnectionState.DISCONNECTED) return
        scanJob?.cancel()   // перед підключенням сканування зупиняють
        _state.update { it.copy(connectedDevice = device) }
        viewModelScope.launch {
            connector.connect(device)
                .onSuccess { sendEvent(HubEvent.ShowMessage("Підключено до ${device.name}")) }
                .onFailure { e ->
                    _state.update { it.copy(connectedDevice = null) }
                    // BleException (бізнес) — текст як є; будь-що інше — «Something went wrong» + stacktrace у Logcat
                    sendEvent(HubEvent.ShowError(errorHandler.handle(BLE_TAG, e, "підключення до ${device.name}")))
                }
        }
    }

    private fun send(data: String) {
        viewModelScope.launch { sendAndCount(data) }
    }

    private suspend fun sendAndCount(data: String): Result<Unit> =
        connector.sendData(data)
            .onSuccess { _state.update { it.copy(packetsDelivered = it.packetsDelivered + 1) } }
            .onFailure { _state.update { it.copy(packetsFailed = it.packetsFailed + 1) } }

    /**
     * Відправка останнього відліку з репозиторію.
     * ЛР7: вимкнення реле при критичній вібрації тепер робить SmartSystemOrchestrator
     * (працює на будь-якій вкладці і пише подію в журнал), тут лише телеметрія.
     */
    private suspend fun telemetryTick() {
        val s = _state.value
        if (s.connection != BleConnectionState.CONNECTED) return
        val reading = repository.latest.value ?: return
        if (s.autoTelemetry) {
            sendAndCount(
                VibroHubProfile.telemetry(reading.rms, reading.peak, reading.state.name, reading.wearPercent)
            )
        }
    }

    private fun setInterference(enabled: Boolean) {
        connector.interference = enabled
        _state.update { it.copy(interference = enabled) }
        appendLog(
            BleLogEntry(
                BleLogKind.SYS,
                if (enabled) "Перешкоди УВІМКНЕНО: втрата і пошкодження пакетів, обриви зв'язку"
                else "Перешкоди вимкнено"
            )
        )
    }

    private fun appendLog(entry: BleLogEntry) {
        val line = "[${entry.kind}] ${entry.message}"
        if (entry.kind == BleLogKind.ERR) AppLog.w(BLE_TAG, line) else AppLog.d(BLE_TAG, line)
        _state.update { it.copy(terminal = (it.terminal + entry).takeLast(MAX_TERMINAL_LINES)) }
    }

    private fun sendEvent(event: HubEvent) {
        viewModelScope.launch { _events.send(event) }
    }


    private companion object {
        const val TELEMETRY_PERIOD_MS = 1_000L
        const val MAX_TERMINAL_LINES = 200
        const val BLE_TAG = "BLE_MOCK"
    }
}
