package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Імітація зносу обладнання: синтетична вібрація 7 Гц і шум. */
@Composable
fun SimulationCard(
    enabled: Boolean,
    level: Float,
    onEnabledChange: (Boolean) -> Unit,
    onLevelChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(
        title = "Імітація зносу",
        subtitle = "Додає до сенсора вібрацію 7 Гц (дисбаланс) і шум (люфт)",
        icon = Icons.Outlined.Science,
        accent = StatusColors.Manual,
        modifier = modifier,
        trailing = { Switch(checked = enabled, onCheckedChange = onEnabledChange) }
    ) {
        if (enabled) {
            Text("Рівень зносу: %.0f %%".format(level * 100))
            Slider(value = level, onValueChange = onLevelChange)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SimulationCardPreview() {
    VibrationAnalyzerTheme { SimulationCard(enabled = true, level = 0.6f, onEnabledChange = {}, onLevelChange = {}) }
}
