package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Двигун smart-правил: «Якщо X > 10 → вібрація», debounce, cooldown, відпускання. */
class SmartRuleEngineTest {

    private val xRule = SmartRule(
        id = 1, name = "X > 10", metric = RuleMetric.AXIS_X, operator = RuleOperator.GT,
        threshold = 10f, action = RuleAction.VIBRATE, holdMs = 100, cooldownMs = 3_000
    )

    private fun sample(t: Long, x: Float = 0f, rms: Float = 0f, tamper: Float? = null) = RuleSample(
        timestampMs = t, x = x, y = 9.81f, z = 0f, magnitude = 9.81f, rms = rms, peak = rms,
        wearPercent = 0f, aiTamperPercent = tamper
    )

    @Test
    fun methodExampleXGreaterThan10TurnsVibrationOn() {
        val e = SmartRuleEngine()
        assertFalse(e.evaluate(listOf(xRule), sample(0, x = 12f)).outputs.vibrate)     // ще не втримано 100 мс
        val r = e.evaluate(listOf(xRule), sample(120, x = 12f))
        assertTrue(r.outputs.vibrate)
        assertEquals(1, r.fired.size)
        assertEquals(12f, r.fired.single().value)
        assertEquals(listOf("X > 10"), r.outputs.activeRuleNames)
    }

    @Test
    fun shortSpikeShorterThanHoldDoesNotFire() {
        val e = SmartRuleEngine()
        e.evaluate(listOf(xRule), sample(0, x = 15f))
        val r = e.evaluate(listOf(xRule), sample(20, x = 0f))     // викид тривав 20 мс
        assertTrue(r.fired.isEmpty())
        assertFalse(e.evaluate(listOf(xRule), sample(200, x = 0f)).outputs.vibrate)
    }

    @Test
    fun valueEqualToThresholdDoesNotPassStrictGreater() {
        val e = SmartRuleEngine()
        e.evaluate(listOf(xRule), sample(0, x = 10f))
        assertFalse(e.evaluate(listOf(xRule), sample(500, x = 10f)).outputs.vibrate)
        val gte = xRule.copy(operator = RuleOperator.GTE)
        e.reset()
        e.evaluate(listOf(gte), sample(0, x = 10f))
        assertTrue(e.evaluate(listOf(gte), sample(500, x = 10f)).outputs.vibrate)
    }

    @Test
    fun ruleStaysActiveDuringBriefDropsAndReleasesAfterReleaseTime() {
        val e = SmartRuleEngine(releaseMs = 1_000)
        e.evaluate(listOf(xRule), sample(0, x = 12f))
        assertTrue(e.evaluate(listOf(xRule), sample(150, x = 12f)).outputs.vibrate)
        // тряска: значення на мить падає нижче порогу — правило не «брязкає»
        assertTrue(e.evaluate(listOf(xRule), sample(300, x = 2f)).outputs.vibrate)
        assertTrue(e.evaluate(listOf(xRule), sample(400, x = 13f)).outputs.vibrate)
        // спокій довше releaseMs — відпускаємо
        assertTrue(e.evaluate(listOf(xRule), sample(1_000, x = 0f)).outputs.vibrate)
        val r = e.evaluate(listOf(xRule), sample(1_500, x = 0f))
        assertFalse(r.outputs.vibrate)
        assertEquals(listOf(xRule), r.released)
    }

    @Test
    fun cooldownPreventsRefiringTooSoon() {
        val e = SmartRuleEngine(releaseMs = 100)
        e.evaluate(listOf(xRule), sample(0, x = 12f))
        assertEquals(1, e.evaluate(listOf(xRule), sample(100, x = 12f)).fired.size)
        e.evaluate(listOf(xRule), sample(200, x = 0f))
        e.evaluate(listOf(xRule), sample(400, x = 0f))           // відпущено
        e.evaluate(listOf(xRule), sample(500, x = 12f))
        assertTrue(e.evaluate(listOf(xRule), sample(700, x = 12f)).fired.isEmpty())   // cooldown 3 с
        assertEquals(1, e.evaluate(listOf(xRule), sample(3_200, x = 12f)).fired.size)
    }

    @Test
    fun disabledRuleIsIgnoredAndActiveRuleIsReleasedWhenDisabled() {
        val e = SmartRuleEngine()
        e.evaluate(listOf(xRule), sample(0, x = 12f))
        assertTrue(e.evaluate(listOf(xRule), sample(150, x = 12f)).outputs.vibrate)
        val r = e.evaluate(listOf(xRule.copy(enabled = false)), sample(200, x = 12f))
        assertFalse(r.outputs.vibrate)
        assertEquals(1, r.released.size)
    }

    @Test
    fun aiMetricIsSkippedWhenModelUnavailable() {
        val rule = SmartRule(2, "AI", RuleMetric.AI_TAMPER, RuleOperator.GTE, 70f, RuleAction.BLE_ALARM, holdMs = 0)
        val e = SmartRuleEngine()
        assertFalse(e.evaluate(listOf(rule), sample(0, tamper = null)).outputs.hubAlarm)
        assertTrue(e.evaluate(listOf(rule), sample(10, tamper = 85f)).outputs.hubAlarm)
        assertNull(RuleMetric.AI_TAMPER.valueOf(sample(0)))
    }

    @Test
    fun outputsCombineSeveralRules() {
        val torch = SmartRule(3, "RMS", RuleMetric.RMS, RuleOperator.GTE, 1.5f, RuleAction.FLASHLIGHT, holdMs = 0)
        val e = SmartRuleEngine()
        e.evaluate(listOf(xRule, torch), sample(0, x = 12f, rms = 2f))
        val r = e.evaluate(listOf(xRule, torch), sample(150, x = 12f, rms = 2f))
        assertTrue(r.outputs.vibrate && r.outputs.torch)
        assertEquals(setOf(1L, 3L), e.activeIds)
    }

    @Test
    fun descriptionReadsLikeMethodExample() {
        assertEquals("Якщо Вісь X > 10 м/с² (≥ 100 мс) → Увімкнути вібрацію (сирена)", xRule.description)
    }

    @Test
    fun defaultsContainMethodExample() {
        val first = SmartRule.defaults(0).first()
        assertEquals(RuleMetric.AXIS_X, first.metric)
        assertEquals(RuleOperator.GT, first.operator)
        assertEquals(10f, first.threshold)
        assertEquals(RuleAction.VIBRATE, first.action)
    }
}
