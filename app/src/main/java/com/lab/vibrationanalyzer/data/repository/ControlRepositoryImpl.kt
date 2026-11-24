package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.domain.repository.ControlRepository

import com.lab.vibrationanalyzer.domain.model.describe

import com.lab.vibrationanalyzer.domain.model.ChannelStatus
import com.lab.vibrationanalyzer.domain.model.ControlLogEntry
import com.lab.vibrationanalyzer.domain.model.RemoteControlState

import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.ControlCommand

import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.data.remote.source.IActuatorFeedback
import com.lab.vibrationanalyzer.data.remote.source.ICloudCommandSource
import com.lab.vibrationanalyzer.data.remote.source.ControlUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ЛР4. Репозиторій дистанційного керування (Cloud-to-Device + зворотний зв'язок).
 *
 * ViewModel не знає, ЯК приходять команди: через потік подій чи через опитування.
 * Вона лише викликає [listen] і читає [state]. Перепідключення після обриву
 * (зник інтернет, сервер закрив потік) теж робить репозиторій.
 */
class ControlRepositoryImpl(
    private val sources: Map<ChannelMode, ICloudCommandSource>,
    private val feedback: IActuatorFeedback?,
    private val clock: () -> Long = System::currentTimeMillis,
    private val retryDelaysMs: List<Long> = listOf(1_000, 2_000, 5_000, 10_000),
    private val logSize: Int = 30,
    private val logcat: (String) -> Unit = {}
) : ControlRepository {
    override val isConfigured: Boolean get() = sources.isNotEmpty()

    /** Які режими доступні (SDK — лише якщо є google-services.json). */
    override val availableModes: List<ChannelMode> get() = ChannelMode.entries.filter { it in sources }

    private val _state = MutableStateFlow(
        RemoteControlState(
            status = if (sources.isEmpty()) ChannelStatus.NOT_CONFIGURED else ChannelStatus.STOPPED,
            mode = sources.keys.firstOrNull() ?: ChannelMode.EVENT_DRIVEN,
            endpoint = sources.values.firstOrNull()?.endpoint.orEmpty(),
            feedbackEndpoint = feedback?.endpoint.orEmpty()
        )
    )
    override val state: StateFlow<RemoteControlState> = _state.asStateFlow()

    /**
     * Слухати команди, поки корутину не скасують. Викликається з viewModelScope.launch.
     * Після помилки чекає 1 → 2 → 5 → 10 с і пробує знову.
     */
    override suspend fun listen(mode: ChannelMode) {
        val source = sources[mode] ?: return
        _state.update {
            it.copy(mode = mode, endpoint = source.endpoint, status = ChannelStatus.CONNECTING, lastError = null)
        }
        addLog("канал: ${mode.title}")
        var attempt = 0
        try {
            while (true) {
                try {
                    source.updates().collect { update ->
                        attempt = 0   // зв'язок є — лічильник спроб скидаємо
                        onUpdate(mode, update)
                    }
                    throw IllegalStateException("канал завершився")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val message = e.message ?: e.javaClass.simpleName
                    val wait = retryDelaysMs[attempt.coerceAtMost(retryDelaysMs.lastIndex)]
                    attempt++
                    _state.update { it.copy(status = ChannelStatus.RECONNECTING, lastError = message) }
                    addLog("обрив: $message. Повтор через ${wait / 1000} с", isError = true)
                    logcat("канал команд: $message, повтор через $wait мс")
                    delay(wait)
                    _state.update { it.copy(status = ChannelStatus.CONNECTING) }
                }
            }
        } finally {
            if (_state.value.status != ChannelStatus.NOT_CONFIGURED) {
                _state.update { it.copy(status = ChannelStatus.STOPPED) }
            }
        }
    }

    private fun onUpdate(mode: ChannelMode, update: ControlUpdate) {
        when (update) {
            ControlUpdate.Connected -> {
                _state.update {
                    it.copy(
                        status = ChannelStatus.CONNECTED,
                        lastError = null,
                        // SSE і SDK: одне постійне з'єднання = один запит; Polling рахує кожне опитування
                        httpRequests = if (mode != ChannelMode.POLLING) it.httpRequests + 1 else it.httpRequests
                    )
                }
                addLog("підключено (${mode.short})")
            }
            is ControlUpdate.Disconnected -> {
                _state.update { it.copy(status = ChannelStatus.RECONNECTING, lastError = update.reason) }
                addLog("зв'язок втрачено: ${update.reason}", isError = true)
            }
            ControlUpdate.Polled -> _state.update { it.copy(httpRequests = it.httpRequests + 1) }
            is ControlUpdate.Command -> {
                val changed = update.command != _state.value.command
                _state.update {
                    it.copy(
                        command = update.command,
                        lastCommandAtMs = clock(),
                        lastRaw = update.raw,
                        commandsReceived = it.commandsReceived + 1
                    )
                }
                if (changed) addLog("команда: ${update.command.describe()}")
                logcat("команда з хмари: ${update.raw}")
            }
        }
    }

    /** Зворотний зв'язок: записати фактичний стан актуаторів у хмару. */
    override suspend fun report(report: ActuatorReport): Result<Unit> {
        val target = feedback ?: return Result.failure(IllegalStateException("Firebase не налаштовано"))
        return try {
            target.report(report)
            _state.update { it.copy(feedbackSent = it.feedbackSent + 1, lastFeedbackOk = true) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val message = e.message ?: e.javaClass.simpleName
            _state.update { it.copy(lastFeedbackOk = false, lastError = message) }
            addLog("зворотний зв'язок не надіслано: $message", isError = true)
            Result.failure(e)
        }
    }

    override fun addLog(text: String, isError: Boolean) {
        _state.update { it.copy(log = (listOf(ControlLogEntry(clock(), text, isError)) + it.log).take(logSize)) }
    }
}

