package com.lab.vibrationanalyzer.presentation.dashboard.preview

import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.HubStatus
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.OutboxState
import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.domain.model.StorageInfo
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState

/** Тестові стани для @Preview головного екрана. */
internal object DashboardPreviewData {
    private const val NOW = 1_732_450_000_000L

    val events = listOf(
        StateEvent(1, NOW, EventType.CRITICAL.name, "CRITICAL", 2.1f, message = "RMS 2.10 ≥ 1.50: сирена, RELAY:OFF", synced = true),
        StateEvent(2, NOW - 5_000, EventType.RULE.name, "WARNING", 0.9f, message = "Сильний рух по осі X"),
        StateEvent(3, NOW - 9_000, EventType.BLE.name, "WARNING", 0.8f, message = "RELAY:OFF → VibroHub-15", synced = true)
    )

    val normal = DashboardState(
        status = SystemStatus.NORMAL,
        rms = 0.18f,
        vibrationState = VibrationState.NORMAL,
        aiClass = VibrationClass.CALM,
        aiConfidence = 0.94f,
        lastEvents = events,
        totalEvents = 128,
        online = true,
        cloudStatus = SyncStatus.SYNCED,
        cloudOk = true,
        outbox = OutboxState(backendName = "Firebase REST", pending = 0, sentTotal = 125, lastSyncAtMs = NOW),
        bleConnection = BleConnectionState.CONNECTED,
        hubStatus = HubStatus(relayOn = true, batteryPercent = 87, packetsReceived = 42),
        storageInfo = StorageInfo(freeMb = 2048, databaseKb = 356)
    )

    val critical = normal.copy(
        status = SystemStatus.CRITICAL,
        rms = 2.35f,
        vibrationState = VibrationState.CRITICAL,
        aiClass = VibrationClass.TAMPER,
        aiConfidence = 0.91f,
        activeRules = listOf("Сильний рух по осі X", "ШІ бачить злом → сирена хаба"),
        criticalCount = 3,
        online = false,
        cloudStatus = SyncStatus.PENDING,
        cloudOk = false,
        outbox = OutboxState(backendName = "Firebase REST", pending = 14, lastError = "Немає інтернету", nextRetryInMs = 8_000),
        lastBleCommand = "RELAY:OFF",
        hubStatus = HubStatus(relayOn = false, batteryPercent = 86, packetsReceived = 44, alarmOn = true),
        storageInfo = StorageInfo(freeMb = 40, databaseKb = 9_800, low = true)
    )
}
