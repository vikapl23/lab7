package com.lab.vibrationanalyzer.presentation.theme

import androidx.compose.ui.graphics.Color
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind
import com.lab.vibrationanalyzer.domain.model.ChannelStatus
import com.lab.vibrationanalyzer.domain.model.CommandSource
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationState

// ЛР7. Єдине місце, де стан із domain перетворюється на колір. Раніше кожен екран мав свої
// приватні ColorNormal/ColorCritical з трохи різними відтінками.

fun SystemStatus.color(): Color = when (this) {
    SystemStatus.NORMAL -> StatusColors.Normal
    SystemStatus.WARNING -> StatusColors.Warning
    SystemStatus.CRITICAL -> StatusColors.Critical
}

fun VibrationState.color(): Color = when (this) {
    VibrationState.NORMAL -> StatusColors.Normal
    VibrationState.ELEVATED -> StatusColors.Warning
    VibrationState.CRITICAL -> StatusColors.Critical
}

fun VibrationClass.color(): Color = when (this) {
    VibrationClass.CALM -> StatusColors.Normal
    VibrationClass.TOUCH -> StatusColors.Manual
    VibrationClass.MACHINE -> StatusColors.Warning
    VibrationClass.TAMPER -> StatusColors.Critical
}

fun BleConnectionState.color(): Color = when (this) {
    BleConnectionState.CONNECTED, BleConnectionState.DATA_TRANSFER -> StatusColors.Normal
    BleConnectionState.CONNECTING, BleConnectionState.RECONNECTING -> StatusColors.Warning
    BleConnectionState.DISCONNECTED -> StatusColors.Muted
}

fun BleLogKind.color(): Color = when (this) {
    BleLogKind.TX -> StatusColors.TerminalTx
    BleLogKind.RX -> StatusColors.TerminalRx
    BleLogKind.SYS -> StatusColors.TerminalSys
    BleLogKind.ERR -> StatusColors.TerminalErr
}

fun ChannelStatus.color(): Color = when (this) {
    ChannelStatus.CONNECTED -> StatusColors.Normal
    ChannelStatus.CONNECTING -> StatusColors.Warning
    ChannelStatus.RECONNECTING -> StatusColors.Critical
    ChannelStatus.STOPPED, ChannelStatus.NOT_CONFIGURED -> StatusColors.Muted
}

/** null — кольору немає, рядок малюється звичайним кольором тексту. */
fun EventType.colorOrNull(): Color? = when (this) {
    EventType.CRITICAL -> StatusColors.Critical
    EventType.RULE -> StatusColors.Rule
    EventType.BLE -> StatusColors.Info
    EventType.RECOVERED -> StatusColors.Normal
    EventType.AI -> StatusColors.Ai
    else -> null
}

/** Колір віртуальної лампи залежить від того, ХТО її ввімкнув. */
fun lampColor(on: Boolean, source: CommandSource?): Color = when {
    !on -> StatusColors.Muted
    source == CommandSource.CLOUD -> StatusColors.Info
    source == CommandSource.MANUAL -> StatusColors.Manual
    source == CommandSource.AI -> StatusColors.Ai
    source == CommandSource.RULE -> StatusColors.Rule
    else -> StatusColors.Critical
}

/** Результат останнього запиту в хмару: true — зелений, false — червоний, null — сірий. */
fun cloudColor(ok: Boolean?): Color = when (ok) {
    true -> StatusColors.Normal
    false -> StatusColors.Critical
    null -> StatusColors.Muted
}
