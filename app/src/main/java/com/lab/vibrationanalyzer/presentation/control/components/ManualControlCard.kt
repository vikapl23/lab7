package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Manual Control: примусове ввімкнення/вимкнення актуаторів. */
@Composable
fun ManualControlCard(state: ControlState, onAction: (ControlAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Ручне керування",
        subtitle = "«Увімк»/«Вимк» мають найвищий пріоритет. «Авто» віддає керування хмарі й порогу.",
        icon = Icons.Outlined.PanTool,
        accent = StatusColors.Manual,
        modifier = modifier
    ) {
        ManualModeRow("Прожектор", state.manualTorch, onSelect = { onAction(ControlAction.ManualTorchChanged(it)) })
        ManualModeRow("Сирена", state.manualAlarm, onSelect = { onAction(ControlAction.ManualAlarmChanged(it)) })
        OutlinedButton(onClick = { onAction(ControlAction.TestVibrationClick) }) {
            Icon(Icons.Outlined.Vibration, contentDescription = null)
            Text("  Тест вібросигналу")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ManualControlCardPreview() {
    VibrationAnalyzerTheme { ManualControlCard(ControlPreviewData.idle, onAction = {}) }
}
