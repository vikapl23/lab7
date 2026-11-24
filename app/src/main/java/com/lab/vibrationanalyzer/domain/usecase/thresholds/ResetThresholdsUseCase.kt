package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import javax.inject.Inject

/** Повернути стандартні пороги (0.3 / 1.5 м/с², 20 %, 500 мс, 5 с). */
class ResetThresholdsUseCase @Inject constructor(private val repository: ThresholdsRepository) {
    suspend operator fun invoke(): AlarmThresholds {
        repository.reset()
        return AlarmThresholds.DEFAULT
    }
}
