package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.domain.model.ThresholdField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Edge-cases введення порогів: користувач не повинен ввести те, що зламає логіку. */
class ThresholdInputParserTest {

    private fun error(field: ThresholdField, raw: String): String =
        (ThresholdInputParser.parse(field, raw) as ParsedInput.Error).message

    private fun ok(field: ThresholdField, raw: String): Double =
        (ThresholdInputParser.parse(field, raw) as ParsedInput.Ok).value

    @Test
    fun acceptsDotAndCommaDecimals() {
        assertEquals(1.5, ok(ThresholdField.CRITICAL_RMS, "1.5"), 1e-9)
        assertEquals(1.5, ok(ThresholdField.CRITICAL_RMS, " 1,5 "), 1e-9)
        assertEquals(2.0, ok(ThresholdField.CRITICAL_RMS, "2"), 1e-9)
    }

    @Test
    fun acceptsRangeBoundaries() {
        assertEquals(0.1, ok(ThresholdField.WARNING_RMS, "0.1"), 1e-9)
        assertEquals(4.5, ok(ThresholdField.WARNING_RMS, "4.5"), 1e-9)
        assertEquals(0.0, ok(ThresholdField.HYSTERESIS, "0"), 1e-9)
        assertEquals(5000.0, ok(ThresholdField.CONFIRM_DELAY, "5000"), 1e-9)
    }

    @Test
    fun rejectsEmptyAndBlank() {
        assertEquals("Введіть значення", error(ThresholdField.CRITICAL_RMS, ""))
        assertEquals("Введіть значення", error(ThresholdField.CRITICAL_RMS, "   "))
    }

    @Test
    fun rejectsNegativeLettersAndGarbage() {
        assertEquals("Значення не може бути від'ємним", error(ThresholdField.CRITICAL_RMS, "-1"))
        assertEquals("Допустимі лише цифри", error(ThresholdField.CRITICAL_RMS, "1e3"))
        assertEquals("Допустимі лише цифри", error(ThresholdField.CRITICAL_RMS, "NaN"))
        assertEquals("Допустимі лише цифри", error(ThresholdField.CRITICAL_RMS, "1 5"))
        assertEquals("Некоректне число", error(ThresholdField.CRITICAL_RMS, "1.2.3"))
        assertEquals("Некоректне число", error(ThresholdField.CRITICAL_RMS, "."))
    }

    @Test
    fun rejectsTooLongValues() {
        assertEquals("Занадто довге значення", error(ThresholdField.CONFIRM_DELAY, "12345678"))
    }

    @Test
    fun rejectsOutOfRange() {
        assertTrue(error(ThresholdField.CRITICAL_RMS, "0").startsWith("Допустимо"))
        assertTrue(error(ThresholdField.CRITICAL_RMS, "5.01").startsWith("Допустимо"))
        assertTrue(error(ThresholdField.HYSTERESIS, "51").startsWith("Допустимо"))
        assertTrue(error(ThresholdField.ALARM_REPEAT, "0").startsWith("Допустимо"))
        assertTrue(error(ThresholdField.CONFIRM_DELAY, "99999").startsWith("Допустимо"))
    }

    @Test
    fun integerFieldsRejectFractions() {
        assertEquals("Введіть ціле число", error(ThresholdField.HYSTERESIS, "10.5"))
        assertEquals("Введіть ціле число", error(ThresholdField.ALARM_REPEAT, "3,0"))
    }

    @Test
    fun decimalFieldsAllowAtMostTwoDecimals() {
        assertEquals("Не більше 2 знаків після коми", error(ThresholdField.CRITICAL_RMS, "1.555"))
        assertEquals("Некоректне число", error(ThresholdField.CRITICAL_RMS, "12345"))
    }

    @Test
    fun sanitizeTypingKeepsOnlyDigitsAndOneSeparator() {
        assertEquals("1.5", ThresholdInputParser.sanitizeTyping(ThresholdField.CRITICAL_RMS, "1.5"))
        assertEquals("1.55", ThresholdInputParser.sanitizeTyping(ThresholdField.CRITICAL_RMS, "-1a.5.5"))
        assertEquals("15", ThresholdInputParser.sanitizeTyping(ThresholdField.HYSTERESIS, "1.5%"))
        assertEquals("1234567", ThresholdInputParser.sanitizeTyping(ThresholdField.CONFIRM_DELAY, "123456789"))
        assertEquals("", ThresholdInputParser.sanitizeTyping(ThresholdField.CONFIRM_DELAY, "abc"))
    }
}
