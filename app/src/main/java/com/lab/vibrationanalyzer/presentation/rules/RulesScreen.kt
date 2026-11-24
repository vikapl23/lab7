package com.lab.vibrationanalyzer.presentation.rules

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.rules.components.LiveValuesCard
import com.lab.vibrationanalyzer.presentation.rules.components.RuleCard
import com.lab.vibrationanalyzer.presentation.rules.components.RuleFormCard
import com.lab.vibrationanalyzer.presentation.rules.components.RulesListHeader
import com.lab.vibrationanalyzer.presentation.rules.preview.RulesPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** ЛР7. Екран «Правила»: користувач сам налаштовує smart-сценарії «Якщо X > 10 → вібрація». */
@Composable
fun RulesScreen(vm: RulesViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is RulesEvent.ShowMessage -> snackbar.showInfo(event.text)
                is RulesEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }
    RulesContent(state, vm::onAction, modifier)
}

@Composable
fun RulesContent(state: RulesState, onAction: (RulesAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader(
            "Smart-сценарії",
            subtitle = "ЯКЩО показник тримається за порогом заданий час — ТОДІ виконується дія. " +
                "Правила зберігаються в БД і діють на будь-якій вкладці."
        )
        LiveValuesCard(state)
        RuleFormCard(state, onAction)
        RulesListHeader(state.rules.size, state.firedCount, onRestoreDefaults = { onAction(RulesAction.RestoreDefaultsClick) })
        if (state.rules.isEmpty()) EmptyHint("Правил немає. Додайте перше правило у формі вище.")
        state.rules.forEach { rule -> RuleCard(rule, active = rule.id in state.activeRuleIds, onAction = onAction) }
        state.lastFired?.let { EmptyHint("Останнє спрацювання: $it") }
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun RulesContentPreview() {
    VibrationAnalyzerTheme { RulesContent(RulesPreviewData.state, onAction = {}) }
}
