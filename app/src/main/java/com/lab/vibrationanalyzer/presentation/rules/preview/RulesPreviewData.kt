package com.lab.vibrationanalyzer.presentation.rules.preview

import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.presentation.rules.RuleForm
import com.lab.vibrationanalyzer.presentation.rules.RulesState

/** Тестові стани для @Preview екрана «Правила». */
internal object RulesPreviewData {
    val rules = SmartRule.defaults(nowMs = 0).mapIndexed { i, r -> r.copy(id = i + 1L) }

    val state = RulesState(
        rules = rules,
        activeRuleIds = setOf(1L),
        liveValues = mapOf(RuleMetric.AXIS_X to 10.4f, RuleMetric.RMS to 0.82f, RuleMetric.AI_TAMPER to 12f),
        firedCount = 4,
        lastFired = "Сильний рух по осі X · 12:41:07"
    )

    val editingWithError = state.copy(
        form = RuleForm(editingId = 1, name = "Сильний рух", threshold = "abc"),
        formError = "Поріг має бути числом, наприклад 10 або 1.5"
    )
}
