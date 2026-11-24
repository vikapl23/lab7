package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.StatusRow
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardAction
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.cloudColor
import com.lab.vibrationanalyzer.presentation.theme.color
import androidx.compose.material.icons.outlined.Link

/** Статус інтернету, хмари (телеметрія + журнал подій) і Bluetooth-хаба. */
@Composable
fun ConnectionsCard(state: DashboardState, onAction: (DashboardAction) -> Unit, modifier: Modifier = Modifier) {
    val outbox = state.outbox
    SectionCard(title = "З'єднання", icon = Icons.Outlined.Link, accent = StatusColors.Info, modifier = modifier) {
        StatusRow(
            color = if (state.online) StatusColors.Normal else StatusColors.Critical,
            title = if (state.online) "Інтернет: є" else "Інтернет: НЕМАЄ",
            detail = if (state.online) null else "Дані накопичуються в БД і підуть, коли зв'язок повернеться"
        )
        StatusRow(color = cloudColor(state.cloudOk), title = "Телеметрія (ЛР3): ${state.cloudStatus.title}")
        val outboxColor = when {
            outbox.lastError != null -> StatusColors.Critical
            outbox.pending > 0 -> StatusColors.Warning
            outbox.lastSyncAtMs != null -> StatusColors.Normal
            else -> StatusColors.Muted
        }
        StatusRow(
            color = outboxColor,
            title = "Журнал подій → хмара: ${if (outbox.syncing) "відправка…" else "у черзі ${outbox.pending}"}",
            detail = "Відправлено: ${outbox.sentTotal} · остання синхронізація: ${outbox.lastSyncAtMs?.let(::formatTime) ?: "—"}" +
                (outbox.lastError?.let { "\nПомилка: $it" } ?: "") +
                (outbox.nextRetryInMs?.let { " · повтор через ${it / 1000} с" } ?: "")
        )
        if (outbox.backendName.isNotBlank()) CodeBlock(outbox.backendName)
        OutlinedButton(onClick = { onAction(DashboardAction.SyncNowClick) }) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Text("  Синхронізувати зараз")
        }

        HorizontalDivider()
        StatusRow(
            color = state.bleConnection.color(),
            title = "Bluetooth-хаб: ${state.bleConnection.label}",
            detail = state.hubStatus?.let { hub ->
                "Реле ${if (hub.relayOn) "ON (двигун працює)" else "OFF (двигун зупинено)"} · " +
                    "сирена ${if (hub.alarmOn) "ON" else "OFF"} · батарея ${hub.batteryPercent}%"
            }
        )
        if (state.bleConnection == BleConnectionState.DISCONNECTED) {
            OutlinedButton(onClick = { onAction(DashboardAction.ConnectHubClick) }) {
                Icon(Icons.Outlined.Hub, contentDescription = null)
                Text("  Підключити VibroHub-15")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionsCardOnlinePreview() {
    VibrationAnalyzerTheme { ConnectionsCard(DashboardPreviewData.normal, onAction = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionsCardOfflinePreview() {
    VibrationAnalyzerTheme {
        ConnectionsCard(DashboardPreviewData.critical.copy(bleConnection = BleConnectionState.DISCONNECTED), onAction = {})
    }
}
