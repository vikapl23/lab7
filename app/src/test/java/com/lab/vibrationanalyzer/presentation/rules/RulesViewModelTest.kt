package com.lab.vibrationanalyzer.presentation.rules

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.usecase.rules.DeleteRuleUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.ObserveRulesUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.RestoreDefaultRulesUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.SaveRuleUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.SetRuleEnabledUseCase
import com.lab.vibrationanalyzer.testutil.FakeSmartRuleRepository
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.OrchestratorFixture
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import com.lab.vibrationanalyzer.testutil.reading
import java.sql.SQLException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RulesViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = FakeSmartRuleRepository()
    private val logger = RecordingLogger()

    private class Env(val vm: RulesViewModel, val fx: OrchestratorFixture, val events: MutableList<RulesEvent>)

    private fun TestScope.env(): Env {
        val fx = OrchestratorFixture(this)
        val vm = RulesViewModel(
            ObserveRulesUseCase(repo), SaveRuleUseCase(repo, fx.orchestrator), DeleteRuleUseCase(repo, fx.orchestrator),
            SetRuleEnabledUseCase(repo), RestoreDefaultRulesUseCase(repo), fx.live, fx.orchestrator, ErrorHandler(logger)
        )
        val events = mutableListOf<RulesEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
        return Env(vm, fx, events)
    }

    @Test
    fun formInputIsSanitized() = runTest {
        val vm = env().vm
        vm.onAction(RulesAction.NameChanged("x".repeat(200)))
        vm.onAction(RulesAction.ThresholdChanged("-1a2.5.7xyz9999999999"))
        vm.onAction(RulesAction.HoldChanged("12ms"))
        vm.onAction(RulesAction.CooldownChanged("99999999999999"))
        vm.onAction(RulesAction.MetricChanged(RuleMetric.RMS))
        vm.onAction(RulesAction.OperatorChanged(RuleOperator.LTE))
        vm.onAction(RulesAction.ActionChanged(RuleAction.FLASHLIGHT))
        val f = vm.state.value.form
        assertTrue(f.name.length < 200)
        assertEquals("-12.579999", f.threshold)   // один роздільник, мінус лише на початку, ≤ 10 символів
        assertEquals("12", f.holdMs)
        assertEquals(9, f.cooldownMs.length)
        assertEquals(RuleMetric.RMS, f.metric)
        assertEquals(RuleOperator.LTE, f.operator)
        assertEquals(RuleAction.FLASHLIGHT, f.action)
    }

    @Test
    fun saveValidRuleClearsFormAndShowsMessage() = runTest {
        val e = env()
        e.vm.onAction(RulesAction.NameChanged("Удар"))
        e.vm.onAction(RulesAction.ThresholdChanged("15"))
        e.vm.onAction(RulesAction.SaveClick)
        runCurrent()
        assertEquals("Удар", e.vm.state.value.rules.single().name)
        assertEquals(RuleForm(), e.vm.state.value.form)
        assertTrue((e.events.single() as RulesEvent.ShowMessage).text.contains("Додано"))
    }

    @Test
    fun invalidRuleShowsBusinessErrorInForm() = runTest {
        val e = env()
        e.vm.onAction(RulesAction.ThresholdChanged(""))
        e.vm.onAction(RulesAction.SaveClick)
        runCurrent()
        val error = e.vm.state.value.formError
        assertNotNull(error)
        assertTrue(error != ErrorMapper.GENERIC_MESSAGE)   // бізнес-помилка — зрозумілий текст
        assertTrue(repo.rules.value.isEmpty())
        assertTrue(e.events.single() is RulesEvent.ShowError)
    }

    @Test
    fun editThenCancel() = runTest {
        val e = env()
        e.vm.onAction(RulesAction.RestoreDefaultsClick)
        runCurrent()
        val rule = e.vm.state.value.rules.first()
        e.vm.onAction(RulesAction.EditClick(rule))
        assertEquals(rule.id, e.vm.state.value.form.editingId)
        assertEquals(rule.name, e.vm.state.value.form.name)

        e.vm.onAction(RulesAction.NameChanged("Нова назва"))
        e.vm.onAction(RulesAction.SaveClick)
        runCurrent()
        assertEquals("Нова назва", repo.rules.value.first { it.id == rule.id }.name)
        assertTrue((e.events.last() as RulesEvent.ShowMessage).text.contains("Змінено"))

        e.vm.onAction(RulesAction.EditClick(rule))
        e.vm.onAction(RulesAction.CancelEditClick)
        assertEquals(RuleForm(), e.vm.state.value.form)
        assertNull(e.vm.state.value.formError)
    }

    @Test
    fun toggleDeleteAndRestore() = runTest {
        val e = env()
        e.vm.onAction(RulesAction.RestoreDefaultsClick)
        runCurrent()
        assertEquals(3, e.vm.state.value.rules.size)
        val rule = e.vm.state.value.rules.first()
        e.vm.onAction(RulesAction.EnabledToggled(rule, false))
        runCurrent()
        assertFalse(e.vm.state.value.rules.first().enabled)
        e.vm.onAction(RulesAction.DeleteClick(rule))
        runCurrent()
        assertEquals(2, e.vm.state.value.rules.size)
        assertTrue((e.events.last() as RulesEvent.ShowMessage).text.contains("видалено"))
    }

    @Test
    fun databaseErrorShowsGenericMessage() = runTest {
        val e = env()
        repo.failNext = SQLException("database is locked")
        e.vm.onAction(RulesAction.RestoreDefaultsClick)
        runCurrent()
        assertEquals(RulesEvent.ShowError(ErrorMapper.GENERIC_MESSAGE), e.events.single())
        assertTrue(logger.entries.single().throwable is SQLException)
    }

    @Test
    fun liveValuesFollowSensor() = runTest {
        val e = env()
        e.fx.live.publish(reading(rms = 0.7f, x = 3f))
        advanceTimeBy(300)
        val live = e.vm.state.value.liveValues
        assertEquals(3f, live[RuleMetric.AXIS_X]!!, 1e-6f)
        assertEquals(0.7f, live[RuleMetric.RMS]!!, 1e-6f)
        assertNull(live[RuleMetric.AI_TAMPER])
    }
}
