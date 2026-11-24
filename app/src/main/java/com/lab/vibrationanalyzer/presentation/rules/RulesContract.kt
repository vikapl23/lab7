package com.lab.vibrationanalyzer.presentation.rules

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule

/** ЛР7. Поля форми «нове правило» (тексти — як ввів користувач, перевіряє RuleValidator). */
data class RuleForm(
    val editingId: Long = 0,          // 0 — створюємо нове правило, інакше — редагуємо існуюче
    val name: String = "",
    val metric: RuleMetric = RuleMetric.AXIS_X,
    val operator: RuleOperator = RuleOperator.GT,
    val threshold: String = "10",
    val action: RuleAction = RuleAction.VIBRATE,
    val holdMs: String = "200",
    val cooldownMs: String = "5000",
    val enabled: Boolean = true,
    val createdAt: Long = 0
)

// State екрана «Правила».
data class RulesState(
    val rules: List<SmartRule> = emptyList(),
    val activeRuleIds: Set<Long> = emptySet(),
    val liveValues: Map<RuleMetric, Float?> = emptyMap(),   // поточні значення показників
    val form: RuleForm = RuleForm(),
    val formError: String? = null,
    val firedCount: Int = 0,
    val lastFired: String? = null
)

sealed interface RulesAction {
    data class NameChanged(val value: String) : RulesAction
    data class MetricChanged(val value: RuleMetric) : RulesAction
    data class OperatorChanged(val value: RuleOperator) : RulesAction
    data class ThresholdChanged(val value: String) : RulesAction
    data class ActionChanged(val value: RuleAction) : RulesAction
    data class HoldChanged(val value: String) : RulesAction
    data class CooldownChanged(val value: String) : RulesAction
    data object SaveClick : RulesAction
    data object CancelEditClick : RulesAction
    data class EditClick(val rule: SmartRule) : RulesAction
    data class DeleteClick(val rule: SmartRule) : RulesAction
    data class EnabledToggled(val rule: SmartRule, val enabled: Boolean) : RulesAction
    data object RestoreDefaultsClick : RulesAction
}

sealed interface RulesEvent {
    data class ShowMessage(val text: String) : RulesEvent
    data class ShowError(val text: String) : RulesEvent
}
