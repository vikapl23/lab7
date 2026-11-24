package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.cloud.CloudAction
import com.lab.vibrationanalyzer.presentation.cloud.CloudState
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Налаштування відправки: інтервал і Δ. Повзунки обмежують значення, тому некоректного введення тут бути не може. */
@Composable
fun CloudSettingsCard(state: CloudState, onAction: (CloudAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Відправляти дані в хмару",
        icon = Icons.Outlined.Tune,
        modifier = modifier,
        trailing = { Switch(checked = state.syncEnabled, onCheckedChange = { onAction(CloudAction.SyncToggled(it)) }) }
    ) {
        Text("Інтервал: кожні ${state.intervalSec} с")
        Slider(
            value = state.intervalSec.toFloat(),
            onValueChange = { onAction(CloudAction.IntervalChanged(it.toInt())) },
            valueRange = 1f..30f,
            steps = 28
        )
        Text("Δ: позачергова відправка при зміні на %.1f м/с²".format(state.delta))
        Slider(
            value = state.delta,
            onValueChange = { onAction(CloudAction.DeltaChanged((it * 10).toInt() / 10f)) },
            valueRange = 0.2f..5f
        )
        EmptyHint(
            "Акселерометр дає ~50 відліків/с, а в хмару йде один запис раз на інтервал " +
                "або коли RMS чи X/Y/Z змінились на Δ (не частіше ніж раз на 1 с)."
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudSettingsCardPreview() {
    VibrationAnalyzerTheme { CloudSettingsCard(CloudPreviewData.synced, onAction = {}) }
}
