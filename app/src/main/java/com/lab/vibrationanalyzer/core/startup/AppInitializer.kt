package com.lab.vibrationanalyzer.core.startup

import com.lab.vibrationanalyzer.core.di.ApplicationScope
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.domain.repository.EventSyncRepository
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.system.StorageWatchdog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Запуск фонових частин системи (раніше — AppContainer.start()).
 * Викликається один раз із SmartVibrationApp.onCreate(); усі залежності дає Hilt.
 */
@Singleton
class AppInitializer @Inject constructor(
    @ApplicationScope private val scope: CoroutineScope,
    private val settings: SystemSettings,
    private val rules: SmartRuleRepository,
    private val orchestrator: SmartSystemOrchestrator,
    private val sync: EventSyncRepository,
    private val storageWatchdog: StorageWatchdog
) {
    fun start() {
        scope.launch {
            if (!settings.defaultRulesSeeded) {
                runCatching { rules.insertDefaults() }
                    .onSuccess { settings.defaultRulesSeeded = true }
                    .onFailure { AppLog.e(TAG, "не вдалося створити стандартні правила", it) }
            }
        }
        orchestrator.start()
        sync.start()
        storageWatchdog.start()
    }

    private companion object {
        const val TAG = "APP_INIT"
    }
}
