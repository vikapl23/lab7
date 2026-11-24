package com.lab.vibrationanalyzer.presentation.control.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.ManualMode
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Вибір режиму одного актуатора: Авто / Увімк / Вимк. */
@Composable
fun ManualModeRow(title: String, selected: ManualMode, onSelect: (ManualMode) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        ChoiceChips(options = ManualMode.entries, selected = selected, label = { it.title }, onSelect = onSelect)
    }
}

@Preview(showBackground = true)
@Composable
private fun ManualModeRowPreview() {
    VibrationAnalyzerTheme { ManualModeRow("Прожектор", ManualMode.AUTO, onSelect = {}) }
}
