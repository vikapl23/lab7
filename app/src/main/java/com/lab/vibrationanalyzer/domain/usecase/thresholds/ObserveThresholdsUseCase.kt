package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Поточні пороги тривоги (оновлюються одразу після збереження). */
class ObserveThresholdsUseCase @Inject constructor(private val repository: ThresholdsRepository) {
    operator fun invoke(): StateFlow<AlarmThresholds> = repository.thresholds
}
