package com.lab.vibrationanalyzer.presentation.hub.preview

import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind
import com.lab.vibrationanalyzer.domain.device.ble.HubStatus
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.presentation.hub.HubState
import java.util.UUID

/** Тестові стани для @Preview екрана «Смарт-хаб». */
internal object HubPreviewData {
    private const val NOW = 1_732_450_000_000L

    val hub = BleDevice("VibroHub-15", "AA:BB:CC:15:00:01", -48, listOf(VibroHubProfile.SERVICE_UUID))
    val other = BleDevice("Mi Band 7", "C4:7C:8D:11:22:33", -81, listOf(UUID(0, 1)))

    val terminal = listOf(
        BleLogEntry(BleLogKind.SYS, "Підключення до VibroHub-15…", NOW - 3_000),
        BleLogEntry(BleLogKind.TX, "STATUS?", NOW - 2_000),
        BleLogEntry(BleLogKind.RX, "RELAY:ON;BAT:87", NOW - 1_900),
        BleLogEntry(BleLogKind.ERR, "Пакет втрачено, повтор", NOW - 500)
    )

    val disconnected = HubState(devices = listOf(hub, other))

    val connected = HubState(
        devices = listOf(hub, other),
        connection = BleConnectionState.DATA_TRANSFER,
        connectedDevice = hub,
        hubStatus = HubStatus(relayOn = true, batteryPercent = 87, packetsReceived = 42),
        packetsDelivered = 40,
        packetsFailed = 2,
        commandText = "STATUS?",
        terminal = terminal
    )
}
