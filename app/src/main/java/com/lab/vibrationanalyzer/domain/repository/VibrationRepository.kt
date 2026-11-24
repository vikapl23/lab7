package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.RuleOutputs
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * «Шина» живих даних у пам'яті: останній відлік, прогноз ШІ, стан актуаторів, вимоги правил.
 * Модулі (екрани, оркестратор) не знають один про одного — лише про цей інтерфейс.
 */
interface VibrationRepository {
    val latest: StateFlow<VibrationReading?>
    /** Кожен відлік без пропусків (для вікна моделі ШІ). */
    val samples: SharedFlow<VibrationReading>
    val actuatorActive: StateFlow<Boolean>
    val aiInsight: StateFlow<AiInsight?>
    val ruleOutputs: StateFlow<RuleOutputs>
    fun publish(reading: VibrationReading)
    fun publishActuatorState(active: Boolean)
    fun publishAiInsight(insight: AiInsight?)
    fun publishRuleOutputs(outputs: RuleOutputs)
}
