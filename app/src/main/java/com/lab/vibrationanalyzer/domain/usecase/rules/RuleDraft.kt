package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator

/** Те, що користувач увів у форму правила (числа — як текст, їх перевіряє RuleValidator). */
data class RuleDraft(
    val id: Long = 0,
    val name: String,
    val metric: RuleMetric,
    val operator: RuleOperator,
    val thresholdText: String,
    val action: RuleAction,
    val holdText: String,
    val cooldownText: String,
    val enabled: Boolean = true,
    val createdAt: Long = 0
)
