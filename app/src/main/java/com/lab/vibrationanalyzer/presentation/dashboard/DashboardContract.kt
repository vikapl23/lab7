package com.lab.vibrationanalyzer.presentation.dashboard

import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.HubStatus
import com.lab.vibrationanalyzer.data.sync.OutboxState
import com.lab.vibrationanalyzer.data.repository.StorageHealth
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.data.local.entity.StateEvent
import com.lab.vibrationanalyzer.domain.system.StorageInfo
import com.lab.vibrationanalyzer.domain.model.SystemStatus

// ЛР7. State головного екрана Dashboard — усе, що видно на ньому. Тільки val.
data class DashboardState(
    // Віджет поточного стану (ML-модель + пороги)
    val status: SystemStatus = SystemStatus.NORMAL,
    val rms: Float = 0f,
    val vibrationState: VibrationState? = null,
    val aiClass: VibrationClass? = null,
    val aiConfidence: Float = 0f,
    val aiAnomaly: Boolean = false,
    // Останні 5 записів із БД (таблиця state_events)
    val lastEvents: List<StateEvent> = emptyList(),
    val totalEvents: Int = 0,
    // Хмара: телеметрія (ЛР3) і журнал подій (ЛР7)
    val online: Boolean = false,
    val cloudStatus: SyncStatus = SyncStatus.IDLE,
    val cloudOk: Boolean? = null,
    val outbox: OutboxState = OutboxState(),
    // Bluetooth-мок
    val bleConnection: BleConnectionState = BleConnectionState.DISCONNECTED,
    val hubStatus: HubStatus? = null,
    val lastBleCommand: String? = null,
    // Актуатори і правила
    val actuatorActive: Boolean = false,
    val activeRules: List<String> = emptyList(),
    val lastRuleFired: String? = null,
    val criticalCount: Int = 0,
    // Надійність
    val storage: StorageHealth = StorageHealth(),
    val storageInfo: StorageInfo = StorageInfo(),
    val noiseFilter: Boolean = true,
    val bleAutoProtect: Boolean = true
)

sealed interface DashboardAction {
    data object RelayOffClick : DashboardAction
    data object RelayOnClick : DashboardAction
    data object HubAlarmOffClick : DashboardAction
    data object ConnectHubClick : DashboardAction
    data object SyncNowClick : DashboardAction
    data class NoiseFilterToggled(val enabled: Boolean) : DashboardAction
    data class AutoProtectToggled(val enabled: Boolean) : DashboardAction
}
