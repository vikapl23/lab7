package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import javax.inject.Inject

/** Результат перевірки всієї форми. [thresholds] != null лише тоді, коли помилок немає. */
data class ThresholdsValidation(
    val thresholds: AlarmThresholds?,
    val errors: Map<ThresholdField, String>
) {
    val isValid: Boolean get() = thresholds != null && errors.isEmpty()
}

/**
 * Перевіряє форму порогів: кожне поле окремо ([ThresholdInputParser]) і узгодженість між полями
 * (критичний поріг має бути більшим за поріг «Увага» щонайменше на 0.1 м/с²).
 */
class ValidateThresholdsUseCase @Inject constructor() {

    operator fun invoke(input: Map<ThresholdField, String>): ThresholdsValidation {
        val errors = LinkedHashMap<ThresholdField, String>()
        val values = HashMap<ThresholdField, Double>()
        for (field in ThresholdField.entries) {
            when (val parsed = ThresholdInputParser.parse(field, input[field].orEmpty())) {
                is ParsedInput.Ok -> values[field] = parsed.value
                is ParsedInput.Error -> errors[field] = parsed.message
            }
        }
        val warning = values[ThresholdField.WARNING_RMS]
        val critical = values[ThresholdField.CRITICAL_RMS]
        if (warning != null && critical != null &&
            critical - warning < AlarmThresholds.MIN_GAP - 1e-6
        ) {
            errors[ThresholdField.CRITICAL_RMS] =
                "Має бути більшим за поріг «Увага» щонайменше на ${AlarmThresholds.MIN_GAP} м/с²"
        }
        if (errors.isNotEmpty()) return ThresholdsValidation(null, errors)
        val thresholds = AlarmThresholds(
            warningRms = warning!!.toFloat(),
            criticalRms = critical!!.toFloat(),
            hysteresisPercent = values.getValue(ThresholdField.HYSTERESIS).toInt(),
            confirmDelayMs = values.getValue(ThresholdField.CONFIRM_DELAY).toInt(),
            alarmRepeatSec = values.getValue(ThresholdField.ALARM_REPEAT).toInt()
        )
        return ThresholdsValidation(thresholds, emptyMap())
    }
}
