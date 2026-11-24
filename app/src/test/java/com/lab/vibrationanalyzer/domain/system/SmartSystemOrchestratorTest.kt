package com.lab.vibrationanalyzer.domain.system

import com.lab.vibrationanalyzer.data.device.ble.MockBleConnector
import com.lab.vibrationanalyzer.data.device.ble.VirtualVibroHub
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.data.repository.FakeStateEventDao
import com.lab.vibrationanalyzer.data.repository.StateEventRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ЛР7. Наскрізний сценарій без емулятора:
 * відлік сенсора → правила / стан → журнал у БД → команда на Mock-IoT хаб → запит синхронізації.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SmartSystemOrchestratorTest {

    private class Env(scope: TestScope, autoConnect: Boolean = true, rules: List<SmartRule> = emptyList()) {
        var now = 1_000_000L
        val live = VibrationRepositoryImpl()
        val dao = FakeStateEventDao()
        val events = StateEventRepositoryImpl(dao, StandardTestDispatcher(scope.testScheduler))
        val hub = VirtualVibroHub()
        val ble = MockBleConnector(scope.backgroundScope, hub, Random(7))
        val settings = SystemSettings(InMemorySettingsStorage()).apply { setBleAutoConnect(autoConnect) }
        val rulesFlow = MutableStateFlow(rules)
        var syncRequests = 0
        val orchestrator = SmartSystemOrchestrator(
            live = live, eventLog = events, rules = rulesFlow, ble = ble, settings = settings,
            scope = scope.backgroundScope, requestSync = { syncRequests++ }, clock = { now }
        )

        fun reading(rms: Float, state: VibrationState, x: Float = 0f) = VibrationReading(
            rms = rms, peak = rms, state = state, wearPercent = 0f, timestampMs = now,
            x = x, y = 9.81f, z = 0f, fx = x, fy = 9.81f, fz = 0f, magnitude = 9.81f
        )

        /** Подати відліки протягом [ms] мс з кроком 20 мс (50 Гц). */
        fun feed(scope: TestScope, ms: Long, rms: Float, state: VibrationState, x: Float = 0f) {
            var t = 0L
            while (t < ms) {
                now += 20
                live.publish(reading(rms, state, x))
                scope.runCurrent()
                t += 20
            }
        }

        fun types() = dao.rows.value.map { it.type }
    }

    @Test
    fun criticalVibrationStopsMotorAndRaisesHubAlarmThenLogsAndRequestsSync() = runTest {
        val env = Env(this)
        env.orchestrator.start()
        advanceTimeBy(2_000); runCurrent()                // автопідключення до VibroHub-15
        assertTrue(env.ble.connectionState.value.isConnected)
        assertTrue(env.hub.relayOn)

        env.feed(this, 1_000, rms = 0.1f, state = VibrationState.NORMAL)
        env.feed(this, 800, rms = 2.2f, state = VibrationState.CRITICAL)
        advanceTimeBy(1_000); runCurrent()                // BLE-кадри йдуть із затримкою ефіру

        assertFalse("RELAY:OFF — двигун зупинено", env.hub.relayOn)
        assertTrue("ALARM:ON — сирена хаба", env.hub.alarmOn)
        assertEquals(SystemStatus.CRITICAL, env.orchestrator.state.value.status)
        assertTrue(EventType.CRITICAL.name in env.types())
        assertTrue(env.dao.rows.value.any { it.type == EventType.BLE.name && it.message.contains("RELAY:OFF") })
        assertTrue(env.syncRequests >= 1)

        env.feed(this, 800, rms = 0.1f, state = VibrationState.NORMAL)
        advanceTimeBy(1_000); runCurrent()
        assertTrue(EventType.RECOVERED.name in env.types())
        assertFalse("сирену хаба вимкнено", env.hub.alarmOn)
        assertFalse("реле НЕ вмикається автоматично (бізнес-правило безпеки)", env.hub.relayOn)
    }

    @Test
    fun userRuleXGreaterThan10PublishesVibrationOutputAndLogsEvent() = runTest {
        val rule = SmartRule(1, "X > 10", RuleMetric.AXIS_X, RuleOperator.GT, 10f, RuleAction.VIBRATE, holdMs = 100)
        val env = Env(this, autoConnect = false, rules = listOf(rule))
        env.orchestrator.start()
        runCurrent()
        env.feed(this, 200, rms = 0.2f, state = VibrationState.NORMAL, x = 12f)
        assertTrue(env.live.ruleOutputs.value.vibrate)
        assertEquals(listOf("X > 10"), env.live.ruleOutputs.value.activeRuleNames)
        assertTrue(env.dao.rows.value.any { it.type == EventType.RULE.name && it.message.contains("X > 10") })
        assertEquals(setOf(1L), env.orchestrator.state.value.activeRuleIds)
    }

    @Test
    fun aiTamperWithLowRmsIsStillCritical() = runTest {
        val env = Env(this, autoConnect = false)
        env.orchestrator.start()
        runCurrent()
        env.live.publishAiInsight(
            AiInsight(
                top = VibrationClass.TAMPER, confidence = 0.9f,
                probabilities = VibrationClass.entries.associateWith { if (it == VibrationClass.TAMPER) 0.9f else 0.03f },
                rawTop = VibrationClass.TAMPER, anomaly = true, highActivity = true,
                inferenceMs = 1f, timestampMs = 0, count = 1
            )
        )
        env.feed(this, 800, rms = 0.4f, state = VibrationState.ELEVATED)
        assertEquals(SystemStatus.CRITICAL, env.orchestrator.state.value.status)
        assertTrue(env.dao.rows.value.any { it.type == EventType.CRITICAL.name && it.aiClass == "tamper" })
    }

    @Test
    fun relayRuleSendsCommandAndFailureWithoutConnectionIsLogged() = runTest {
        val rule = SmartRule(2, "RMS stop", RuleMetric.RMS, RuleOperator.GTE, 1.5f, RuleAction.BLE_RELAY_OFF, holdMs = 0)
        val env = Env(this, autoConnect = false, rules = listOf(rule))
        env.settings.setBleAutoProtect(false)
        env.orchestrator.start()
        runCurrent()
        env.feed(this, 100, rms = 1.8f, state = VibrationState.CRITICAL)
        advanceTimeBy(500); runCurrent()
        assertTrue(env.dao.rows.value.any { it.type == EventType.BLE.name && it.message.contains("НЕ доставлено") })
        assertEquals(1, env.orchestrator.state.value.bleCommandsFailed)
    }

    @Test
    fun eventsAreWrittenInOrder() = runTest {
        val env = Env(this, autoConnect = false)
        env.orchestrator.start()
        runCurrent()
        env.feed(this, 800, rms = 0.5f, state = VibrationState.ELEVATED)
        env.feed(this, 800, rms = 2f, state = VibrationState.CRITICAL)
        runCurrent()
        val ids = env.dao.rows.value.map { it.id }
        assertEquals(ids.sorted(), ids)
        assertEquals(EventType.SYSTEM.name, env.dao.rows.value.first().type)   // «Смарт-система запущена»
        assertTrue(env.types().containsAll(listOf(EventType.STATUS.name, EventType.CRITICAL.name)))
    }
}
