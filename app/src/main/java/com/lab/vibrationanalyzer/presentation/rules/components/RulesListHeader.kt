package com.lab.vibrationanalyzer.presentation.rules.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Заголовок списку: кількість правил, спрацювань і кнопка «Стандартні». */
@Composable
fun RulesListHeader(count: Int, firedCount: Int, onRestoreDefaults: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Правила ($count) · спрацювань за сеанс: $firedCount",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onRestoreDefaults) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null)
            Text(" Стандартні")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RulesListHeaderPreview() {
    VibrationAnalyzerTheme { RulesListHeader(count = 3, firedCount = 4, onRestoreDefaults = {}) }
}
