package com.lab.vibrationanalyzer.domain.model

/**
 * Поля форми порогів: назва, одиниця, допустимий діапазон і тип числа.
 * Діапазони підібрані так, щоб жодне значення не ламало логіку:
 *  - RMS не може бути 0 або від'ємним (тривога горіла б завжди);
 *  - критичний поріг ≤ 5 м/с² — межа DecisionEngine;
 *  - гістерезис ≤ 50 %, інакше тривога майже не знімається;
 *  - затримка ≥ 100 мс (5 відліків сенсора) і ≤ 5 с, щоб реакція не запізнювалась.
 */
enum class ThresholdField(
    val title: String,
    val unit: String,
    val min: Double,
    val max: Double,
    val isInteger: Boolean,
    val hint: String
) {
    WARNING_RMS("Поріг «Увага»", "м/с²", 0.1, 4.5, false, "RMS, з якого вібрація вважається підвищеною"),
    CRITICAL_RMS("Критичний поріг", "м/с²", 0.3, 5.0, false, "RMS, з якого вмикаються сирена, прожектор і RELAY:OFF"),
    HYSTERESIS("Гістерезис зняття тривоги", "%", 0.0, 50.0, true, "Тривога знімається, коли RMS < критичний × (1 − гістерезис)"),
    CONFIRM_DELAY("Підтвердження стану", "мс", 100.0, 5000.0, true, "Скільки новий стан має протриматися, щоб потрапити в журнал"),
    ALARM_REPEAT("Повтор вібросигналу", "с", 1.0, 60.0, true, "Інтервал повтору сирени, поки триває тривога");

    /** Допустимий діапазон у вигляді тексту: «0.1–4.5 м/с²». */
    val rangeText: String
        get() = "${fmt(min)}–${fmt(max)} $unit"

    private fun fmt(v: Double): String = if (isInteger) v.toLong().toString() else v.toString()
}
