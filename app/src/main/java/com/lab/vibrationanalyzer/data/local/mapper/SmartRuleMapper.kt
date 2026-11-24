package com.lab.vibrationanalyzer.data.local.mapper

import com.lab.vibrationanalyzer.data.local.dao.SmartRuleDao
import com.lab.vibrationanalyzer.data.local.entity.SmartRuleEntity
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

fun SmartRule.toEntity() = SmartRuleEntity(
    id = id,
    name = name,
    metric = metric.name,
    operator = operator.name,
    threshold = threshold,
    action = action.name,
    holdMs = holdMs,
    cooldownMs = cooldownMs,
    enabled = enabled,
    createdAt = createdAt
)

fun SmartRuleEntity.toDomain(): SmartRule? {
    val m = RuleMetric.entries.firstOrNull { it.name == metric } ?: return null
    val op = RuleOperator.entries.firstOrNull { it.name == operator } ?: return null
    val a = RuleAction.entries.firstOrNull { it.name == action } ?: return null
    return SmartRule(id, name, m, op, threshold, a, holdMs, cooldownMs, enabled, createdAt)
}
