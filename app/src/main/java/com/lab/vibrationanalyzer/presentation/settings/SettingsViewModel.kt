package com.lab.vibrationanalyzer.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ObserveThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ResetThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.SaveThresholdsUseCase
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ThresholdInputParser
import com.lab.vibrationanalyzer.domain.usecase.thresholds.ValidateThresholdsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ЛР7. «Мозок» екрана «Налаштування».
 *
 * Захист від некоректного введення — у три шари:
 *  1. під час набору [ThresholdInputParser.sanitizeTyping] не пропускає букви, другий роздільник
 *     і задовгі рядки (вставка з буфера теж фільтрується);
 *  2. [ValidateThresholdsUseCase] перевіряє формат, діапазон і узгодженість полів — помилка
 *     показується під полем, кнопка «Зберегти» неактивна;
 *  3. [SaveThresholdsUseCase] перевіряє ще раз перед записом, а репозиторій — при читанні.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val observeThresholds: ObserveThresholdsUseCase,
    private val validateThresholds: ValidateThresholdsUseCase,
    private val saveThresholds: SaveThresholdsUseCase,
    private val resetThresholds: ResetThresholdsUseCase,
    private val settings: SystemSettings,
    private val errorHandler: ErrorHandler
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Поля, які користувач уже редагував (помилки показуємо лише для них). */
    private val touched = HashSet<ThresholdField>()

    init {
        viewModelScope.launch {
            observeThresholds().collect { saved ->
                _state.update { s ->
                    // Якщо користувач нічого не редагував — підставляємо збережені значення у поля
                    val inputs = if (touched.isEmpty()) SettingsState.defaultInputs(saved) else s.inputs
                    s.copy(saved = saved, inputs = inputs)
                }
            }
        }
        viewModelScope.launch { settings.noiseFilter.collect { v -> _state.update { it.copy(noiseFilter = v) } } }
        viewModelScope.launch { settings.bleAutoProtect.collect { v -> _state.update { it.copy(bleAutoProtect = v) } } }
        viewModelScope.launch { settings.bleAutoConnect.collect { v -> _state.update { it.copy(bleAutoConnect = v) } } }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.InputChanged -> onInput(action.field, action.text)
            SettingsAction.SaveClick -> save()
            SettingsAction.DiscardClick -> {
                touched.clear()
                _state.update { it.copy(inputs = SettingsState.defaultInputs(it.saved), errors = emptyMap()) }
            }
            SettingsAction.ResetDefaultsClick -> reset()
            is SettingsAction.NoiseFilterToggled -> settings.setNoiseFilter(action.enabled)
            is SettingsAction.AutoProtectToggled -> settings.setBleAutoProtect(action.enabled)
            is SettingsAction.AutoConnectToggled -> settings.setBleAutoConnect(action.enabled)
        }
    }

    private fun onInput(field: ThresholdField, text: String) {
        val clean = ThresholdInputParser.sanitizeTyping(field, text)
        touched += field
        _state.update { s ->
            val inputs = s.inputs + (field to clean)
            s.copy(inputs = inputs, errors = visibleErrors(inputs))
        }
    }

    /** Помилки всієї форми, але лише для «торкнутих» полів (щоб не лякати червоним одразу). */
    private fun visibleErrors(inputs: Map<ThresholdField, String>): Map<ThresholdField, String> =
        validateThresholds(inputs).errors.filterKeys { it in touched }

    private fun save() {
        val current = _state.value
        if (current.isSaving) return
        // Перед збереженням показуємо помилки всіх полів, навіть не торкнутих
        val validation = validateThresholds(current.inputs)
        if (!validation.isValid) {
            touched += validation.errors.keys
            _state.update { it.copy(errors = validation.errors) }
            viewModelScope.launch { _events.send(SettingsEvent.ShowError("Виправте виділені поля")) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val saved = saveThresholds(current.inputs)
                touched.clear()
                _state.update {
                    it.copy(saved = saved, inputs = SettingsState.defaultInputs(saved), errors = emptyMap())
                }
                _events.send(SettingsEvent.ShowMessage("Пороги збережено і вже діють"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(SettingsEvent.ShowError(errorHandler.handle(TAG, e, "збереження порогів")))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun reset() {
        viewModelScope.launch {
            try {
                val defaults = resetThresholds()
                touched.clear()
                _state.update {
                    it.copy(saved = defaults, inputs = SettingsState.defaultInputs(defaults), errors = emptyMap())
                }
                _events.send(SettingsEvent.ShowMessage("Відновлено стандартні пороги"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(SettingsEvent.ShowError(errorHandler.handle(TAG, e, "скидання порогів")))
            }
        }
    }

    private companion object {
        const val TAG = "SETTINGS"
    }
}
