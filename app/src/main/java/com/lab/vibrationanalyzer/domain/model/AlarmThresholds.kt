package com.lab.vibrationanalyzer.domain.model

/**
 * Пороги тривоги, які користувач налаштовує на екрані «Налаштування».
 *
 * Змінювати дозволено лише те, що має сенс для оператора обладнання:
 *  - [warningRms]       — з якого RMS вібрація вважається «підвищеною» (стан «Увага»);
 *  - [criticalRms]      — з якого RMS вмикається тривога (сирена, прожектор, RELAY:OFF на хаб);
 *  - [hysteresisPercent]— на скільки % RMS має впасти нижче критичного, щоб тривогу зняти
 *                         (захист від «брязкоту» на межі порогу);
 *  - [confirmDelayMs]   — скільки новий стан має протриматися, щоб потрапити в журнал (debounce);
 *  - [alarmRepeatSec]   — як часто повторювати вібросигнал, поки триває тривога.
 *
 * Внутрішні константи (розмір вікна RMS, частота опитування сенсора, параметри моделі ШІ)
 * користувачу НЕ відкриваються: їх зміна ламає аналіз і тести.
 */
data class AlarmThresholds(
    val warningRms: Float = DEFAULT_WARNING_RMS,
    val criticalRms: Float = DEFAULT_CRITICAL_RMS,
    val hysteresisPercent: Int = DEFAULT_HYSTERESIS_PERCENT,
    val confirmDelayMs: Int = DEFAULT_CONFIRM_DELAY_MS,
    val alarmRepeatSec: Int = DEFAULT_ALARM_REPEAT_SEC
) {
    /** Частка гістерезису для DecisionEngine (0.2 = 20 %). */
    val hysteresisFraction: Float get() = hysteresisPercent / 100f

    /** Нижня межа, при якій тривогу буде знято. */
    val releaseRms: Float get() = criticalRms * (1f - hysteresisFraction)

    /** Чи всі значення в допустимих межах і узгоджені між собою. */
    fun isValid(): Boolean =
        warningRms in ThresholdField.WARNING_RMS.min..ThresholdField.WARNING_RMS.max &&
            criticalRms in ThresholdField.CRITICAL_RMS.min..ThresholdField.CRITICAL_RMS.max &&
            hysteresisPercent.toDouble() in ThresholdField.HYSTERESIS.min..ThresholdField.HYSTERESIS.max &&
            confirmDelayMs.toDouble() in ThresholdField.CONFIRM_DELAY.min..ThresholdField.CONFIRM_DELAY.max &&
            alarmRepeatSec.toDouble() in ThresholdField.ALARM_REPEAT.min..ThresholdField.ALARM_REPEAT.max &&
            criticalRms - warningRms >= MIN_GAP - EPS

    /** Значення поля у вигляді рядка для текстового інпуту. */
    fun valueOf(field: ThresholdField): String = when (field) {
        ThresholdField.WARNING_RMS -> formatDecimal(warningRms)
        ThresholdField.CRITICAL_RMS -> formatDecimal(criticalRms)
        ThresholdField.HYSTERESIS -> hysteresisPercent.toString()
        ThresholdField.CONFIRM_DELAY -> confirmDelayMs.toString()
        ThresholdField.ALARM_REPEAT -> alarmRepeatSec.toString()
    }

    companion object {
        const val DEFAULT_WARNING_RMS = 0.3f
        const val DEFAULT_CRITICAL_RMS = 1.5f
        const val DEFAULT_HYSTERESIS_PERCENT = 20
        const val DEFAULT_CONFIRM_DELAY_MS = 500
        const val DEFAULT_ALARM_REPEAT_SEC = 5

        /** Мінімальний проміжок між «Увагою» і «Критичним», м/с². */
        const val MIN_GAP = 0.1f
        private const val EPS = 1e-4f

        val DEFAULT = AlarmThresholds()

        /** 1.5 → "1.5", 0.25 → "0.25", 2.0 → "2.0" (без хвоста 0.30000001). */
        fun formatDecimal(v: Float): String {
            val rounded = Math.round(v * 100f) / 100f
            val s = rounded.toString()
            return if (s.contains('E')) "%.2f".format(java.util.Locale.US, rounded) else s
        }
    }
}
