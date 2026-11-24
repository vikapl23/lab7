package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.core.error.ValidationException
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import javax.inject.Inject

/**
 * Перевіряє введені значення і зберігає їх.
 * Некоректна форма → [ValidationException] (бізнес-помилка, текст показується користувачу),
 * поля з помилками повертає [ValidateThresholdsUseCase] для підсвічування.
 */
class SaveThresholdsUseCase @Inject constructor(
    private val repository: ThresholdsRepository,
    private val validate: ValidateThresholdsUseCase
) {
    suspend operator fun invoke(input: Map<ThresholdField, String>): AlarmThresholds {
        val result = validate(input)
        val thresholds = result.thresholds
            ?: throw ValidationException("Перевірте виділені поля: ${result.errors.keys.joinToString { it.title }}")
        repository.save(thresholds)
        return thresholds
    }
}
