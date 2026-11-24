package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.presentation.hub.components.symbol

import com.lab.vibrationanalyzer.core.error.ValidationException
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule

/**
 * ЛР7. Перевірка того, що ввів користувач у формі правила.
 * Повертає готове правило або зрозуміле повідомлення про помилку (показується під формою).
 * Чистий Kotlin — перевіряється RuleValidatorTest.
 */
object RuleValidator {

    const val MAX_NAME = 60
    const val MAX_HOLD_MS = 60_000L
    const val MAX_COOLDOWN_MS = 3_600_000L
    private const val MAX_DIGITS = 9
    private val NUMBER = Regex("""^-?\d{1,6}([.,]\d{1,3})?$""")

    fun validate(
        id: Long,
        name: String,
        metric: RuleMetric,
        operator: RuleOperator,
        thresholdText: String,
        action: RuleAction,
        holdText: String,
        cooldownText: String,
        enabled: Boolean,
        createdAt: Long
    ): Result<SmartRule> {
        val rawThreshold = thresholdText.trim()
        if (rawThreshold.isEmpty()) return fail("Введіть поріг, наприклад 10 або 1.5")
        // ЛР7 (edge-cases): «1e3», «NaN», «0x1A», пробіли всередині, кілька ком — відкидаємо ще до парсингу
        if (!NUMBER.matches(rawThreshold)) return fail("Поріг має бути числом, наприклад 10 або 1.5")
        val threshold = rawThreshold.replace(',', '.').toFloatOrNull()
            ?: return fail("Поріг має бути числом, наприклад 10 або 1.5")
        if (threshold.isNaN() || threshold.isInfinite()) return fail("Поріг має бути скінченним числом")
        if (threshold < metric.min || threshold > metric.max) {
            return fail(
                "Для «${metric.title}» поріг має бути від ${SmartRule.formatThreshold(metric.min)} " +
                    "до ${SmartRule.formatThreshold(metric.max)} ${metric.unit}"
            )
        }
        if (holdText.trim().length > MAX_DIGITS || cooldownText.trim().length > MAX_DIGITS) {
            return fail("Занадто велике значення часу")
        }
        val hold = holdText.trim().ifEmpty { "0" }.toLongOrNull()
            ?: return fail("Час утримання — ціле число мілісекунд")
        if (hold !in 0..MAX_HOLD_MS) return fail("Час утримання: від 0 до $MAX_HOLD_MS мс")
        val cooldown = cooldownText.trim().ifEmpty { "0" }.toLongOrNull()
            ?: return fail("Пауза між спрацюваннями — ціле число мілісекунд")
        if (cooldown !in 0..MAX_COOLDOWN_MS) return fail("Пауза: від 0 до $MAX_COOLDOWN_MS мс")

        val cleanName = name.trim().take(MAX_NAME).ifEmpty {
            "${metric.title} ${operator.symbol} ${SmartRule.formatThreshold(threshold)}"
        }
        return Result.success(
            SmartRule(
                id = id,
                name = cleanName,
                metric = metric,
                operator = operator,
                threshold = threshold,
                action = action,
                holdMs = hold,
                cooldownMs = cooldown,
                enabled = enabled,
                createdAt = createdAt
            )
        )
    }

    private fun fail(message: String): Result<SmartRule> = Result.failure(ValidationException(message))
}
