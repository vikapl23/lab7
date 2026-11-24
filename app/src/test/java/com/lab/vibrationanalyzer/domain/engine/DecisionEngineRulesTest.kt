package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.domain.model.CommandSource
import com.lab.vibrationanalyzer.domain.model.DecisionInput
import com.lab.vibrationanalyzer.domain.model.ManualMode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Smart-правила як джерело команд у DecisionEngine і їхній пріоритет. */
class DecisionEngineRulesTest {

    @Test
    fun ruleTurnsOnAlarmBelowRmsThreshold() {
        val d = DecisionEngine().decide(DecisionInput(rms = 0.2f, nowMs = 0, ruleAlarm = true))
        assertTrue(d.alarmActive)
        assertTrue(d.vibrateNow)
        assertEquals(CommandSource.RULE, d.alarmSource)
        assertFalse(d.torchOn)
    }

    @Test
    fun ruleTorchOnly() {
        val d = DecisionEngine().decide(DecisionInput(rms = 0.2f, nowMs = 0, ruleTorch = true))
        assertTrue(d.torchOn)
        assertEquals(CommandSource.RULE, d.torchSource)
    }

    @Test
    fun manualOffBeatsRule() {
        val d = DecisionEngine().decide(DecisionInput(rms = 0.2f, nowMs = 0, ruleAlarm = true, manualAlarm = ManualMode.OFF))
        assertFalse(d.alarmActive)
    }

    @Test
    fun rmsThresholdHasPriorityOverRuleAsSource() {
        val d = DecisionEngine().decide(DecisionInput(rms = 2f, nowMs = 0, ruleAlarm = true))
        assertEquals(CommandSource.AUTO, d.alarmSource)
    }

    @Test
    fun disabledAutomationIgnoresRules() {
        val d = DecisionEngine().decide(DecisionInput(rms = 0.2f, nowMs = 0, autoEnabled = false, ruleAlarm = true))
        assertFalse(d.alarmActive)
        assertTrue(d.reason.contains("автоматику вимкнено"))
    }
}
