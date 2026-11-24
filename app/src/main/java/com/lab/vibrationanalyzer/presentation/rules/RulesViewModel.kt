package com.lab.vibrationanalyzer.presentation.rules

import com.lab.vibrationanalyzer.domain.engine.RuleValidator
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.data.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.data.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ЛР7. «Мозок» екрана «Правила»: список правил з БД, форма створення/редагування,
 * поточні значення показників (щоб користувач бачив, який поріг ставити).
 *
 * Правило зберігається в Room → Flow observeRules() оновлюється → оркестратор одразу
 * перевіряє нове правило на наступному відліку сенсора. Перезапуск додатка не потрібен.
 */
class RulesViewModel(
    private val repository: SmartRuleRepository,
    private val live: VibrationRepository,
    private val orchestrator: SmartSystemOrchestrator
) : ViewModel() {

    private val _state = MutableStateFlow(RulesState())
    val state: StateFlow<RulesState> = _state.asStateFlow()

    private val _events = Channel<RulesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observeRules().collect { list -> _state.update { it.copy(rules = list) } }
        }
        viewModelScope.launch {
            orchestrator.state.collect { o ->
                _state.update { it.copy(activeRuleIds = o.activeRuleIds, firedCount = o.firedCount, lastFired = o.lastFired) }
            }
        }
        // Поточні значення — 4 рази на секунду (частіше людина не прочитає, а екран не перемальовується зайве)
        viewModelScope.launch {
            while (isActive) {
                refreshLiveValues()
                delay(LIVE_PERIOD_MS)
            }
        }
    }

    fun onAction(action: RulesAction) {
        when (action) {
            is RulesAction.NameChanged -> form { copy(name = action.value) }
            is RulesAction.MetricChanged -> form { copy(metric = action.value) }
            is RulesAction.OperatorChanged -> form { copy(operator = action.value) }
            is RulesAction.ThresholdChanged -> form { copy(threshold = action.value) }
            is RulesAction.ActionChanged -> form { copy(action = action.value) }
            is RulesAction.HoldChanged -> form { copy(holdMs = action.value.filter(Char::isDigit)) }
            is RulesAction.CooldownChanged -> form { copy(cooldownMs = action.value.filter(Char::isDigit)) }
            RulesAction.SaveClick -> save()
            RulesAction.CancelEditClick -> _state.update { it.copy(form = RuleForm(), formError = null) }
            is RulesAction.EditClick -> _state.update { it.copy(form = action.rule.toForm(), formError = null) }
            is RulesAction.DeleteClick -> viewModelScope.launch {
                runCatching { repository.delete(action.rule.id) }
                    .onSuccess {
                        orchestrator.logEvent(EventType.SYSTEM, "Видалено правило «${action.rule.name}»")
                        send("Правило «${action.rule.name}» видалено")
                    }
                    .onFailure { send("Не вдалося видалити: ${it.message}") }
            }
            is RulesAction.EnabledToggled -> viewModelScope.launch {
                runCatching { repository.setEnabled(action.rule.id, action.enabled) }
                    .onFailure { send("Не вдалося змінити правило: ${it.message}") }
            }
            RulesAction.RestoreDefaultsClick -> viewModelScope.launch {
                runCatching { repository.restoreDefaults() }
                    .onSuccess { send("Відновлено стандартні правила") }
                    .onFailure { send("Помилка: ${it.message}") }
            }
        }
    }

    private fun form(change: RuleForm.() -> RuleForm) {
        _state.update { it.copy(form = it.form.change(), formError = null) }
    }

    private fun save() {
        val f = _state.value.form
        val result = RuleValidator.validate(
            id = f.editingId,
            name = f.name,
            metric = f.metric,
            operator = f.operator,
            thresholdText = f.threshold,
            action = f.action,
            holdText = f.holdMs,
            cooldownText = f.cooldownMs,
            enabled = f.enabled,
            createdAt = f.createdAt
        )
        val rule = result.getOrElse {
            _state.update { s -> s.copy(formError = it.message) }
            return
        }
        viewModelScope.launch {
            runCatching { repository.save(rule) }
                .onSuccess {
                    val verb = if (rule.id == 0L) "Додано" else "Змінено"
                    orchestrator.logEvent(EventType.SYSTEM, "$verb правило: ${rule.description}")
                    _state.update { it.copy(form = RuleForm(), formError = null) }
                    send("$verb правило «${rule.name}»")
                }
                .onFailure { e -> _state.update { it.copy(formError = "Не вдалося зберегти: ${e.message}") } }
        }
    }

    private fun refreshLiveValues() {
        val r = live.latest.value ?: return
        val insight = live.aiInsight.value
        val sample = RuleSample(
            timestampMs = r.timestampMs, x = r.fx, y = r.fy, z = r.fz, magnitude = r.magnitude,
            rms = r.rms, peak = r.peak, wearPercent = r.wearPercent,
            aiTamperPercent = insight?.probabilities?.get(VibrationClass.TAMPER)?.times(100f),
            aiMachinePercent = insight?.probabilities?.get(VibrationClass.MACHINE)?.times(100f)
        )
        _state.update { s -> s.copy(liveValues = RuleMetric.entries.associateWith { it.valueOf(sample) }) }
    }

    private fun SmartRule.toForm() = RuleForm(
        editingId = id,
        name = name,
        metric = metric,
        operator = operator,
        threshold = SmartRule.formatThreshold(threshold),
        action = action,
        holdMs = holdMs.toString(),
        cooldownMs = cooldownMs.toString(),
        enabled = enabled,
        createdAt = createdAt
    )

    private fun send(text: String) {
        viewModelScope.launch { _events.send(RulesEvent.ShowMessage(text)) }
    }

    private companion object {
        const val LIVE_PERIOD_MS = 250L
    }
}
