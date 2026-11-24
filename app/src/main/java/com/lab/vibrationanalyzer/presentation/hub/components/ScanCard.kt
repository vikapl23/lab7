package com.lab.vibrationanalyzer.presentation.hub.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BluetoothSearching
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.hub.HubAction
import com.lab.vibrationanalyzer.presentation.hub.HubState
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Кнопка «Пошук пристроїв», прогрес під час сканування і список знайдених. */
@Composable
fun ScanCard(state: HubState, onAction: (HubAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Знайдені пристрої: ${state.devices.size}",
        icon = Icons.Outlined.BluetoothSearching,
        accent = StatusColors.Info,
        modifier = modifier
    ) {
        Button(onClick = { onAction(HubAction.ScanClick) }, enabled = !state.isScanning, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.isScanning) "Сканування…" else "Пошук пристроїв")
        }
        if (state.isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.devices.isEmpty() && !state.isScanning) EmptyHint("Натисніть «Пошук пристроїв»")
        state.devices.forEach { device ->
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            DeviceRow(
                device = device,
                canConnect = state.connection == BleConnectionState.DISCONNECTED,
                onConnect = { onAction(HubAction.ConnectClick(device)) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ScanCardPreview() {
    VibrationAnalyzerTheme { ScanCard(HubPreviewData.disconnected, onAction = {}) }
}
