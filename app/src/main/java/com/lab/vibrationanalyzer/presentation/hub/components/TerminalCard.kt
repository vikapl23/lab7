package com.lab.vibrationanalyzer.presentation.hub.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Термінал: журнал обміну з пристроєм (у debug те саме йде в Logcat з тегом BLE_MOCK). */
@Composable
fun TerminalCard(lines: List<BleLogEntry>, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    // Автопрокрутка до останнього рядка
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.scrollToItem(lines.size - 1)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = StatusColors.TerminalBackground)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Термінал обміну",
                    color = StatusColors.TerminalText,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onClear) { Text("Очистити", color = StatusColors.TerminalTx) }
            }
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().height(280.dp)) {
                items(lines) { entry -> TerminalLine(entry) }
            }
        }
    }
}

@Preview
@Composable
private fun TerminalCardPreview() {
    VibrationAnalyzerTheme { TerminalCard(HubPreviewData.terminal, onClear = {}) }
}
