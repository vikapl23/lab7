package com.lab.vibrationanalyzer.presentation.hub.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind
import com.lab.vibrationanalyzer.presentation.common.format.formatTimeMillis
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Символ напрямку в терміналі: → відправлено, ← отримано. */
fun BleLogKind.symbol(): String = when (this) {
    BleLogKind.TX -> "→"
    BleLogKind.RX -> "←"
    BleLogKind.SYS -> "•"
    BleLogKind.ERR -> "!"
}

/** Один рядок терміналу BLE. */
@Composable
fun TerminalLine(entry: BleLogEntry, modifier: Modifier = Modifier) {
    Text(
        "${formatTimeMillis(entry.timeMs)} ${entry.kind.symbol()} ${entry.message}",
        modifier = modifier,
        color = entry.kind.color(),
        style = AppTextStyles.terminal
    )
}

@Preview
@Composable
private fun TerminalLinePreview() {
    VibrationAnalyzerTheme {
        Column(Modifier.background(StatusColors.TerminalBackground)) {
            HubPreviewData.terminal.forEach { TerminalLine(it) }
        }
    }
}
