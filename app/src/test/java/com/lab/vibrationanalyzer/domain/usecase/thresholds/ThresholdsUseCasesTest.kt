package com.lab.vibrationanalyzer.domain.usecase.thresholds

import com.lab.vibrationanalyzer.core.error.ValidationException
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ThresholdsUseCasesTest {

    private val validate = ValidateThresholdsUseCase()

    private fun input(
        warning: String = "0.3", critical: String = "1.5", hysteresis: String = "20",
        confirm: String = "500", repeat: String = "5"
    ) = mapOf(
        ThresholdField.WARNING_RMS to warning,
        ThresholdField.CRITICAL_RMS to critical,
        ThresholdField.HYSTERESIS to hysteresis,
        ThresholdField.CONFIRM_DELAY to confirm,
        ThresholdField.ALARM_REPEAT to repeat
    )

    @Test
    fun validInputBuildsThresholds() {
        val r = validate(input(warning = "0,5", critical = "2.25", hysteresis = "10", confirm = "300", repeat = "7"))
        assertTrue(r.isValid)
        assertEquals(AlarmThresholds(0.5f, 2.25f, 10, 300, 7), r.thresholds)
    }

    @Test
    fun criticalMustBeAboveWarningByMinGap() {
        val r = validate(input(warning = "1.5", critical = "1.55"))
        assertFalse(r.isValid)
        assertNull(r.thresholds)
        assertTrue(r.errors.getValue(ThresholdField.CRITICAL_RMS).contains("щонайменше"))
        assertTrue(validate(input(warning = "1.4", critical = "1.5")).isValid)   // рівно MIN_GAP — можна
    }

    @Test
    fun missingFieldsAreReportedEach() {
        val r = validate(emptyMap())
        assertEquals(ThresholdField.entries.toSet(), r.errors.keys)
    }

    @Test
    fun saveStoresValidThresholds() = runTest {
        val repo = FakeThresholdsRepository()
        val saved = SaveThresholdsUseCase(repo, validate)(input(critical = "2"))
        assertEquals(2f, saved.criticalRms)
        assertEquals(saved, repo.thresholds.value)
        assertEquals(saved, ObserveThresholdsUseCase(repo)().value)
    }

    @Test
    fun saveRejectsInvalidWithBusinessError() = runTest {
        val repo = FakeThresholdsRepository()
        try {
            SaveThresholdsUseCase(repo, validate)(input(hysteresis = "abc"))
            fail("має бути ValidationException")
        } catch (e: ValidationException) {
            assertTrue(e.message!!.contains(ThresholdField.HYSTERESIS.title))
        }
        assertEquals(0, repo.saves)
    }

    @Test
    fun resetRestoresDefaults() = runTest {
        val repo = FakeThresholdsRepository(AlarmThresholds(warningRms = 1f, criticalRms = 3f))
        assertSame(AlarmThresholds.DEFAULT, ResetThresholdsUseCase(repo)())
        assertEquals(AlarmThresholds.DEFAULT, repo.thresholds.value)
    }
}
