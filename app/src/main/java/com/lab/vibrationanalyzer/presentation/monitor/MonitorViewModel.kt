package com.lab.vibrationanalyzer.presentation.monitor

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.engine.MedianNoiseFilter
import com.lab.vibrationanalyzer.domain.engine.NoiseFilter
import com.lab.vibrationanalyzer.domain.engine.PatternSimulator
import com.lab.vibrationanalyzer.domain.engine.VibrationAnalyzer
import com.lab.vibrationanalyzer.domain.engine.WearSimulator
import com.lab.vibrationanalyzer.domain.device.AccelSample
import com.lab.vibrationanalyzer.domain.device.ISensorReader
import com.lab.vibrationanalyzer.domain.repository.CloudRepository
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.model.toReading
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * «Мозок» екрана Монітор: отримує Action, читає сенсор через помічник,
 * аналізує дані і публікує результат у State та в репозиторій.
 * ViewModel переживає поворот екрана, тому ковзне вікно і знос не губляться.
 *
 * ЛР7 (Hilt): усі залежності впроваджує Hilt через @Inject-конструктор,
 * ViewModel сама нічого не створює і не знає про Application.
 * ЛР7 (хибні спрацювання): перед аналізатором стоїть медіанний фільтр шуму [noiseFilter].
 */
@HiltViewModel
class MonitorViewModel @Inject constructor(
    private val sensorReader: ISensorReader,
    private val repository: VibrationRepository,
    private val cloudRepository: CloudRepository,   // ЛР3: лише читаємо статус для індикатора
    private val settings: SystemSettings,
    private val noiseFilter: NoiseFilter,
    private val observeThresholds: ObserveThresholdsUseCase,   // ЛР7: пороги користувача
    private val errorHandler: ErrorHandler
) : ViewModel() {

    private val analyzer = VibrationAnalyzer()
    private val simulator = WearSimulator()
    private val patternSimulator = PatternSimulator()   // ЛР6: демо-патерни для моделі

    private val _state = MutableStateFlow(
        MonitorState(
            sensorAvailable = sensorReader.isAvailable,
            noiseFilterEnabled = settings.noiseFilter.value,
            noiseFilterDescription = noiseFilter.description
        )
    )
    val state: StateFlow<MonitorState> = _state.asStateFlow()

    private val _events = Channel<MonitorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var sensorJob: Job? = null
    private var spikePending = false   // ЛР7: «імпульсна завада» буде додана до наступного відліку

    init {
        // ЛР3: статус хмари → State, щоб на Моніторі був індикатор синхронізації
        viewModelScope.launch {
            cloudRepository.state.collect { sync ->
                _state.update { it.copy(cloudStatus = sync.status, cloudOk = sync.indicatorOk) }
            }
        }
        // ЛР7: пороги з екрана «Налаштування» → аналізатор (стан Норма/Увага/Критична)
        viewModelScope.launch {
            observeThresholds().collect { thresholds ->
                analyzer.applyThresholds(thresholds)
                _state.update { it.copy(thresholds = thresholds) }
            }
        }
        // ЛР7: перемикач фільтра шуму (на Моніторі або на Dashboard) → State; історію фільтра скидаємо
        viewModelScope.launch {
            settings.noiseFilter.collect { enabled ->
                noiseFilter.reset()
                _state.update { it.copy(noiseFilterEnabled = enabled) }
            }
        }
    }

    // ЄДИНИЙ вхід у ViewModel — всі дії приходять сюди
    fun onAction(action: MonitorAction) {
        when (action) {
            MonitorAction.Start -> startSensor()
            MonitorAction.Stop -> stopSensor()
            is MonitorAction.SimulationToggled ->
                _state.update { it.copy(simulationEnabled = action.enabled) }
            is MonitorAction.WearLevelChanged ->
                _state.update { it.copy(simulatedWear = action.level.coerceIn(0f, 1f)) }
            MonitorAction.ResetWearClick -> resetWear()
            is MonitorAction.DemoPatternChanged -> {
                patternSimulator.reset()
                _state.update { it.copy(demoPattern = action.pattern) }
            }
            is MonitorAction.NoiseFilterToggled -> settings.setNoiseFilter(action.enabled)
            MonitorAction.InjectSpikeClick -> {
                spikePending = true
                _state.update { it.copy(spikesInjected = it.spikesInjected + 1) }
            }
        }
    }

    private fun startSensor() {
        if (sensorJob != null || !sensorReader.isAvailable) return
        _state.update { it.copy(isRunning = true) }
        sensorJob = viewModelScope.launch {
            try {
                sensorReader.readings().collect(::onSample)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Технічна помилка сенсора: користувач бачить «Something went wrong», Logcat — stacktrace
                _state.update { it.copy(isRunning = false) }
                sensorJob = null
                _events.send(MonitorEvent.ShowError(errorHandler.handle(TAG, e, "помилка читання акселерометра")))
            }
        }
    }

    private fun stopSensor() {
        sensorJob?.cancel()   // скасування Flow → unregisterListener()
        sensorJob = null
        _state.update { it.copy(isRunning = false) }
    }

    private fun onSample(sample: AccelSample) {
        val current = _state.value
        val offset = if (current.simulationEnabled) {
            simulator.offset(current.simulatedWear, sample.timestampNs)
        } else {
            floatArrayOf(0f, 0f, 0f)
        }
        // ЛР6: демонстраційний патерн (дотик / робоча вібрація / злом) поверх реального сенсора
        val pattern = patternSimulator.offset(current.demoPattern, sample.timestampNs)
        // ЛР7: «імпульсна завада» — один відлік з викидом +25 м/с² по осі X (як удар по столу)
        val spike = if (spikePending) SPIKE_AMPLITUDE else 0f
        spikePending = false
        val rawX = sample.x + offset[0] + pattern[0] + spike
        val rawY = sample.y + offset[1] + pattern[1]
        val rawZ = sample.z + offset[2] + pattern[2]

        // ЛР7: фільтр шуму перед аналізатором — одиночний викид не потрапить у RMS
        val filtered = if (current.noiseFilterEnabled) noiseFilter.filter(rawX, rawY, rawZ)
        else floatArrayOf(rawX, rawY, rawZ)
        val snapshot = analyzer.process(filtered[0], filtered[1], filtered[2], sample.timestampNs)
        _state.update { it.copy(snapshot = snapshot, rawX = rawX, rawY = rawY, rawZ = rawZ) }
        // дані для смарт-хаба (ЛР2), керування (ЛР4), БД (ЛР5), моделі ШІ (ЛР6) і правил (ЛР7).
        // У x/y/z ідуть СИРІ значення (модель ШІ навчена на них), у fx/fy/fz — відфільтровані.
        repository.publish(
            snapshot.toReading(
                sensorTimeMs = sample.timestampNs / 1_000_000,
                rawX = rawX, rawY = rawY, rawZ = rawZ
            )
        )
    }

    private fun resetWear() {
        analyzer.resetWear()
        _state.update { s -> s.copy(snapshot = s.snapshot?.copy(wearPercent = 0f)) }
        viewModelScope.launch { _events.send(MonitorEvent.ShowMessage("Знос скинуто")) }
    }

    private companion object {
        /** Амплітуда штучного викиду, м/с². Один такий відлік без фільтра дає RMS ≈ 25/√50 ≈ 3.5. */
        const val SPIKE_AMPLITUDE = 25f
        const val TAG = "MONITOR"
    }
}
