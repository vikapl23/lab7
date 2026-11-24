package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Список smart-правил, що оновлюється після кожної зміни в БД. */
class ObserveRulesUseCase @Inject constructor(private val repository: SmartRuleRepository) {
    operator fun invoke(): Flow<List<SmartRule>> = repository.observeRules()
}
