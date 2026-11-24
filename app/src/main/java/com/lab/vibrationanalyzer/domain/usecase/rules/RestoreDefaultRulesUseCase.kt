package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import javax.inject.Inject

/** Видалити всі правила і створити стандартні заново. */
class RestoreDefaultRulesUseCase @Inject constructor(private val repository: SmartRuleRepository) {
    suspend operator fun invoke() {
        repository.restoreDefaults()
    }
}
