package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.monitor.MonitorState
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * ЛР7. Фільтр шуму: перемикач, порівняння «сире / після фільтра» і кнопка імпульсної завади.
 * Сценарій для звіту: фільтр ВИМК → кнопка → RMS стрибає вище критичного порогу (хибне спрацювання);
 * фільтр УВІМК → кнопка → RMS майже не змінюється, тривоги немає.
 */
@Composable
fun NoiseFilterCard(
    state: MonitorState,
    snapshot: VibrationSnapshot,
    onToggle: (Boolean) -> Unit,
    onSpike: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(
        title = "Фільтр шуму",
        subtitle = if (state.noiseFilterEnabled) "Увімкнено: ${state.noiseFilterDescription}"
        else "Вимкнено: викиди сенсора напряму потрапляють у RMS",
        icon = Icons.Outlined.FilterAlt,
        accent = StatusColors.Rule,
        modifier = modifier,
        trailing = { Switch(checked = state.noiseFilterEnabled, onCheckedChange = onToggle) }
    ) {
        CodeBlock("X сире %+.2f → після фільтра %+.2f м/с²".format(state.rawX, snapshot.x))
        OutlinedButton(onClick = onSpike) {
            Icon(Icons.Outlined.Bolt, contentDescription = null)
            Text("  Імпульсна завада (+25 м/с², 1 відлік)")
        }
        if (state.spikesInjected > 0) {
            EmptyHint(
                "Завад додано: ${state.spikesInjected}. Стан зараз: ${snapshot.state.title}, RMS %.2f".format(snapshot.rms)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NoiseFilterCardPreview() {
    VibrationAnalyzerTheme {
        NoiseFilterCard(MonitorPreviewData.running, MonitorPreviewData.snapshot, onToggle = {}, onSpike = {})
    }
}
