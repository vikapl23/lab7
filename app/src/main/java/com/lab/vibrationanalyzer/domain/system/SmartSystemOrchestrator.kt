package com.lab.vibrationanalyzer.domain.system

import com.lab.vibrationanalyzer.domain.engine.SystemStateTracker
import com.lab.vibrationanalyzer.domain.engine.TrackerInput
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.domain.settings.SystemSettings

import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.data.remote.source.DeviceStatusReport
import com.lab.vibrationanalyzer.data.repository.IEventLog
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.data.repository.VibrationRepository
import com.lab.vibrationanalyzer.data.local.entity.StateEvent
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleFiring
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.engine.SmartRuleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/** ЛР7. Що оркестратор показує на Dashboard і екрані «Правила». */
data class OrchestratorState(
    val started: Boolean = false,
    val status: SystemStatus = SystemStatus.NORMAL,
    val activeRuleIds: Set<Long> = emptySet(),
    val activeRuleNames: List<String> = emptyList(),
    val firedCount: Int = 0,
    val lastFired: String? = null,
    val lastFiredAtMs: Long? = null,
    val eventsLogged: Int = 0,
    val bleCommandsSent: Int = 0,
    val bleCommandsFailed: Int = 0,
    val lastBleCommand: String? = null,
    val criticalCount: Int = 0
)

/**
 * ЛР7. Оркестратор — «диригент» наскрізного сценарію. Живе весь час роботи процесу
 * (створюється в AppContainer, scope = applicationScope), тому не залежить від того,
 * яка вкладка відкрита, і не перестворюється при повороті екрана.
 *
 * Наскрізний ланцюжок (вимога ЛР7):
 *  1. Input      — SensorReader (ЛР1) → фільтр шуму → VibrationAnalyzer → VibrationRepository.latest
 *  2. Edge AI    — AiViewModel (ЛР6) кладе прогноз TFLite у VibrationRepository.aiInsight
 *  3. ТУТ: smart-правила + SystemStateTracker вирішують, що сталося
 *  4. Local DB   — кожна важлива подія → [eventLog] (Room, таблиця state_events, ЛР5)
 *  5. Cloud Sync — EventSyncManager відправляє несинхронізовані події у Firebase (ЛР3)
 *  6. Output     — критичний стан: DecisionEngine вмикає сирену і прожектор (ЛР4),
 *                  а оркестратор шле RELAY:OFF + ALARM:ON на Mock-IoT хаб VibroHub-15 (ЛР2)
 *
 * Оркестратор залежить лише від інтерфейсів (IEventLog, IBleConnector, Flow правил),
 * тому весь сценарій перевіряється JVM-тестом SmartSystemOrchestratorTest без емулятора.
 */
class SmartSystemOrchestrator(
    private val live: VibrationRepository,
    private val eventLog: IEventLog,
    private val rules: Flow<List<SmartRule>>,
    private val ble: IBleConnector,
    private val settings: SystemSettings,
    private val scope: CoroutineScope,
    private val requestSync: () -> Unit = {},
    private val clock: () -> Long = System::currentTimeMillis,
    private val engine: SmartRuleEngine = SmartRuleEngine(),
    private val tracker: SystemStateTracker = SystemStateTracker(),
    private val hubDevice: BleDevice = VibroHubProfile.virtualDevice,
    private val logcat: (String) -> Unit = {}
) {
    private val _state = MutableStateFlow(OrchestratorState())
    val state: StateFlow<OrchestratorState> = _state.asStateFlow()

    /** Короткі повідомлення для Snackbar («Правило … спрацювало», «Критичний стан»). */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /**
     * Черга подій на запис у БД. Один споживач → події пишуться строго в порядку виникнення.
     * Обмежена (256) з DROP_OLDEST: якщо БД «зависла», пам'ять не росте безмежно.
     */
    private val eventQueue = Channel<StateEvent>(capacity = 256, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private var currentRules: List<SmartRule> = emptyList()
    private var lastReading: VibrationReading? = null
    private var hubAlarmByRule = false
    private var hubAlarmByCritical = false
    private var hubAlarmSent = false
    private val connectMutex = Mutex()

    fun start() {
        if (_state.value.started) return
        _state.update { it.copy(started = true) }
        scope.launch {
            for (event in eventQueue) {
                if (eventLog.log(event) != null) _state.update { it.copy(eventsLogged = it.eventsLogged + 1) }
            }
        }
        scope.launch { rules.collect { currentRules = it } }
        scope.launch { live.latest.filterNotNull().collect(::onReading) }
        if (settings.bleAutoConnect.value) scope.launch { ensureHubConnected() }
        logEvent(EventType.SYSTEM, "Смарт-система запущена")
    }

    /** Викликається на КОЖЕН відлік (~50/с) у головному потоці: лише швидкі обчислення, без I/O. */
    internal fun onReading(r: VibrationReading) {
        lastReading = r
        val insight = live.aiInsight.value
        val sample = RuleSample(
            timestampMs = r.timestampMs,
            x = r.fx, y = r.fy, z = r.fz,
            magnitude = r.magnitude,
            rms = r.rms,
            peak = r.peak,
            wearPercent = r.wearPercent,
            aiTamperPercent = insight?.probabilities?.get(VibrationClass.TAMPER)?.times(100f),
            aiMachinePercent = insight?.probabilities?.get(VibrationClass.MACHINE)?.times(100f)
        )

        // 1. Smart-правила користувача
        val evaluation = engine.evaluate(currentRules, sample)
        if (evaluation.outputs != live.ruleOutputs.value) live.publishRuleOutputs(evaluation.outputs)
        evaluation.fired.forEach { onRuleFired(it, insight) }
        evaluation.released.forEach { logcat("правило відпущено: ${it.name}") }
        hubAlarmByRule = evaluation.outputs.hubAlarm

        // 2. Загальний стан системи → події в журнал
        val events = tracker.update(
            TrackerInput(
                nowMs = r.timestampMs,
                vibrationState = r.state,
                rms = r.rms,
                aiClass = insight?.top,
                aiAnomaly = insight?.anomaly == true,
                actuatorOn = live.actuatorActive.value
            )
        )
        for (e in events) {
            enqueue(e.type, e.status, e.message, r, insight)
            when (e.type) {
                EventType.CRITICAL -> onCritical(e.message)
                EventType.RECOVERED -> onRecovered()
                else -> Unit
            }
        }

        // 3. Сирена хаба: потрібна, якщо її вимагає правило або критичний стан
        updateHubAlarm()

        _state.update {
            it.copy(
                status = tracker.status,
                activeRuleIds = engine.activeIds,
                activeRuleNames = evaluation.outputs.activeRuleNames
            )
        }
    }

    private fun onRuleFired(f: RuleFiring, insight: AiInsight?) {
        val rule = f.rule
        val text = "Правило «${rule.name}»: ${rule.metric.title} = ${fmt(f.value)} ${rule.metric.unit} " +
            "${rule.operator.symbol} ${SmartRule.formatThreshold(rule.threshold)} → ${rule.action.title}"
        logcat(text)
        enqueue(EventType.RULE, tracker.status, text, lastReading, insight)
        _messages.tryEmit("⚡ ${rule.name}: ${rule.action.title}")
        _state.update { it.copy(firedCount = it.firedCount + 1, lastFired = text, lastFiredAtMs = f.timestampMs) }
        when (rule.action) {
            RuleAction.BLE_RELAY_OFF -> sendHubCommand(VibroHubProfile.CMD_RELAY_OFF, "правило «${rule.name}»")
            RuleAction.CLOUD_ALERT -> requestSync()
            // VIBRATE / FLASHLIGHT / BLE_ALARM — «рівневі»: їх виконує DecisionEngine і updateHubAlarm()
            RuleAction.VIBRATE, RuleAction.FLASHLIGHT, RuleAction.BLE_ALARM -> Unit
        }
    }

    /** Бізнес-правило: критичний стан → зупинити двигун і ввімкнути сирену хаба, звіт — у хмару негайно. */
    private fun onCritical(reason: String) {
        _state.update { it.copy(criticalCount = it.criticalCount + 1) }
        _messages.tryEmit("🚨 Критичний стан: $reason")
        if (settings.bleAutoProtect.value) {
            hubAlarmByCritical = true
            sendHubCommand(VibroHubProfile.CMD_RELAY_OFF, "критичний стан")
        }
        requestSync()
    }

    /**
     * Повернення з критичного: сирену хаба вимикаємо, а реле двигуна — НІ.
     * Бізнес-правило безпеки: після аварійної зупинки двигун вмикає лише оператор
     * (кнопка «Реле ON» на Dashboard), бо вібрація могла зникнути саме через зупинку.
     */
    private fun onRecovered() {
        hubAlarmByCritical = false
        _messages.tryEmit("✅ Вібрація в нормі. Двигун лишається вимкненим до рішення оператора")
    }

    private fun updateHubAlarm() {
        val want = hubAlarmByRule || hubAlarmByCritical
        if (want == hubAlarmSent) return
        hubAlarmSent = want
        sendHubCommand(
            if (want) VibroHubProfile.CMD_ALARM_ON else VibroHubProfile.CMD_ALARM_OFF,
            if (want) "тривога" else "тривогу знято"
        )
    }

    /** Відправити команду на смарт-хаб (за потреби спершу підключитися). Результат — у журнал. */
    fun sendHubCommand(command: String, reason: String): Job = scope.launch {
        if (!ensureHubConnected()) {
            _state.update { it.copy(bleCommandsFailed = it.bleCommandsFailed + 1, lastBleCommand = "$command ✗") }
            logEvent(EventType.BLE, "$command ($reason) НЕ доставлено: немає з'єднання з ${hubDevice.name}")
            return@launch
        }
        ble.sendData(command)
            .onSuccess {
                _state.update { it.copy(bleCommandsSent = it.bleCommandsSent + 1, lastBleCommand = "$command ✓") }
                logEvent(EventType.BLE, "→ ${hubDevice.name}: $command ($reason) — ACK отримано")
            }
            .onFailure { e ->
                _state.update { it.copy(bleCommandsFailed = it.bleCommandsFailed + 1, lastBleCommand = "$command ✗") }
                logEvent(EventType.BLE, "→ ${hubDevice.name}: $command ($reason) — помилка: ${e.message}")
            }
    }

    /** Чи є з'єднання з хабом; якщо немає і дозволено — підключаємось (не більше одного підключення разом). */
    suspend fun ensureHubConnected(): Boolean = connectMutex.withLock {
        val current = ble.connectionState.value
        if (current.isConnected) return@withLock true
        if (!settings.bleAutoConnect.value) return@withLock false
        if (current == BleConnectionState.DISCONNECTED) {
            val ok = ble.connect(hubDevice).isSuccess
            logcat("автопідключення до ${hubDevice.name}: ${if (ok) "успішно" else "невдало"}")
            return@withLock ok
        }
        // CONNECTING / RECONNECTING — чекаємо до 3 с
        withTimeoutOrNull(HUB_WAIT_MS) { ble.connectionState.first { it.isConnected } } != null
    }

    /** Записати довільну подію (наприклад, «користувач змінив правило»). */
    fun logEvent(type: EventType, message: String) {
        enqueue(type, tracker.status, message, lastReading, live.aiInsight.value)
    }

    /** Звіт про стан для вузла devices/<id>/status у Firebase. */
    fun statusReport(pendingEvents: Int): DeviceStatusReport = DeviceStatusReport(
        status = tracker.status.name,
        rms = Math.round((lastReading?.rms ?: 0f) * 100f) / 100f,
        aiClass = live.aiInsight.value?.top?.label,
        actuatorOn = live.actuatorActive.value,
        activeRules = _state.value.activeRuleNames,
        pendingEvents = pendingEvents,
        updatedAt = clock()
    )

    private fun enqueue(
        type: EventType,
        status: SystemStatus,
        message: String,
        reading: VibrationReading?,
        insight: AiInsight?
    ) {
        eventQueue.trySend(
            StateEvent(
                timestamp = clock(),
                type = type.name,
                status = status.name,
                rms = reading?.rms ?: 0f,
                aiClass = insight?.top?.label,
                aiConfidence = insight?.confidence,
                actuatorOn = live.actuatorActive.value,
                message = message
            )
        )
    }

    private fun fmt(v: Float) = String.format(Locale.US, "%.2f", v)

    private companion object {
        const val HUB_WAIT_MS = 3_000L
    }
}
