package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import javax.inject.Inject

/** Видалити правило і записати це в журнал подій. */
class DeleteRuleUseCase @Inject constructor(
    private val repository: SmartRuleRepository,
    private val orchestrator: SmartSystemOrchestrator
) {
    suspend operator fun invoke(rule: SmartRule) {
        repository.delete(rule.id)
        orchestrator.logEvent(EventType.SYSTEM, "Видалено правило «${rule.name}»")
    }
}
