package com.lab.vibrationanalyzer.presentation.settings.components

import com.lab.vibrationanalyzer.domain.engine.DecisionEngine
import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationImportant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.settings.SettingsAction
import com.lab.vibrationanalyzer.presentation.settings.SettingsState
import com.lab.vibrationanalyzer.presentation.settings.preview.SettingsPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Форма порогів тривоги: 5 полів + «Зберегти» / «Скасувати зміни» / «Стандартні». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThresholdsCard(state: SettingsState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Пороги тривоги",
        subtitle = "Діють одразу після збереження: DecisionEngine, шкала RMS, графіки",
        icon = Icons.Outlined.NotificationImportant,
        accent = StatusColors.Critical,
        modifier = modifier
    ) {
        val fields = ThresholdField.entries
        fields.forEachIndexed { i, field ->
            ThresholdInputField(
                field = field,
                value = state.inputs[field].orEmpty(),
                error = state.errors[field],
                onValueChange = { onAction(SettingsAction.InputChanged(field, it)) },
                imeAction = if (i == fields.lastIndex) ImeAction.Done else ImeAction.Next
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(onClick = { onAction(SettingsAction.SaveClick) }, enabled = state.canSave) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isSaving) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Зберегти")
                }
            }
            OutlinedButton(onClick = { onAction(SettingsAction.DiscardClick) }, enabled = state.isDirty) { Text("Скасувати зміни") }
            TextButton(onClick = { onAction(SettingsAction.ResetDefaultsClick) }, enabled = !state.isDefault) { Text("Стандартні") }
        }
        EmptyHint(
            "Зараз діє: увага ≥ ${state.saved.valueOf(ThresholdField.WARNING_RMS)} м/с², " +
                "критично ≥ ${state.saved.valueOf(ThresholdField.CRITICAL_RMS)} м/с², " +
                "зняття тривоги < ${"%.2f".format(state.saved.releaseRms)} м/с²"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ThresholdsCardPreview() {
    VibrationAnalyzerTheme { ThresholdsCard(SettingsPreviewData.dirty, onAction = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ThresholdsCardErrorsPreview() {
    VibrationAnalyzerTheme { ThresholdsCard(SettingsPreviewData.withErrors, onAction = {}) }
}
