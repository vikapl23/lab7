package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import kotlinx.coroutines.flow.StateFlow

/** Пороги тривоги користувача. Зміна одразу видна аналізатору, DecisionEngine і оркестратору. */
interface ThresholdsRepository {
    val thresholds: StateFlow<AlarmThresholds>
    /** Зберегти (значення вже перевірені use case'ом). */
    suspend fun save(thresholds: AlarmThresholds)
    /** Повернути значення за замовчуванням. */
    suspend fun reset()
}
