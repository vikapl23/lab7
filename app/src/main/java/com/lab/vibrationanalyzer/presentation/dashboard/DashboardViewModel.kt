package com.lab.vibrationanalyzer.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.data.repository.CloudRepository
import com.lab.vibrationanalyzer.data.sync.EventSyncManager
import com.lab.vibrationanalyzer.data.repository.StateEventRepository
import com.lab.vibrationanalyzer.data.repository.StorageHealth
import com.lab.vibrationanalyzer.data.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.system.StorageInfo
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ЛР7. «Мозок» головного екрана Dashboard. Нічого не обчислює сам — лише ЗБИРАЄ стан
 * з усіх модулів системи в один DashboardState:
 *  - VibrationRepository  → RMS, стан за порогами, прогноз ШІ, стан актуатора;
 *  - StateEventRepository → останні 5 записів БД і стан сховища;
 *  - CloudRepository + EventSyncManager → статус хмари і черги офлайн-подій;
 *  - IBleConnector        → статус Bluetooth-мока і стан хаба (реле, сирена, батарея);
 *  - SmartSystemOrchestrator → загальний стан системи, активні правила, останні команди.
 *
 * Кнопки швидкого керування BLE-хабом ідуть через оркестратор (щоб потрапити в журнал),
 * а кнопки вібрації/прожектора — через ControlViewModel (див. DashboardScreen).
 */
class DashboardViewModel(
    private val live: VibrationRepository,
    private val events: StateEventRepository,
    private val cloudRepository: CloudRepository,
    private val sync: EventSyncManager,
    private val orchestrator: SmartSystemOrchestrator,
    private val ble: IBleConnector,
    private val settings: SystemSettings,
    private val storage: StateFlow<StorageHealth>,
    private val storageInfo: StateFlow<StorageInfo>
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            live.latest.filterNotNull().collect { r ->
                if (r.rms != _state.value.rms || r.state != _state.value.vibrationState) {
                    _state.update { it.copy(rms = r.rms, vibrationState = r.state) }
                }
            }
        }
        viewModelScope.launch {
            live.aiInsight.collect { i ->
                _state.update {
                    it.copy(aiClass = i?.top, aiConfidence = i?.confidence ?: 0f, aiAnomaly = i?.anomaly == true)
                }
            }
        }
        viewModelScope.launch {
            live.actuatorActive.collect { a -> _state.update { it.copy(actuatorActive = a) } }
        }
        // Room сам перезапускає цей запит після кожного insert/update → список «живий»
        viewModelScope.launch {
            events.observeLast(LAST_EVENTS).collect { list -> _state.update { it.copy(lastEvents = list) } }
        }
        viewModelScope.launch {
            events.observeCount().collect { n -> _state.update { it.copy(totalEvents = n) } }
        }
        viewModelScope.launch {
            cloudRepository.state.collect { c -> _state.update { it.copy(cloudStatus = c.status, cloudOk = c.indicatorOk) } }
        }
        viewModelScope.launch {
            sync.state.collect { o -> _state.update { it.copy(outbox = o, online = o.online) } }
        }
        viewModelScope.launch {
            ble.connectionState.collect { c -> _state.update { it.copy(bleConnection = c) } }
        }
        viewModelScope.launch {
            ble.notifications.collect { message ->
                VibroHubProfile.parseStatus(message)?.let { s -> _state.update { it.copy(hubStatus = s) } }
            }
        }
        viewModelScope.launch {
            orchestrator.state.collect { o ->
                _state.update {
                    it.copy(
                        status = o.status,
                        activeRules = o.activeRuleNames,
                        lastRuleFired = o.lastFired,
                        lastBleCommand = o.lastBleCommand,
                        criticalCount = o.criticalCount
                    )
                }
            }
        }
        viewModelScope.launch { storage.collect { s -> _state.update { it.copy(storage = s) } } }
        viewModelScope.launch { storageInfo.collect { s -> _state.update { it.copy(storageInfo = s) } } }
        viewModelScope.launch { settings.noiseFilter.collect { f -> _state.update { it.copy(noiseFilter = f) } } }
        viewModelScope.launch { settings.bleAutoProtect.collect { p -> _state.update { it.copy(bleAutoProtect = p) } } }
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.RelayOffClick ->
                orchestrator.sendHubCommand(VibroHubProfile.CMD_RELAY_OFF, "кнопка Dashboard")
            DashboardAction.RelayOnClick ->
                orchestrator.sendHubCommand(VibroHubProfile.CMD_RELAY_ON, "оператор увімкнув двигун")
            DashboardAction.HubAlarmOffClick ->
                orchestrator.sendHubCommand(VibroHubProfile.CMD_ALARM_OFF, "оператор вимкнув сирену хаба")
            DashboardAction.ConnectHubClick -> viewModelScope.launch {
                settings.setBleAutoConnect(true)
                orchestrator.ensureHubConnected()
            }
            DashboardAction.SyncNowClick -> sync.requestSync()
            is DashboardAction.NoiseFilterToggled -> {
                settings.setNoiseFilter(action.enabled)
                orchestrator.logEvent(EventType.SYSTEM, "Фільтр шуму ${if (action.enabled) "увімкнено" else "вимкнено"}")
            }
            is DashboardAction.AutoProtectToggled -> settings.setBleAutoProtect(action.enabled)
        }
    }

    private companion object {
        const val LAST_EVENTS = 5
    }
}
