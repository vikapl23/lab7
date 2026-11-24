package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.presentation.hub.components.symbol

import java.util.Locale

/**
 * ЛР7. Smart-сценарії: правила «ЯКЩО <показник> <оператор> <поріг> ТОДІ <дія>»,
 * які користувач налаштовує сам на екрані «Правила». Приклад з методички:
 * «Якщо рівень X > 10, тоді ввімкнути вібрацію» = SmartRule(AXIS_X, GT, 10, VIBRATE).
 *
 * Тут лише чисті моделі (без Android і без Room) — їх перевіряють юніт-тести.
 */

/** Що порівнюємо з порогом. [min]..[max] — допустимий діапазон порогу для перевірки форми. */
enum class RuleMetric(val title: String, val unit: String, val min: Float, val max: Float) {
    AXIS_X("Вісь X", "м/с²", -80f, 80f),
    AXIS_Y("Вісь Y", "м/с²", -80f, 80f),
    AXIS_Z("Вісь Z", "м/с²", -80f, 80f),
    MAGNITUDE("|a| (повне прискорення)", "м/с²", 0f, 80f),
    RMS("RMS вібрації", "м/с²", 0f, 20f),
    PEAK("Пік вібрації", "м/с²", 0f, 40f),
    WEAR("Знос", "%", 0f, 100f),
    AI_TAMPER("ШІ: ймовірність злому", "%", 0f, 100f),
    AI_MACHINE("ШІ: ймовірність робочої вібрації", "%", 0f, 100f);

    /** Значення показника у відліку. null — показник зараз недоступний (наприклад, ШІ вимкнено). */
    fun valueOf(s: RuleSample): Float? = when (this) {
        AXIS_X -> s.x
        AXIS_Y -> s.y
        AXIS_Z -> s.z
        MAGNITUDE -> s.magnitude
        RMS -> s.rms
        PEAK -> s.peak
        WEAR -> s.wearPercent
        AI_TAMPER -> s.aiTamperPercent
        AI_MACHINE -> s.aiMachinePercent
    }
}

enum class RuleOperator(val symbol: String) {
    GT(">"), GTE("≥"), LT("<"), LTE("≤");

    fun test(value: Float, threshold: Float): Boolean = when (this) {
        GT -> value > threshold
        GTE -> value >= threshold
        LT -> value < threshold
        LTE -> value <= threshold
    }
}

/**
 * Що робити, коли умова виконалась.
 * [level] = true — «рівнева» дія: працює, ПОКИ правило активне (вібрація, прожектор, сирена хаба).
 * [level] = false — «разова» дія: виконується один раз у момент спрацювання.
 */
enum class RuleAction(val title: String, val level: Boolean) {
    VIBRATE("Увімкнути вібрацію (сирена)", true),
    FLASHLIGHT("Увімкнути прожектор (спалах)", true),
    BLE_ALARM("Сирена на смарт-хабі (BLE)", true),
    BLE_RELAY_OFF("Вимкнути реле двигуна (BLE)", false),
    CLOUD_ALERT("Термінова відправка звіту в хмару", false)
}

/** Одне правило. id = 0 — ще не збережене в БД. */
data class SmartRule(
    val id: Long = 0,
    val name: String,
    val metric: RuleMetric,
    val operator: RuleOperator,
    val threshold: Float,
    val action: RuleAction,
    /** Умова має триматися стільки мс, щоб правило спрацювало (захист від хибних спрацювань). */
    val holdMs: Long = 200,
    /** Після спрацювання правило не спрацює повторно раніше ніж через стільки мс. */
    val cooldownMs: Long = 5_000,
    val enabled: Boolean = true,
    val createdAt: Long = 0
) {
    /** «Якщо Вісь X > 10.0 м/с² (≥ 200 мс) → Увімкнути вібрацію (сирена)». */
    val description: String
        get() = "Якщо ${metric.title} ${operator.symbol} ${formatThreshold(threshold)} ${metric.unit}" +
            (if (holdMs > 0) " (≥ $holdMs мс)" else "") + " → ${action.title}"

    companion object {
        fun formatThreshold(v: Float): String =
            if (v == v.toLong().toFloat()) String.format(Locale.US, "%.0f", v)
            else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

        /** Правила «з коробки» (створюються при першому запуску). Перше — приклад з методички. */
        fun defaults(nowMs: Long): List<SmartRule> = listOf(
            SmartRule(
                name = "Сильний рух по осі X",
                metric = RuleMetric.AXIS_X, operator = RuleOperator.GT, threshold = 10f,
                action = RuleAction.VIBRATE, holdMs = 100, cooldownMs = 3_000, createdAt = nowMs
            ),
            SmartRule(
                name = "Критична вібрація → зупинити двигун",
                metric = RuleMetric.RMS, operator = RuleOperator.GTE, threshold = 1.5f,
                action = RuleAction.BLE_RELAY_OFF, holdMs = 500, cooldownMs = 10_000, createdAt = nowMs
            ),
            SmartRule(
                name = "ШІ бачить злом → сирена хаба",
                metric = RuleMetric.AI_TAMPER, operator = RuleOperator.GTE, threshold = 70f,
                action = RuleAction.BLE_ALARM, holdMs = 500, cooldownMs = 5_000, createdAt = nowMs
            )
        )
    }
}

/** Значення всіх показників на один момент часу — вхід для [SmartRuleEngine]. */
data class RuleSample(
    val timestampMs: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val magnitude: Float,
    val rms: Float,
    val peak: Float,
    val wearPercent: Float,
    val aiTamperPercent: Float? = null,
    val aiMachinePercent: Float? = null
)

/** Що зараз вимагають активні правила від актуаторів (читає DecisionEngine у ControlViewModel). */
data class RuleOutputs(
    val vibrate: Boolean = false,
    val torch: Boolean = false,
    val hubAlarm: Boolean = false,
    val activeRuleNames: List<String> = emptyList()
) {
    val any: Boolean get() = vibrate || torch || hubAlarm
}

/** Факт спрацювання правила (для журналу подій і хмари). */
data class RuleFiring(val rule: SmartRule, val value: Float, val timestampMs: Long)

/** Результат одного кроку перевірки правил. */
data class RuleEvaluation(
    val active: List<SmartRule>,
    val fired: List<RuleFiring>,
    val released: List<SmartRule>,
    val outputs: RuleOutputs
)
