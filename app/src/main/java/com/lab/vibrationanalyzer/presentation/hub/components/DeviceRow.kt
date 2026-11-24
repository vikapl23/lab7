package com.lab.vibrationanalyzer.presentation.hub.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Знайдений BLE-пристрій: назва, MAC, RSSI, чи підтримується, кнопка «Підключити». */
@Composable
fun DeviceRow(device: BleDevice, canConnect: Boolean, onConnect: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(device.name, style = MaterialTheme.typography.titleSmall)
            Text("${device.address} · RSSI ${device.rssi} дБм", style = AppTextStyles.code, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (device.isSupported) Pill("Сервіс VibroHub ✓", StatusColors.Normal) else Pill("Не підтримується", StatusColors.Muted)
        }
        FilledTonalButton(onClick = onConnect, enabled = canConnect) { Text("Підключити") }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceRowPreview() {
    VibrationAnalyzerTheme {
        Column {
            DeviceRow(HubPreviewData.hub, canConnect = true, onConnect = {})
            DeviceRow(HubPreviewData.other, canConnect = true, onConnect = {})
        }
    }
}
