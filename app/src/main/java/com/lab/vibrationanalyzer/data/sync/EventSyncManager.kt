package com.lab.vibrationanalyzer.data.sync

import com.lab.vibrationanalyzer.data.repository.IEventOutbox

import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.data.remote.source.DeviceStatusReport
import com.lab.vibrationanalyzer.data.remote.source.EventReport
import com.lab.vibrationanalyzer.data.remote.source.IEventUploader
import com.lab.vibrationanalyzer.data.local.entity.StateEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ЛР7. Стан синхронізації журналу подій — показується на Dashboard. */
data class OutboxState(
    val backendName: String = "",
    val endpoint: String = "",
    val online: Boolean = false,
    val pending: Int = 0,              // скільки подій у БД ще не відправлено
    val syncing: Boolean = false,
    val sentTotal: Int = 0,
    val lastSyncAtMs: Long? = null,
    val lastBatchSize: Int = 0,
    val lastError: String? = null,
    val failedAttempts: Int = 0,
    val nextRetryInMs: Long? = null
)

/**
 * ЛР7. Фонова синхронізація «БД → хмара» (патерн Transactional Outbox).
 *
 * Сценарій «Втрата зв'язку» з методички:
 *  1. Wi-Fi вимкнено → оркестратор далі пише події в Room (synced = 0), лічильник pending росте.
 *  2. Wi-Fi увімкнено → NetworkMonitor.isOnline стає true → [drain] бере найстаріші
 *     [batchSize] подій і відправляє ОДНИМ запитом, позначає synced = 1, бере наступну пачку…
 *  3. Сервер не відповів → подія лишається в БД, повтор через 2 → 5 → 15 → 30 с (backoff).
 *
 * Гарантії:
 *  - нічого не губиться: подія видаляється з черги лише ПІСЛЯ успішної відповіді сервера;
 *  - порядок: пачки йдуть від старих до нових, одночасно працює лише один [drain];
 *  - без дублікатів: ключ у Firebase = id у БД (повтор перезаписує той самий вузол).
 *
 * Не залежить від Android: мережа — [INetworkMonitor], БД — [IEventOutbox], HTTP — [IEventUploader].
 */
class EventSyncManager(
    private val outbox: IEventOutbox,
    private val uploader: IEventUploader,
    private val network: INetworkMonitor,
    private val deviceId: String,
    private val scope: CoroutineScope,
    private val statusProvider: () -> DeviceStatusReport? = { null },
    private val clock: () -> Long = System::currentTimeMillis,
    private val batchSize: Int = 20,
    private val retryDelaysMs: List<Long> = listOf(2_000, 5_000, 15_000, 30_000),
    private val logcat: (String) -> Unit = {}
) {
    private val _state = MutableStateFlow(
        OutboxState(backendName = uploader.backendName, endpoint = uploader.endpoint, online = network.isOnline.value)
    )
    val state: StateFlow<OutboxState> = _state.asStateFlow()

    /** CONFLATED: десять «є що відправити» поспіль зливаються в один запуск drain(). */
    private val trigger = Channel<Unit>(Channel.CONFLATED)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            network.isOnline.collect { online ->
                _state.update { it.copy(online = online) }
                logcat(if (online) "мережа є → перевіряємо чергу" else "мережі немає → події накопичуються в БД")
                if (online) trigger.trySend(Unit)
            }
        }
        scope.launch {
            outbox.observeUnsyncedCount().collect { n ->
                _state.update { it.copy(pending = n) }
                if (n > 0) trigger.trySend(Unit)
            }
        }
        scope.launch {
            for (signal in trigger) drain()
        }
    }

    /** Кнопка «Синхронізувати зараз» або правило з дією CLOUD_ALERT. */
    fun requestSync() {
        trigger.trySend(Unit)
    }

    /** Відправляє чергу пачками, поки є мережа і є що слати. */
    private suspend fun drain() {
        var attempt = 0
        try {
            while (network.isOnline.value) {
                val batch = outbox.unsynced(batchSize)
                if (batch.isEmpty()) break
                _state.update { it.copy(syncing = true, nextRetryInMs = null) }
                try {
                    uploader.uploadBatch(batch.map { it.toReport() }, statusProvider())
                    outbox.markSynced(batch.map { it.id })
                    attempt = 0
                    _state.update {
                        it.copy(
                            sentTotal = it.sentTotal + batch.size,
                            lastBatchSize = batch.size,
                            lastSyncAtMs = clock(),
                            lastError = null
                        )
                    }
                    logcat("відправлено пачку: ${batch.size} подій (id ${batch.first().id}…${batch.last().id})")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val message = e.message ?: e.javaClass.simpleName
                    outbox.markFailed(batch.map { it.id })
                    val wait = retryDelaysMs[attempt.coerceAtMost(retryDelaysMs.lastIndex)]
                    attempt++
                    _state.update {
                        it.copy(lastError = message, failedAttempts = it.failedAttempts + 1, syncing = false, nextRetryInMs = wait)
                    }
                    logcat("помилка відправки ($message), повтор через $wait мс")
                    delay(wait)
                }
            }
        } finally {
            _state.update { it.copy(syncing = false, nextRetryInMs = null) }
        }
    }

    private fun StateEvent.toReport() = EventReport(
        localId = id,
        deviceId = deviceId,
        timestamp = timestamp,
        type = type,
        status = status,
        rms = Math.round(rms * 100f) / 100f,
        aiClass = aiClass,
        aiConfidence = aiConfidence?.let { Math.round(it * 100f) / 100f },
        actuatorOn = actuatorOn,
        message = message,
        delayed = clock() - timestamp > DELAYED_AFTER_MS || syncAttempts > 0
    )

    private companion object {
        /** Подія старша за 10 с на момент відправки вважається «відкладеною» (була офлайн). */
        const val DELAYED_AFTER_MS = 10_000L
    }
}
