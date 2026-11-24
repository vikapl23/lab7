package com.lab.vibrationanalyzer.presentation.rules.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.rules.RulesAction
import com.lab.vibrationanalyzer.presentation.rules.preview.RulesPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Картка одного правила: назва, опис, перемикач, «Змінити» / «Видалити». */
@Composable
fun RuleCard(rule: SmartRule, active: Boolean, onAction: (RulesAction) -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (active) StatusColors.Rule.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rule.name, style = MaterialTheme.typography.titleSmall)
                    if (active) Pill("⚡ АКТИВНЕ", StatusColors.Rule, filled = true)
                }
                Switch(checked = rule.enabled, onCheckedChange = { onAction(RulesAction.EnabledToggled(rule, it)) })
            }
            Text(rule.description, style = MaterialTheme.typography.bodyMedium)
            EmptyHint("Пауза між спрацюваннями: ${rule.cooldownMs} мс")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onAction(RulesAction.EditClick(rule)) }) { Text("Змінити") }
                TextButton(onClick = { onAction(RulesAction.DeleteClick(rule)) }) {
                    Text("Видалити", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RuleCardPreview() {
    VibrationAnalyzerTheme {
        Column {
            RuleCard(RulesPreviewData.rules[0], active = true, onAction = {})
            RuleCard(RulesPreviewData.rules[1].copy(enabled = false), active = false, onAction = {})
        }
    }
}
