package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.engine.RuleValidator
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import javax.inject.Inject

/**
 * Перевірити форму і зберегти правило. Некоректна форма → ValidationException
 * (бізнес-помилка, її текст показується користувачу), помилка БД → технічна.
 * Подія «Додано/Змінено правило» пишеться в журнал (Room → Firebase).
 */
class SaveRuleUseCase @Inject constructor(
    private val repository: SmartRuleRepository,
    private val orchestrator: SmartSystemOrchestrator
) {
    suspend operator fun invoke(draft: RuleDraft): SmartRule {
        val rule = RuleValidator.validate(
            id = draft.id,
            name = draft.name,
            metric = draft.metric,
            operator = draft.operator,
            thresholdText = draft.thresholdText,
            action = draft.action,
            holdText = draft.holdText,
            cooldownText = draft.cooldownText,
            enabled = draft.enabled,
            createdAt = draft.createdAt
        ).getOrThrow()
        val id = repository.save(rule)
        val verb = if (rule.id == 0L) "Додано" else "Змінено"
        orchestrator.logEvent(EventType.SYSTEM, "$verb правило: ${rule.description}")
        return rule.copy(id = id)
    }
}
