package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.ManualMode
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardAction
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * Кнопки швидкого керування актуаторами (телефон) і смарт-хабом (BLE).
 * Кнопки телефона йдуть у ControlViewModel — той самий DecisionEngine, що й на вкладці «Керування».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickControlsCard(
    state: DashboardState,
    control: ControlState,
    onAction: (DashboardAction) -> Unit,
    onControl: (ControlAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val decision = control.decision
    val silenced = control.manualAlarm == ManualMode.OFF
    SectionCard(title = "Швидке керування", icon = Icons.Outlined.ToggleOn, modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ActuatorIndicator("Сирена", decision?.alarmActive == true, decision?.alarmSource?.title)
            ActuatorIndicator("Прожектор", control.torchOn, decision?.torchSource?.title)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalButton(onClick = { onControl(ControlAction.TestVibrationClick) }) { Text("📳 Тест сирени") }
            FilterChip(
                selected = silenced,
                onClick = {
                    onControl(ControlAction.ManualAlarmChanged(if (silenced) ManualMode.AUTO else ManualMode.OFF))
                },
                label = { Text(if (silenced) "🔕 Тиша (натисніть → Авто)" else "🔕 Тиша") }
            )
        }
        Text("Прожектор", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = ManualMode.entries,
            selected = control.manualTorch,
            label = { it.title },
            onSelect = { onControl(ControlAction.ManualTorchChanged(it)) }
        )
        HorizontalDivider()
        Text("Смарт-хаб VibroHub-15 (BLE)", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { onAction(DashboardAction.RelayOffClick) }) { Text("⛔ Реле OFF") }
            OutlinedButton(onClick = { onAction(DashboardAction.RelayOnClick) }) { Text("▶ Реле ON") }
            OutlinedButton(onClick = { onAction(DashboardAction.HubAlarmOffClick) }) { Text("🔇 Сирена хаба OFF") }
        }
        state.lastBleCommand?.let { CodeBlock("Остання команда на хаб: $it") }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickControlsCardPreview() {
    VibrationAnalyzerTheme {
        QuickControlsCard(DashboardPreviewData.critical, ControlPreviewData.alarm, onAction = {}, onControl = {})
    }
}
