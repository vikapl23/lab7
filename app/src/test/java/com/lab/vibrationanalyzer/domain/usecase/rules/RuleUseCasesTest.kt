package com.lab.vibrationanalyzer.domain.usecase.rules

import com.lab.vibrationanalyzer.core.error.ValidationException
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.testutil.FakeSmartRuleRepository
import com.lab.vibrationanalyzer.testutil.OrchestratorFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RuleUseCasesTest {

    private fun draft(threshold: String = "10", id: Long = 0, name: String = "Тест") = RuleDraft(
        id = id, name = name, metric = RuleMetric.AXIS_X, operator = RuleOperator.GT,
        thresholdText = threshold, action = RuleAction.VIBRATE, holdText = "100", cooldownText = "1000"
    )

    @Test
    fun saveValidatesStoresAndLogs() = runTest {
        val repo = FakeSmartRuleRepository()
        val fx = OrchestratorFixture(this).apply { orchestrator.start() }
        val saved = SaveRuleUseCase(repo, fx.orchestrator)(draft("12,5"))
        runCurrent()
        assertEquals(1L, saved.id)
        assertEquals(12.5f, saved.threshold)
        assertEquals(listOf(saved), ObserveRulesUseCase(repo)().first())
        assertTrue(fx.dao.rows.value.any { it.message.startsWith("Додано правило") })
    }

    @Test
    fun saveExistingRuleLogsChange() = runTest {
        val repo = FakeSmartRuleRepository(listOf(SmartRule(id = 4, name = "A", metric = RuleMetric.RMS, operator = RuleOperator.GTE, threshold = 1f, action = RuleAction.VIBRATE)))
        val fx = OrchestratorFixture(this).apply { orchestrator.start() }
        SaveRuleUseCase(repo, fx.orchestrator)(draft(id = 4, name = "B"))
        runCurrent()
        assertEquals("B", repo.rules.value.single().name)
        assertTrue(fx.dao.rows.value.any { it.message.startsWith("Змінено правило") })
    }

    @Test
    fun saveRejectsInvalidThreshold() = runTest {
        val repo = FakeSmartRuleRepository()
        try {
            SaveRuleUseCase(repo, OrchestratorFixture(this).orchestrator)(draft("abc"))
            fail("має бути ValidationException")
        } catch (e: ValidationException) {
            assertTrue(repo.rules.value.isEmpty())
        }
    }

    @Test
    fun deleteToggleAndRestore() = runTest {
        val repo = FakeSmartRuleRepository()
        val fx = OrchestratorFixture(this).apply { orchestrator.start() }
        RestoreDefaultRulesUseCase(repo)()
        assertEquals(3, repo.rules.value.size)
        val first = repo.rules.value.first()

        SetRuleEnabledUseCase(repo)(first.id, false)
        assertFalse(repo.rules.value.first().enabled)

        DeleteRuleUseCase(repo, fx.orchestrator)(first)
        runCurrent()
        assertEquals(2, repo.rules.value.size)
        assertTrue(fx.dao.rows.value.any { it.message.contains("Видалено правило") })
    }
}
