package com.lab.vibrationanalyzer.presentation.rules.components

import com.lab.vibrationanalyzer.presentation.hub.components.symbol
import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.rules.RulesAction
import com.lab.vibrationanalyzer.presentation.rules.RulesState
import com.lab.vibrationanalyzer.presentation.rules.preview.RulesPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Форма «нове правило / редагування»: ЯКЩО показник ? поріг (≥ N мс) → ТОДІ дія. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleFormCard(state: RulesState, onAction: (RulesAction) -> Unit, modifier: Modifier = Modifier) {
    val f = state.form
    val editing = f.editingId != 0L
    val hasError = state.formError != null
    SectionCard(
        title = if (editing) "Редагування правила" else "Нове правило",
        icon = if (editing) Icons.Outlined.Edit else Icons.Outlined.AddCircleOutline,
        accent = MaterialTheme.colorScheme.secondary,
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        OutlinedTextField(
            value = f.name,
            onValueChange = { onAction(RulesAction.NameChanged(it)) },
            label = { Text("Назва (необов'язково)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        Text("ЯКЩО", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        LabeledDropdown(
            label = "Показник",
            selected = "${f.metric.title}, ${f.metric.unit}",
            options = RuleMetric.entries,
            optionText = { "${it.title}, ${it.unit}" },
            onSelect = { onAction(RulesAction.MetricChanged(it)) },
            modifier = Modifier.fillMaxWidth()
        )
        ChoiceChips(
            options = RuleOperator.entries,
            selected = f.operator,
            label = { it.symbol },
            onSelect = { onAction(RulesAction.OperatorChanged(it)) }
        )
        OutlinedTextField(
            value = f.threshold,
            onValueChange = { onAction(RulesAction.ThresholdChanged(it)) },
            label = { Text("Поріг, ${f.metric.unit}") },
            supportingText = { Text("Допустимо: ${f.metric.min.toInt()}…${f.metric.max.toInt()} ${f.metric.unit}") },
            singleLine = true,
            isError = hasError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        Text("ТОДІ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        LabeledDropdown(
            label = "Дія",
            selected = f.action.title,
            options = RuleAction.entries,
            optionText = { it.title },
            onSelect = { onAction(RulesAction.ActionChanged(it)) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = f.holdMs,
                onValueChange = { onAction(RulesAction.HoldChanged(it)) },
                label = { Text("Утримання, мс") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = f.cooldownMs,
                onValueChange = { onAction(RulesAction.CooldownChanged(it)) },
                label = { Text("Пауза, мс") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f)
            )
        }
        EmptyHint(
            "Утримання — скільки умова має триматися (захист від одиночних викидів). " +
                "Пауза — мінімальний час між повторними спрацюваннями."
        )
        state.formError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onAction(RulesAction.SaveClick) }) { Text(if (editing) "Зберегти зміни" else "Додати правило") }
            if (editing) OutlinedButton(onClick = { onAction(RulesAction.CancelEditClick) }) { Text("Скасувати") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RuleFormCardPreview() {
    VibrationAnalyzerTheme { RuleFormCard(RulesPreviewData.state, onAction = {}) }
}

@Preview(showBackground = true)
@Composable
private fun RuleFormCardErrorPreview() {
    VibrationAnalyzerTheme { RuleFormCard(RulesPreviewData.editingWithError, onAction = {}) }
}
