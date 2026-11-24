package com.lab.vibrationanalyzer.core.di

import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.data.remote.CloudConfig
import com.lab.vibrationanalyzer.data.remote.source.IEventUploader
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.data.sync.EventSyncManager
import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.device.IStorageMonitor
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.repository.EventSyncRepository
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.repository.StateEventRepository
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.system.StorageWatchdog
import com.lab.vibrationanalyzer.domain.system.SystemMessageSource
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope

/**
 * ЛР7: системний шар — те, що працює весь час життя процесу незалежно від відкритої вкладки.
 *
 * Оркестратор і менеджер синхронізації посилаються один на одного (оркестратор просить
 * «відправ зараз», менеджер питає в оркестратора звіт про стан). Цикл розірвано через
 * [dagger.Lazy]: об'єкт створюється лише при першому зверненні.
 */
@Module
@InstallIn(SingletonComponent::class)
object SystemModule {

    /** «Шина» живих даних у пам'яті — одна на весь додаток. */
    @Provides
    @Singleton
    fun provideVibrationRepository(): VibrationRepository = VibrationRepositoryImpl()

    @Provides
    @Singleton
    fun provideEventSync(
        events: StateEventRepository,
        uploader: IEventUploader,
        network: INetworkMonitor,
        config: CloudConfig,
        @ApplicationScope scope: CoroutineScope,
        orchestrator: Lazy<SmartSystemOrchestrator>
    ): EventSyncRepository {
        lateinit var manager: EventSyncManager
        manager = EventSyncManager(
            outbox = events,
            uploader = uploader,
            network = network,
            deviceId = config.deviceId,
            scope = scope,
            statusProvider = { orchestrator.get().statusReport(manager.state.value.pending) },
            logcat = { AppLog.d("EVENT_SYNC", it) }
        )
        return manager
    }

    @Provides
    @Singleton
    fun provideOrchestrator(
        live: VibrationRepository,
        events: StateEventRepository,
        rules: SmartRuleRepository,
        ble: IBleConnector,
        settings: SystemSettings,
        thresholds: ThresholdsRepository,
        @ApplicationScope scope: CoroutineScope,
        sync: Lazy<EventSyncRepository>
    ): SmartSystemOrchestrator = SmartSystemOrchestrator(
        live = live,
        eventLog = events,
        rules = rules.observeRules(),
        ble = ble,
        settings = settings,
        scope = scope,
        requestSync = { sync.get().requestSync() },
        logcat = { AppLog.d("ORCHESTRATOR", it) },
        thresholds = thresholds.thresholds
    )

    @Provides
    @Singleton
    fun provideStorageWatchdog(
        monitor: IStorageMonitor,
        events: StateEventRepository,
        @ApplicationScope scope: CoroutineScope
    ): StorageWatchdog = StorageWatchdog(
        monitor = monitor,
        scope = scope,
        cleanup = { events.cleanup() },
        logcat = { AppLog.w("STORAGE", it) }
    )

    /** Повідомлення для Snackbar головного екрана (MainViewModel) — ті самі, що шле оркестратор. */
    @Provides
    fun provideSystemMessages(orchestrator: SmartSystemOrchestrator): SystemMessageSource = orchestrator
}
