package com.lab.vibrationanalyzer.core.di

import android.app.Application
import android.database.sqlite.SQLiteFullException
import android.util.Log
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lab.vibrationanalyzer.BuildConfig
import com.lab.vibrationanalyzer.data.device.ml.ActivityClassifier
import com.lab.vibrationanalyzer.presentation.ai.AiViewModel
import com.lab.vibrationanalyzer.presentation.analytics.SensorViewModel
import com.lab.vibrationanalyzer.presentation.cloud.CloudViewModel
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardViewModel
import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.device.IStorageMonitor
import com.lab.vibrationanalyzer.data.device.system.NetworkMonitor
import com.lab.vibrationanalyzer.data.device.sensor.SensorReader
import com.lab.vibrationanalyzer.data.local.prefs.SharedPrefsSettingsStorage
import com.lab.vibrationanalyzer.data.device.system.StorageMonitor
import com.lab.vibrationanalyzer.domain.device.ISmartActuator
import com.lab.vibrationanalyzer.data.device.actuator.SmartActuator
import com.lab.vibrationanalyzer.domain.device.ble.IBleScanner
import com.lab.vibrationanalyzer.data.device.ble.MockBleConnector
import com.lab.vibrationanalyzer.data.device.ble.MockBleScanner
import com.lab.vibrationanalyzer.data.remote.source.ChannelMode
import com.lab.vibrationanalyzer.data.remote.CloudConfig
import com.lab.vibrationanalyzer.data.remote.source.FirebaseControlChannel
import com.lab.vibrationanalyzer.data.remote.source.FirebaseSdkCommandSource
import com.lab.vibrationanalyzer.data.remote.source.FirebaseSdkOptions
import com.lab.vibrationanalyzer.data.remote.source.ICloudCommandSource
import com.lab.vibrationanalyzer.data.remote.source.RetrofitCloudUploader
import com.lab.vibrationanalyzer.data.remote.source.RetrofitEventUploader
import com.lab.vibrationanalyzer.presentation.hub.HubViewModel
import com.lab.vibrationanalyzer.presentation.monitor.MonitorViewModel
import com.lab.vibrationanalyzer.data.repository.CloudRepository
import com.lab.vibrationanalyzer.data.repository.ControlRepository
import com.lab.vibrationanalyzer.data.sync.EventSyncManager
import com.lab.vibrationanalyzer.data.repository.SensorRecordRepository
import com.lab.vibrationanalyzer.data.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.data.repository.StateEventRepository
import com.lab.vibrationanalyzer.data.repository.VibrationRepository
import com.lab.vibrationanalyzer.data.local.db.AppDatabase
import com.lab.vibrationanalyzer.presentation.rules.RulesViewModel
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.system.StorageWatchdog
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * ЛР7. Manual Dependency Injection — «контейнер залежностей».
 *
 * Тут, і ТІЛЬКИ тут, створюються всі довгоживучі об'єкти системи і з'єднуються між собою.
 * Решта класів отримують залежності через конструктор і нічого не створюють самі:
 *   - ViewModel не викликають `SmartActuator(app)` чи `(app as SmartVibrationApp).repository`;
 *   - репозиторії отримують DAO, мережу, логер ззовні;
 *   - оркестратор отримує інтерфейси (IEventLog, IBleConnector), а не конкретні класи.
 *
 * Переваги (питання захисту «навіщо DI?»):
 *  1. Один екземпляр на процес (БД, мережа, BLE-з'єднання, актуатор) — немає дублів і конфліктів.
 *  2. Тестованість: у JVM-тестах замість Room/Retrofit/Bluetooth підставляються фейки.
 *  3. Видно граф залежностей в одному файлі — легко замінити Mock BLE на справжній BluetoothGatt.
 *
 * Чому не Hilt/Koin: методичка дозволяє Manual DI; він не потребує кодогенерації (kapt/KSP)
 * і показує, що саме робить DI-фреймворк «під капотом». Перехід на Hilt — лише анотації
 * @Inject/@Module замість цього файлу.
 *
 * Усе створюється `by lazy` — при першому зверненні, у потрібному порядку.
 * Контейнер тримає ЛИШЕ applicationContext → витоку Activity бути не може.
 */
class AppContainer(private val app: Application) {

    /**
     * Область корутин рівня додатка: живе, поки живе процес.
     * SupervisorJob — падіння однієї корутини не зупиняє решту; обробник лише пише в Logcat.
     */
    val applicationScope: CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, e -> Log.e(TAG, "необроблений виняток у applicationScope", e) }
    )

    // ---------- Налаштування і «шина даних» ----------

    val settings: SystemSettings by lazy { SystemSettings(SharedPrefsSettingsStorage(app)) }

    /** ЛР2–ЛР6: «живі» дані в пам'яті (останній відлік, прогноз ШІ, стан актуатора, правила). */
    val vibrationRepository: VibrationRepository by lazy { VibrationRepository() }

    // ---------- ЛР5 + ЛР7: локальна БД Room ----------

    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }

    val sensorRecordRepository: SensorRecordRepository by lazy {
        SensorRecordRepository(database.sensorRecordDao())
    }

    val stateEventRepository: StateEventRepository by lazy {
        StateEventRepository(
            dao = database.stateEventDao(),
            isDiskFull = { it is SQLiteFullException || it.message?.contains("SQLITE_FULL") == true },
            extraCleanup = { sensorRecordRepository.deleteOldest(EMERGENCY_SENSOR_ROWS) },
            logcat = { Log.w("STORAGE", it) }
        )
    }

    val smartRuleRepository: SmartRuleRepository by lazy { SmartRuleRepository(database.smartRuleDao()) }

    val storageMonitor: IStorageMonitor by lazy { StorageMonitor(app) }

    val storageWatchdog: StorageWatchdog by lazy {
        StorageWatchdog(
            monitor = storageMonitor,
            scope = applicationScope,
            cleanup = { stateEventRepository.cleanup() },
            logcat = { Log.w("STORAGE", it) }
        )
    }

    // ---------- ЛР3: хмара ----------

    /** Адреса хмари з local.properties (через BuildConfig), а не з коду. */
    val cloudConfig: CloudConfig by lazy {
        try {
            CloudConfig.from(BuildConfig.CLOUD_URL, BuildConfig.CLOUD_AUTH, BuildConfig.DEVICE_ID)
        } catch (e: IllegalArgumentException) {
            Log.e("CLOUD_SYNC", "Некоректний cloud.url у local.properties: ${e.message}")
            CloudConfig.from("", "", BuildConfig.DEVICE_ID)   // запасний варіант — тестовий REST API
        }
    }

    val networkMonitor: INetworkMonitor by lazy { NetworkMonitor(app) }

    val cloudRepository: CloudRepository by lazy {
        CloudRepository(
            uploader = RetrofitCloudUploader(cloudConfig),
            network = networkMonitor,
            logcat = { Log.d("CLOUD_SYNC", it) }
        )
    }

    /** ЛР7: журнал подій з Room → Firebase (офлайн-черга з повторними спробами). */
    val eventSyncManager: EventSyncManager by lazy {
        EventSyncManager(
            outbox = stateEventRepository,
            uploader = RetrofitEventUploader(cloudConfig),
            network = networkMonitor,
            deviceId = cloudConfig.deviceId,
            scope = applicationScope,
            statusProvider = { orchestrator.statusReport(eventSyncManager.state.value.pending) },
            logcat = { Log.d("EVENT_SYNC", it) }
        )
    }

    // ---------- ЛР4: дистанційне керування (Cloud-to-Device) ----------

    /** Ключі Firebase SDK з google-services.json (gradle кладе їх у BuildConfig). */
    private val firebaseSdkOptions: FirebaseSdkOptions by lazy {
        FirebaseSdkOptions(
            applicationId = BuildConfig.FIREBASE_APP_ID,
            apiKey = BuildConfig.FIREBASE_API_KEY,
            projectId = BuildConfig.FIREBASE_PROJECT_ID,
            databaseUrl = if (cloudConfig.mode == CloudConfig.Mode.FIREBASE) cloudConfig.baseUrl
            else BuildConfig.FIREBASE_DB_URL
        )
    }

    /** Канал команд з Firebase (SDK → SSE → Polling), як у ЛР4. */
    val controlRepository: ControlRepository by lazy {
        val sources = linkedMapOf<ChannelMode, ICloudCommandSource>()
        if (firebaseSdkOptions.isComplete) {
            sources[ChannelMode.FIREBASE_SDK] =
                FirebaseSdkCommandSource(app, firebaseSdkOptions, cloudConfig.deviceId)
        }
        val restConfig = when {
            cloudConfig.mode == CloudConfig.Mode.FIREBASE -> cloudConfig
            firebaseSdkOptions.databaseUrl.isNotBlank() -> runCatching {
                CloudConfig.from(firebaseSdkOptions.databaseUrl, BuildConfig.CLOUD_AUTH, BuildConfig.DEVICE_ID)
            }.getOrNull()?.takeIf { it.mode == CloudConfig.Mode.FIREBASE }
            else -> null
        }
        val channel = restConfig?.let { FirebaseControlChannel(it) }
        if (channel != null) {
            sources[ChannelMode.EVENT_DRIVEN] = channel.eventSource
            sources[ChannelMode.POLLING] = channel.pollingSource
        }
        ControlRepository(
            sources = sources,
            feedback = channel?.feedback,
            logcat = { Log.d("C2D", it) }
        )
    }

    // ---------- ЛР4: актуатори, ЛР2: Mock-BLE ----------

    /** Один актуатор на процес: ним керують і екран «Керування», і кнопки Dashboard. */
    val actuator: ISmartActuator by lazy { SmartActuator(app) }

    val bleScanner: IBleScanner by lazy { MockBleScanner() }

    /** Спільне BLE-з'єднання з VibroHub-15 (живе в applicationScope, а не у viewModelScope). */
    val bleConnector: MockBleConnector by lazy { MockBleConnector(scope = applicationScope) }

    // ---------- ЛР7: оркестратор наскрізного сценарію ----------

    val orchestrator: SmartSystemOrchestrator by lazy {
        SmartSystemOrchestrator(
            live = vibrationRepository,
            eventLog = stateEventRepository,
            rules = smartRuleRepository.observeRules(),
            ble = bleConnector,
            settings = settings,
            scope = applicationScope,
            requestSync = { eventSyncManager.requestSync() },
            logcat = { Log.d("ORCHESTRATOR", it) }
        )
    }

    /** Запуск фонових частин системи. Викликається один раз з Application.onCreate(). */
    fun start() {
        applicationScope.launch {
            if (!settings.defaultRulesSeeded) {
                runCatching { smartRuleRepository.insertDefaults() }
                    .onSuccess { settings.defaultRulesSeeded = true }
                    .onFailure { Log.e(TAG, "не вдалося створити стандартні правила", it) }
            }
        }
        orchestrator.start()
        eventSyncManager.start()
        storageWatchdog.start()
    }

    // ---------- Фабрика ViewModel (Manual DI для MVVM) ----------

    /**
     * Фабрика, яку MainActivity передає в `by viewModels { … }`.
     * Кожен initializer описує, ЯКІ залежності отримує конкретна ViewModel.
     * Самі ViewModel більше не наслідують AndroidViewModel і не бачать Application.
     */
    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            MonitorViewModel(SensorReader(app), vibrationRepository, cloudRepository, settings)
        }
        initializer {
            AiViewModel(vibrationRepository) { ActivityClassifier(app) }
        }
        initializer {
            SensorViewModel(vibrationRepository, sensorRecordRepository)
        }
        initializer {
            CloudViewModel(vibrationRepository, cloudRepository, networkMonitor, cloudConfig)
        }
        initializer {
            ControlViewModel(vibrationRepository, controlRepository, actuator)
        }
        initializer {
            HubViewModel(vibrationRepository, bleScanner, bleConnector, settings)
        }
        initializer {
            DashboardViewModel(
                live = vibrationRepository,
                events = stateEventRepository,
                cloudRepository = cloudRepository,
                sync = eventSyncManager,
                orchestrator = orchestrator,
                ble = bleConnector,
                settings = settings,
                storage = stateEventRepository.storage,
                storageInfo = storageWatchdog.state
            )
        }
        initializer {
            RulesViewModel(smartRuleRepository, vibrationRepository, orchestrator)
        }
    }

    private companion object {
        const val TAG = "APP_CONTAINER"
        const val EMERGENCY_SENSOR_ROWS = 5_000
    }
}
