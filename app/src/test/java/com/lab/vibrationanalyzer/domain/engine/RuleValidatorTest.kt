package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Перевірка форми правила: некоректне введення не потрапляє в БД. */
class RuleValidatorTest {

    private fun validate(threshold: String, metric: RuleMetric = RuleMetric.AXIS_X, hold: String = "200", name: String = "") =
        RuleValidator.validate(0, name, metric, RuleOperator.GT, threshold, RuleAction.VIBRATE, hold, "5000", true, 0)

    @Test
    fun acceptsCommaAsDecimalSeparator() {
        assertEquals(1.5f, validate("1,5", RuleMetric.RMS).getOrThrow().threshold)
    }

    @Test
    fun rejectsText() {
        assertTrue(validate("десять").isFailure)
    }

    @Test
    fun rejectsOutOfRange() {
        val r = validate("150", RuleMetric.WEAR)
        assertTrue(r.isFailure)
        assertTrue(r.exceptionOrNull()!!.message!!.contains("від 0 до 100"))
    }

    @Test
    fun rejectsNegativeHold() {
        assertTrue(validate("10", hold = "-5").isFailure)
    }

    @Test
    fun generatesNameWhenEmpty() {
        assertEquals("Вісь X > 10", validate("10").getOrThrow().name)
    }
}
