package com.lab.vibrationanalyzer.presentation.ai

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.domain.device.VibrationClassifierFactory

import com.lab.vibrationanalyzer.domain.device.IVibrationClassifier
import com.lab.vibrationanalyzer.domain.engine.ai.AiPipeline
import com.lab.vibrationanalyzer.domain.engine.ai.InsightSmoother
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.ModelSpec
import com.lab.vibrationanalyzer.domain.model.VibrationClass

import android.os.SystemClock
import com.lab.vibrationanalyzer.core.logging.AppLog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ЛР6. «Мозок» блоку AI Insights: сирі дані сенсора → вікно → модель TFLite → прогноз.
 *
 * Шлях даних:
 *   SensorReader (ЛР1) → MonitorViewModel → VibrationRepository.samples (кожен відлік) →
 *   ЦЯ ViewModel → AiPipeline (фільтр гравітації, кадри 50 мс, кільцевий буфер 20 кадрів) →
 *   withContext(Dispatchers.Default) { ActivityClassifier.predict() } → InsightSmoother →
 *   VibrationRepository.aiInsight → ControlViewModel (актуатор, ЛР4) і SensorViewModel (запис у БД, ЛР5)
 *
 * Inference — CPU-інтенсивна задача, тому вона йде в пулі потоків Dispatchers.Default.
 * UI-потік лише кладе відлік у буфер (мікросекунди) і малює результат.
 *
 * ЛР7 (Hilt): модель створює фабрика [VibrationClassifierFactory] з DeviceModule.
 * Якщо файл моделі пошкоджений, фабрика кидає виняток — ViewModel його ловить, і система
 * працює далі лише на порогових правилах (graceful degradation), а не падає.
 */
@HiltViewModel
class AiViewModel @Inject constructor(
    private val repository: VibrationRepository,
    classifierFactory: VibrationClassifierFactory
) : ViewModel() {

    private val pipeline = AiPipeline()
    private val smoother = InsightSmoother()

    private val classifier: IVibrationClassifier? = runCatching { classifierFactory.create() }
        .onFailure { AppLog.e(TAG, "не вдалося завантажити модель", it) }
        .getOrNull()

    private val _state = MutableStateFlow(
        AiState(
            modelLoaded = classifier != null,
            modelDescription = classifier?.description.orEmpty(),
            error = if (classifier == null) "${ErrorMapper.GENERIC_MESSAGE}: ШІ-аналіз тимчасово недоступний" else null,
            windowFrames = pipeline.windowFrames
        )
    )
    val state: StateFlow<AiState> = _state.asStateFlow()

    private var busy = false               // поки модель рахує, нові вікна пропускаємо
    private var totalInferenceMs = 0.0
    private var lastLoggedClass: VibrationClass? = null

    init {
        if (classifier != null) {
            AppLog.d(TAG, "модель завантажено: ${classifier.description}")
            viewModelScope.launch {
                repository.samples.collect(::onSample)
            }
        }
    }

    fun onAction(action: AiAction) {
        when (action) {
            is AiAction.EnabledToggled -> {
                _state.update { it.copy(enabled = action.enabled, insight = null, bufferedFrames = 0) }
                pipeline.reset()
                smoother.reset()
                repository.publishAiInsight(null)   // вимкнули ШІ → актуатор і запис повертаються до звичайних правил
            }
        }
    }

    /** Викликається на КОЖЕН відлік (~50/с) у головному потоці — тут лише дешеві операції. */
    private fun onSample(reading: VibrationReading) {
        if (!_state.value.enabled) return
        val classifier = classifier ?: return
        val window = pipeline.push(reading.x, reading.y, reading.z, reading.sensorTimeMs)
        if (window == null) {
            if (_state.value.bufferedFrames != pipeline.bufferedFrames) {
                _state.update { it.copy(bufferedFrames = pipeline.bufferedFrames) }
            }
            return
        }
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                // Inference у фоновому потоці (пул Dispatchers.Default = кількість ядер CPU)
                val (probabilities, ms, thread) = withContext(Dispatchers.Default) {
                    val start = System.nanoTime()
                    val p = classifier.predict(window)
                    Triple(p, (System.nanoTime() - start) / 1_000_000f, Thread.currentThread().name)
                }
                if (!_state.value.enabled) return@launch
                val insight = smoother.update(probabilities, ms, System.currentTimeMillis())
                totalInferenceMs += ms
                _state.update {
                    it.copy(
                        insight = insight,
                        bufferedFrames = pipeline.bufferedFrames,
                        avgInferenceMs = (totalInferenceMs / insight.count).toFloat(),
                        thread = thread
                    )
                }
                repository.publishAiInsight(insight)
                logIfChanged(insight)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Технічна помилка: у Logcat — повний stacktrace, на екрані — «Something went wrong»
                AppLog.e(TAG, "помилка inference", e)
                _state.update { it.copy(error = ErrorMapper.userMessage(e)) }
            } finally {
                busy = false
            }
        }
    }

    private fun logIfChanged(insight: AiInsight) {
        if (insight.top == lastLoggedClass) return
        lastLoggedClass = insight.top
        AppLog.d(
            TAG,
            "Current Activity: ${insight.headline} · " +
                insight.probabilities.entries.joinToString { "${it.key.label}=%.2f".format(it.value) } +
                " · anomaly=${insight.anomaly} highActivity=${insight.highActivity}" +
                " · %.2f мс".format(insight.inferenceMs)
        )
    }

    override fun onCleared() {
        classifier?.close()   // звільняємо нативну пам'ять інтерпретатора
        super.onCleared()
    }

    private companion object {
        const val TAG = "AI_INSIGHT"
    }
}
