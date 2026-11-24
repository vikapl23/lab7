package com.lab.vibrationanalyzer.presentation.rules

import com.lab.vibrationanalyzer.presentation.ai.components.color

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private val ColorActive = Color(0xFF00838F)
private val ColorError = Color(0xFFC62828)

/** ЛР7. Екран «Правила»: користувач сам налаштовує smart-сценарії «Якщо X > 10 → вібрація». */
@Composable
fun RulesScreen(vm: RulesViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is RulesEvent.ShowMessage -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }
    RulesContent(state, vm::onAction, modifier)
}

@Composable
fun RulesContent(state: RulesState, onAction: (RulesAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Smart-сценарії", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "ЯКЩО показник порівняно з порогом тримається заданий час — ТОДІ виконується дія. " +
                "Правила зберігаються в БД і діють на будь-якій вкладці.",
            style = MaterialTheme.typography.bodySmall
        )
        LiveValuesCard(state)
        RuleFormCard(state, onAction)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Правила (${state.rules.size}) · спрацювань за сеанс: ${state.firedCount}",
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onAction(RulesAction.RestoreDefaultsClick) }) { Text("Стандартні") }
        }
        if (state.rules.isEmpty()) Text("Правил немає. Додайте перше правило у формі вище.")
        state.rules.forEach { rule ->
            RuleCard(rule, active = rule.id in state.activeRuleIds, onAction = onAction)
        }
        state.lastFired?.let {
            Text("Останнє спрацювання: $it", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Поточні значення показників — підказка, який поріг обрати. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveValuesCard(state: RulesState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("📟 Поточні значення (після фільтра шуму)", fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RuleMetric.entries.forEach { m ->
                    val v = state.liveValues[m]
                    Text(
                        "${m.title}: ${v?.let { String.format(Locale.US, "%.2f", it) } ?: "—"} ${m.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleFormCard(state: RulesState, onAction: (RulesAction) -> Unit) {
    val f = state.form
    val editing = f.editingId != 0L
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (editing) "✏️ Редагування правила" else "➕ Нове правило", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = f.name,
                onValueChange = { onAction(RulesAction.NameChanged(it)) },
                label = { Text("Назва (необов'язково)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("ЯКЩО", fontWeight = FontWeight.Bold)
            Dropdown(
                label = "Показник",
                selected = "${f.metric.title}, ${f.metric.unit}",
                options = RuleMetric.entries,
                optionText = { "${it.title}, ${it.unit}" },
                onSelect = { onAction(RulesAction.MetricChanged(it)) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RuleOperator.entries.forEach { op ->
                    FilterChip(
                        selected = f.operator == op,
                        onClick = { onAction(RulesAction.OperatorChanged(op)) },
                        label = { Text(op.symbol, style = MaterialTheme.typography.titleMedium) }
                    )
                }
            }
            OutlinedTextField(
                value = f.threshold,
                onValueChange = { onAction(RulesAction.ThresholdChanged(it)) },
                label = { Text("Поріг, ${f.metric.unit}") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Text("ТОДІ", fontWeight = FontWeight.Bold)
            Dropdown(
                label = "Дія",
                selected = f.action.title,
                options = RuleAction.entries,
                optionText = { it.title },
                onSelect = { onAction(RulesAction.ActionChanged(it)) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = f.holdMs,
                    onValueChange = { onAction(RulesAction.HoldChanged(it)) },
                    label = { Text("Утримання, мс") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = f.cooldownMs,
                    onValueChange = { onAction(RulesAction.CooldownChanged(it)) },
                    label = { Text("Пауза, мс") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Утримання — скільки умова має триматися (захист від одиночних викидів). " +
                    "Пауза — мінімальний час між повторними спрацюваннями.",
                style = MaterialTheme.typography.bodySmall
            )
            state.formError?.let { Text(it, color = ColorError, fontWeight = FontWeight.SemiBold) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAction(RulesAction.SaveClick) }) { Text(if (editing) "Зберегти зміни" else "Додати правило") }
                if (editing) OutlinedButton(onClick = { onAction(RulesAction.CancelEditClick) }) { Text("Скасувати") }
            }
        }
    }
}

/** Простий випадний список: кнопка з поточним значенням + DropdownMenu. */
@Composable
private fun <T> Dropdown(
    label: String,
    selected: String,
    options: List<T>,
    optionText: (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: $selected ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionText(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun RuleCard(rule: SmartRule, active: Boolean, onAction: (RulesAction) -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = if (active) CardDefaults.cardColors(containerColor = ColorActive.copy(alpha = 0.18f))
        else CardDefaults.cardColors()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(rule.name, fontWeight = FontWeight.SemiBold)
                    if (active) {
                        Box(
                            Modifier
                                .background(ColorActive, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("⚡ АКТИВНЕ", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Switch(checked = rule.enabled, onCheckedChange = { onAction(RulesAction.EnabledToggled(rule, it)) })
            }
            Text(rule.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Пауза між спрацюваннями: ${rule.cooldownMs} мс",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onAction(RulesAction.EditClick(rule)) }) { Text("Змінити") }
                TextButton(onClick = { onAction(RulesAction.DeleteClick(rule)) }) { Text("Видалити", color = ColorError) }
            }
        }
    }
}
