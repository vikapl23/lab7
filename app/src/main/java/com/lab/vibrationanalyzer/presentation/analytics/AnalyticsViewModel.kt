package com.lab.vibrationanalyzer.presentation.analytics

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase

import com.lab.vibrationanalyzer.core.logging.AppLog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.engine.ChartDownsampler
import com.lab.vibrationanalyzer.domain.model.ChartPoint
import com.lab.vibrationanalyzer.domain.engine.RecordingMode
import com.lab.vibrationanalyzer.domain.engine.RecordingPolicy
import com.lab.vibrationanalyzer.domain.repository.SensorRecordRepository
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ЛР5. AnalyticsViewModel — посередник між сенсором і базою даних (MVVM).
 *
 * Шлях запису:
 *   SensorEventListener.onSensorChanged (SensorReader, ЛР1) → MonitorViewModel (RMS) →
 *   VibrationRepository.latest → ЦЯ ViewModel → RecordingPolicy («чи суттєва зміна?») →
 *   SensorRecordRepository.save() → withContext(Dispatchers.IO) → SensorRecordDao.insert() → SQLite
 *
 * Шлях читання (динамічний графік):
 *   SQLite → SensorRecordDao.observeLast(50): Flow → SensorRecordRepository → ЦЯ ViewModel →
 *   AnalyticsState.points → AnalyticsScreen → LineChart (Vico)
 *
 * Room сам перезапускає Flow-запит після кожного insert, тому нова точка з'являється
 * на графіку без жодного «оновити» — це і є оновлення в реальному часі.
 *
 * ЛР6: якщо модель TensorFlow Lite бачить «Робочу вібрацію» або «Спробу злому»
 * (AiInsight.highActivity, аналог «Біг»), RecordingPolicy переходить у прискорений режим:
 * пишемо до 20 разів/с замість 5, «пульс» — раз на 1 с замість 5 с.
 *
 * ViewModel створюється в MainActivity (by viewModels()), тому запис іде,
 * поки відкритий додаток, на будь-якій вкладці, а не лише на «Аналітиці».
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val live: VibrationRepository,          // «живі» дані сенсора (пам'ять)
    private val records: SensorRecordRepository,    // історія (Room); ЛР7: впроваджує Hilt
    private val observeThresholds: ObserveThresholdsUseCase,
    private val errorHandler: ErrorHandler
) : ViewModel() {

    private val policy = RecordingPolicy()

    private val _state = MutableStateFlow(AnalyticsState())
    val state: StateFlow<AnalyticsState> = _state.asStateFlow()

    private val _events = Channel<AnalyticsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val range = MutableStateFlow(ChartRange.LAST_N)
    private var writeErrorShown = false

    init {
        // 0. Прибирання: записи, старші за добу, видаляємо (фонова операція, Dispatchers.IO)
        viewModelScope.launch {
            runCatching { records.deleteOlderThan(RETENTION_MS) }
                .onSuccess { if (it > 0) AppLog.d(TAG, "видалено старих записів: $it") }
                .onFailure { AppLog.e(TAG, "помилка очищення БД", it) }
        }

        // ЛР7: лінія порогу на графіку = критичний поріг користувача
        viewModelScope.launch {
            observeThresholds().collect { t -> _state.update { it.copy(threshold = t.criticalRms) } }
        }

        // 1. Сенсор → БД
        viewModelScope.launch {
            live.latest.filterNotNull().collect(::onReading)
        }
        viewModelScope.launch {
            live.actuatorActive.collect { active -> _state.update { it.copy(actuatorActive = active) } }
        }

        // 1б. ЛР6: прогноз моделі → частота запису в БД
        viewModelScope.launch {
            live.aiInsight.collect { insight ->
                val boosted = insight?.highActivity == true
                if (boosted != policy.boosted) {
                    AppLog.d(TAG, "ШІ: ${insight?.headline ?: "вимкнено"} → запис " +
                        if (boosted) "ПРИСКОРЕНО" else "звичайний")
                }
                policy.boosted = boosted
                _state.update {
                    it.copy(
                        aiBoosted = boosted,
                        aiClass = insight?.headline,
                        writeIntervalMs = currentInterval()
                    )
                }
            }
        }

        // 2. БД → графік. flatMapLatest: при зміні діапазону стара підписка на Room скасовується
        viewModelScope.launch {
            combine(range, ticker(MINUTE_MS)) { r, now -> r to now }
                .flatMapLatest { (r, now) -> chartPoints(r, now) }
                .collect { points -> _state.update { it.copy(points = points) } }
        }

        // 3. Зведення для карток під графіком
        viewModelScope.launch {
            records.observeCount().collect { n -> _state.update { it.copy(totalRecords = n) } }
        }
        viewModelScope.launch {
            ticker(MINUTE_MS)
                .flatMapLatest { now -> records.observeStats(now - HOUR_MS) }
                .collect { stats -> _state.update { it.copy(hourStats = stats) } }
        }
        viewModelScope.launch {
            records.observeTriggered(HISTORY_SIZE).collect { list ->
                _state.update { it.copy(triggeredHistory = list.map { r -> r.toPoint() }) }
            }
        }
    }

    // ЄДИНИЙ вхід у ViewModel — всі дії приходять сюди
    fun onAction(action: AnalyticsAction) {
        when (action) {
            is AnalyticsAction.RecordingToggled -> {
                _state.update { it.copy(recordingEnabled = action.enabled) }
                if (action.enabled) policy.reset()   // перший відлік після паузи — одразу в БД
            }
            is AnalyticsAction.ModeChanged -> {
                policy.mode = action.mode
                _state.update { it.copy(mode = action.mode, writeIntervalMs = currentInterval()) }
            }
            is AnalyticsAction.RangeChanged -> {
                range.value = action.range
                _state.update { it.copy(range = action.range) }
            }
            AnalyticsAction.ClearClick -> clear()
        }
    }

    /** Викликається на кожен відлік сенсора (~50 разів/с). У БД потрапляє лише частина. */
    private fun onReading(reading: VibrationReading) {
        _state.update { it.copy(liveValue = reading.rms) }
        if (!_state.value.recordingEnabled) return

        val triggered = live.actuatorActive.value
        if (!policy.shouldRecord(reading.rms, triggered, reading.timestampMs)) return

        // Запис — у корутині: save() перемикається на Dispatchers.IO, UI-потік вільний
        viewModelScope.launch {
            runCatching { records.save(reading.rms, triggered, reading.timestampMs) }
                .onSuccess { id ->
                    writeErrorShown = false
                    AppLog.d(TAG, "insert id=$id value=%.3f triggered=$triggered".format(reading.rms))
                    _state.update {
                        it.copy(savedThisSession = it.savedThisSession + 1, lastSavedAtMs = reading.timestampMs)
                    }
                }
                .onFailure { e ->
                    // Запис іде ~5 разів/с: показувати Snackbar на кожну невдачу не можна —
                    // лише перша помилка серії, решта тільки в Logcat
                    val message = errorHandler.handle(TAG, e, "помилка запису в БД")
                    if (!writeErrorShown) {
                        writeErrorShown = true
                        _events.send(AnalyticsEvent.ShowError(message))
                    }
                }
        }
    }

    /** Інтервал запису, що діє зараз (для підпису на екрані). */
    private fun currentInterval(): Long =
        if (policy.mode == RecordingMode.TIMER) policy.currentTimerIntervalMs else policy.currentMinIntervalMs

    private fun chartPoints(range: ChartRange, now: Long): Flow<List<ChartPoint>> = when (range) {
        ChartRange.LAST_N -> records.observeLast(CHART_POINTS).map { list -> list.map { it.toPoint() } }
        ChartRange.LAST_HOUR -> records.observeSince(now - HOUR_MS).map { list ->
            ChartDownsampler.downsample(list.map { it.toPoint() }, HOUR_CHART_POINTS)
        }
    }

    private fun clear() {
        viewModelScope.launch {
            val deleted = runCatching { records.clear() }.getOrElse {
                _events.send(AnalyticsEvent.ShowError(errorHandler.handle(TAG, it, "помилка очищення БД")))
                return@launch
            }
            policy.reset()
            _state.update { it.copy(savedThisSession = 0, lastSavedAtMs = null) }
            send("Видалено записів: $deleted")
        }
    }

    private fun send(text: String) {
        viewModelScope.launch { _events.send(AnalyticsEvent.ShowMessage(text)) }
    }

    /** Потік «поточний час» раз на [periodMs]: зсуває вікно «остання година». */
    private fun ticker(periodMs: Long): Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(periodMs)
        }
    }

    private fun SensorRecord.toPoint() = ChartPoint(timestamp, sensorValue, actionTriggered)

    companion object {
        /** Скільки останніх записів показує графік (обмеження з методички — не перевантажувати рендеринг). */
        const val CHART_POINTS = 50
        const val HOUR_CHART_POINTS = 60          // година → 60 точок, приблизно точка на хвилину
        const val HISTORY_SIZE = 10               // скільки спрацювань показувати в журналі
        const val MINUTE_MS = 60_000L
        const val HOUR_MS = 60 * MINUTE_MS
        const val RETENTION_MS = 24 * HOUR_MS     // зберігаємо історію за добу
        private const val TAG = "ROOM_DB"
    }
}
