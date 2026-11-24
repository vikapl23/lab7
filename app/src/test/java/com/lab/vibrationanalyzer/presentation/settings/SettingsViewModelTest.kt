package com.lab.vibrationanalyzer.presentation.settings

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ResetThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.SaveThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ValidateThresholdsUseCase
import com.lab.vibrationanalyzer.testutil.FakeThresholdsRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = FakeThresholdsRepository()
    private val settings = SystemSettings(InMemorySettingsStorage())
    private val logger = RecordingLogger()
    private val validate = ValidateThresholdsUseCase()

    private fun vm() = SettingsViewModel(
        ObserveThresholdsUseCase(repo), validate, SaveThresholdsUseCase(repo, validate),
        ResetThresholdsUseCase(repo), settings, ErrorHandler(logger)
    )

    private fun TestScope.events(vm: SettingsViewModel): List<SettingsEvent> {
        val list = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(list) }
        return list
    }

    @Test
    fun initialFormShowsSavedThresholds() = runTest {
        repo.thresholds.value = AlarmThresholds(warningRms = 0.5f, criticalRms = 2f)
        val s = vm().state.value
        assertEquals("0.5", s.inputs[ThresholdField.WARNING_RMS])
        assertFalse(s.isDirty)
        assertFalse(s.canSave)
    }

    @Test
    fun typingIsSanitizedAndValidatedOnlyForTouchedFields() = runTest {
        val vm = vm()
        vm.onAction(SettingsAction.InputChanged(ThresholdField.CRITICAL_RMS, "abc"))
        val s = vm.state.value
        assertEquals("", s.inputs[ThresholdField.CRITICAL_RMS])          // літери відкинуто
        assertEquals(setOf(ThresholdField.CRITICAL_RMS), s.errors.keys)  // помилка лише там, де вводили
        assertFalse(s.canSave)
    }

    @Test
    fun crossFieldErrorBlocksSave() = runTest {
        val vm = vm()
        vm.onAction(SettingsAction.InputChanged(ThresholdField.WARNING_RMS, "2"))
        vm.onAction(SettingsAction.InputChanged(ThresholdField.CRITICAL_RMS, "1.5"))
        assertTrue(vm.state.value.errors.containsKey(ThresholdField.CRITICAL_RMS))
        assertFalse(vm.state.value.canSave)
    }

    @Test
    fun validChangeIsSavedAndApplied() = runTest {
        val vm = vm()
        val events = events(vm)
        vm.onAction(SettingsAction.InputChanged(ThresholdField.CRITICAL_RMS, "2.2"))
        assertTrue(vm.state.value.canSave)

        vm.onAction(SettingsAction.SaveClick)
        runCurrent()

        assertEquals(2.2f, repo.thresholds.value.criticalRms)
        assertFalse(vm.state.value.isDirty)
        assertFalse(vm.state.value.isSaving)
        assertTrue(events.single() is SettingsEvent.ShowMessage)
    }

    @Test
    fun saveWithInvalidFieldsShowsAllErrors() = runTest {
        val vm = vm()
        val events = events(vm)
        vm.onAction(SettingsAction.InputChanged(ThresholdField.HYSTERESIS, ""))
        vm.onAction(SettingsAction.SaveClick)
        runCurrent()
        assertTrue(vm.state.value.errors.containsKey(ThresholdField.HYSTERESIS))
        assertEquals(0, repo.saves)
        assertTrue(events.single() is SettingsEvent.ShowError)
    }

    @Test
    fun technicalSaveErrorShowsGenericMessageAndLogsStacktrace() = runTest {
        val vm = vm()
        val events = events(vm)
        val boom = IOException("disk I/O error")
        repo.failNext = boom
        vm.onAction(SettingsAction.InputChanged(ThresholdField.ALARM_REPEAT, "9"))
        vm.onAction(SettingsAction.SaveClick)
        runCurrent()
        assertEquals(SettingsEvent.ShowError(ErrorMapper.GENERIC_MESSAGE), events.single())
        assertEquals(boom, logger.entries.single().throwable)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun discardRestoresSavedValues() = runTest {
        val vm = vm()
        vm.onAction(SettingsAction.InputChanged(ThresholdField.CONFIRM_DELAY, "9"))
        vm.onAction(SettingsAction.DiscardClick)
        assertEquals("500", vm.state.value.inputs[ThresholdField.CONFIRM_DELAY])
        assertTrue(vm.state.value.errors.isEmpty())
    }

    @Test
    fun resetRestoresDefaults() = runTest {
        repo.thresholds.value = AlarmThresholds(criticalRms = 3f)
        val vm = vm()
        val events = events(vm)
        vm.onAction(SettingsAction.ResetDefaultsClick)
        runCurrent()
        assertTrue(vm.state.value.isDefault)
        assertTrue(events.single() is SettingsEvent.ShowMessage)

        repo.failNext = IllegalStateException("prefs")
        vm.onAction(SettingsAction.ResetDefaultsClick)
        runCurrent()
        assertEquals(SettingsEvent.ShowError(ErrorMapper.GENERIC_MESSAGE), events.last())
    }

    @Test
    fun togglesAreStoredInSystemSettings() = runTest {
        val vm = vm()
        vm.onAction(SettingsAction.NoiseFilterToggled(false))
        vm.onAction(SettingsAction.AutoProtectToggled(false))
        vm.onAction(SettingsAction.AutoConnectToggled(false))
        assertFalse(settings.noiseFilter.value)
        assertFalse(settings.bleAutoProtect.value)
        assertFalse(settings.bleAutoConnect.value)
        assertFalse(vm.state.value.noiseFilter)
        assertFalse(vm.state.value.bleAutoConnect)
    }
}
