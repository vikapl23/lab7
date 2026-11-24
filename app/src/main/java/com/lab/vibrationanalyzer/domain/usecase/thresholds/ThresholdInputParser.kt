package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.domain.model.ThresholdField

/** Результат розбору одного текстового поля. */
sealed interface ParsedInput {
    data class Ok(val value: Double) : ParsedInput
    data class Error(val message: String) : ParsedInput
}

/**
 * Розбір і перевірка того, що користувач увів у текстове поле.
 *
 * Edge-cases, які тут відсікаються (див. ThresholdInputParserTest):
 *  - порожнє поле або лише пробіли;
 *  - букви, «1e3», «NaN», «Infinity», «0x10», кілька крапок/ком, пробіли всередині;
 *  - мінус (від'ємні пороги не мають фізичного змісту);
 *  - дробове число в цілочисельному полі («500.5 мс»);
 *  - понад 2 знаки після коми (точність акселерометра нижча);
 *  - занадто довгий рядок (захист від переповнення і «вставки роману» з буфера);
 *  - вихід за допустимий діапазон поля.
 * Кома і крапка як десятковий роздільник однаково допустимі («1,5» = «1.5»).
 */
object ThresholdInputParser {

    const val MAX_LENGTH = 7

    private val DECIMAL = Regex("""^\d{1,4}([.,]\d{1,2})?$""")
    private val INTEGER = Regex("""^\d{1,5}$""")

    fun parse(field: ThresholdField, raw: String): ParsedInput {
        val text = raw.trim()
        if (text.isEmpty()) return ParsedInput.Error("Введіть значення")
        if (text.length > MAX_LENGTH) return ParsedInput.Error("Занадто довге значення")
        if (text.startsWith("-")) return ParsedInput.Error("Значення не може бути від'ємним")
        if (text.any { !it.isDigit() && it != '.' && it != ',' }) return ParsedInput.Error("Допустимі лише цифри")
        if (text.count { it == '.' || it == ',' } > 1) return ParsedInput.Error("Некоректне число")
        if (field.isInteger) {
            if (!INTEGER.matches(text)) {
                return ParsedInput.Error(
                    if (text.contains('.') || text.contains(',')) "Введіть ціле число" else "Некоректне число"
                )
            }
        } else if (!DECIMAL.matches(text)) {
            val separator = text.indexOfFirst { it == '.' || it == ',' }
            val decimals = if (separator >= 0) text.substring(separator + 1) else ""
            return ParsedInput.Error(
                if (decimals.length > 2) "Не більше 2 знаків після коми" else "Некоректне число"
            )
        }
        val value = text.replace(',', '.').toDoubleOrNull()
            ?.takeIf { !it.isNaN() && !it.isInfinite() }
            ?: return ParsedInput.Error("Некоректне число")
        if (value < field.min || value > field.max) return ParsedInput.Error("Допустимо: ${field.rangeText}")
        return ParsedInput.Ok(value)
    }

    /** Фільтр під час введення: лишає тільки цифри й один роздільник і обрізає довжину. */
    fun sanitizeTyping(field: ThresholdField, raw: String): String {
        val sb = StringBuilder()
        var separatorSeen = false
        for (ch in raw) {
            when {
                ch.isDigit() -> sb.append(ch)
                (ch == '.' || ch == ',') && !field.isInteger && !separatorSeen -> {
                    separatorSeen = true
                    sb.append(ch)
                }
            }
            if (sb.length >= MAX_LENGTH) break
        }
        return sb.toString()
    }
}
