package com.lab.vibrationanalyzer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmThresholdsTest {

    @Test
    fun defaultsAreValid() {
        assertTrue(AlarmThresholds.DEFAULT.isValid())
        assertEquals(0.2f, AlarmThresholds.DEFAULT.hysteresisFraction, 1e-6f)
        assertEquals(1.2f, AlarmThresholds.DEFAULT.releaseRms, 1e-6f)
    }

    @Test
    fun invalidCombinationsAreRejected() {
        assertFalse(AlarmThresholds(warningRms = 2f, criticalRms = 1f).isValid())
        assertFalse(AlarmThresholds(warningRms = 0f).isValid())
        assertFalse(AlarmThresholds(hysteresisPercent = 90).isValid())
        assertFalse(AlarmThresholds(confirmDelayMs = 10).isValid())
        assertFalse(AlarmThresholds(alarmRepeatSec = 0).isValid())
        assertFalse(AlarmThresholds(criticalRms = Float.NaN).isValid())
    }

    @Test
    fun valueOfFormatsForTextFields() {
        val t = AlarmThresholds(warningRms = 0.5f, criticalRms = 2f, hysteresisPercent = 15, confirmDelayMs = 700, alarmRepeatSec = 9)
        assertEquals("0.5", t.valueOf(ThresholdField.WARNING_RMS))
        assertEquals("2.0", t.valueOf(ThresholdField.CRITICAL_RMS))
        assertEquals("15", t.valueOf(ThresholdField.HYSTERESIS))
        assertEquals("700", t.valueOf(ThresholdField.CONFIRM_DELAY))
        assertEquals("9", t.valueOf(ThresholdField.ALARM_REPEAT))
        assertEquals("1.25", AlarmThresholds.formatDecimal(1.25f))
    }

    @Test
    fun rangeTextShowsUnits() {
        assertEquals("0.1–4.5 м/с²", ThresholdField.WARNING_RMS.rangeText)
        assertEquals("0–50 %", ThresholdField.HYSTERESIS.rangeText)
    }

    @Test
    fun stateFromRmsUsesUserThresholds() {
        assertEquals(VibrationState.NORMAL, VibrationState.fromRms(0.4f, 0.5f, 2f))
        assertEquals(VibrationState.ELEVATED, VibrationState.fromRms(0.5f, 0.5f, 2f))
        assertEquals(VibrationState.CRITICAL, VibrationState.fromRms(2f, 0.5f, 2f))
        assertEquals(VibrationState.CRITICAL, VibrationState.fromRms(1.6f))
    }
}
