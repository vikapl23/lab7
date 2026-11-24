package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import javax.inject.Inject

/** Увімкнути / вимкнути правило без видалення. */
class SetRuleEnabledUseCase @Inject constructor(private val repository: SmartRuleRepository) {
    suspend operator fun invoke(id: Long, enabled: Boolean) {
        repository.setEnabled(id, enabled)
    }
}
