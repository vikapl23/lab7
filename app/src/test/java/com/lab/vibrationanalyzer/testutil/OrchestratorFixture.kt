package com.lab.vibrationanalyzer.testutil

import com.lab.vibrationanalyzer.data.device.ble.MockBleConnector
import com.lab.vibrationanalyzer.data.device.ble.VirtualVibroHub
import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.data.repository.FakeStateEventDao
import com.lab.vibrationanalyzer.data.repository.StateEventRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/** Справжній оркестратор на фейках (БД у пам'яті, віртуальний BLE-хаб) для тестів ViewModel і use case. */
class OrchestratorFixture(
    testScope: TestScope,
    scope: CoroutineScope = testScope.backgroundScope,
    rules: Flow<List<SmartRule>> = MutableStateFlow(emptyList()),
    autoConnect: Boolean = false
) {
    val live = VibrationRepositoryImpl()
    val dao = FakeStateEventDao()
    val events = StateEventRepositoryImpl(dao, StandardTestDispatcher(testScope.testScheduler))
    val hub = VirtualVibroHub()
    val ble = MockBleConnector(scope, hub, Random(15))
    val settings = SystemSettings(InMemorySettingsStorage()).apply { setBleAutoConnect(autoConnect) }
    val orchestrator = SmartSystemOrchestrator(
        live = live, eventLog = events, rules = rules, ble = ble, settings = settings, scope = scope
    )
}
