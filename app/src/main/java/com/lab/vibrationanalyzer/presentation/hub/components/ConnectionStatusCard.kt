package com.lab.vibrationanalyzer.presentation.hub.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.hub.HubAction
import com.lab.vibrationanalyzer.presentation.hub.HubState
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Індикатор статусу з'єднання: Connected / Disconnected + пристрій. */
@Composable
fun ConnectionStatusCard(state: HubState, onAction: (HubAction) -> Unit, modifier: Modifier = Modifier) {
    val device = state.connectedDevice
    SectionCard(
        title = state.connection.label,
        subtitle = if (device != null) "${device.name} · ${device.address}" else "Пристрій не підключено",
        icon = if (state.connection.isConnected) Icons.Outlined.Bluetooth else Icons.Outlined.BluetoothDisabled,
        accent = state.connection.color(),
        modifier = modifier
    ) {
        if (device != null) {
            OutlinedButton(onClick = { onAction(HubAction.DisconnectClick) }) {
                Text("Відключитися", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionStatusCardPreview() {
    VibrationAnalyzerTheme { ConnectionStatusCard(HubPreviewData.connected, onAction = {}) }
}
