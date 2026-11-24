package com.lab.vibrationanalyzer.presentation.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.core.error.ErrorHandler
import com.lab.vibrationanalyzer.domain.engine.RuleValidator
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.domain.usecase.rules.DeleteRuleUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.ObserveRulesUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.RestoreDefaultRulesUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.RuleDraft
import com.lab.vibrationanalyzer.domain.usecase.rules.SaveRuleUseCase
import com.lab.vibrationanalyzer.domain.usecase.rules.SetRuleEnabledUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ЛР7. «Мозок» екрана «Правила»: список правил з БД, форма створення/редагування,
 * поточні значення показників (щоб користувач бачив, який поріг ставити).
 *
 * Правило зберігається в Room → Flow observeRules() оновлюється → оркестратор одразу
 * перевіряє нове правило на наступному відліку сенсора. Перезапуск додатка не потрібен.
 */
@HiltViewModel
class RulesViewModel @Inject constructor(
    private val observeRules: ObserveRulesUseCase,
    private val saveRule: SaveRuleUseCase,
    private val deleteRule: DeleteRuleUseCase,
    private val setRuleEnabled: SetRuleEnabledUseCase,
    private val restoreDefaultRules: RestoreDefaultRulesUseCase,
    private val live: VibrationRepository,
    private val orchestrator: SmartSystemOrchestrator,
    private val errorHandler: ErrorHandler
) : ViewModel() {

    private val _state = MutableStateFlow(RulesState())
    val state: StateFlow<RulesState> = _state.asStateFlow()

    private val _events = Channel<RulesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            observeRules().collect { list -> _state.update { it.copy(rules = list) } }
        }
        viewModelScope.launch {
            orchestrator.state.collect { o ->
                _state.update { it.copy(activeRuleIds = o.activeRuleIds, firedCount = o.firedCount, lastFired = o.lastFired) }
            }
        }
        // Поточні значення — 4 рази на секунду (частіше людина не прочитає, а екран не перемальовується зайве)
        // Поточні значення показників: не частіше ніж раз на LIVE_PERIOD_MS (сенсор дає ~50 відліків/с).
        // conflate + delay після оновлення: коли сенсор мовчить, ViewModel нічого не робить (без опитування).
        viewModelScope.launch {
            live.latest.filterNotNull().conflate().collect { r ->
                refreshLiveValues(r)
                delay(LIVE_PERIOD_MS)
            }
        }
    }

    fun onAction(action: RulesAction) {
        when (action) {
            is RulesAction.NameChanged -> form { copy(name = action.value.take(RuleValidator.MAX_NAME)) }
            is RulesAction.MetricChanged -> form { copy(metric = action.value) }
            is RulesAction.OperatorChanged -> form { copy(operator = action.value) }
            is RulesAction.ThresholdChanged -> form { copy(threshold = sanitizeNumber(action.value)) }
            is RulesAction.ActionChanged -> form { copy(action = action.value) }
            is RulesAction.HoldChanged -> form { copy(holdMs = action.value.filter(Char::isDigit).take(MAX_TIME_DIGITS)) }
            is RulesAction.CooldownChanged -> form { copy(cooldownMs = action.value.filter(Char::isDigit).take(MAX_TIME_DIGITS)) }
            RulesAction.SaveClick -> save()
            RulesAction.CancelEditClick -> _state.update { it.copy(form = RuleForm(), formError = null) }
            is RulesAction.EditClick -> _state.update { it.copy(form = action.rule.toForm(), formError = null) }
            is RulesAction.DeleteClick -> launchSafely("видалення правила") {
                deleteRule(action.rule)
                send("Правило «${action.rule.name}» видалено")
            }
            is RulesAction.EnabledToggled -> launchSafely("перемикання правила") {
                setRuleEnabled(action.rule.id, action.enabled)
            }
            RulesAction.RestoreDefaultsClick -> launchSafely("відновлення стандартних правил") {
                restoreDefaultRules()
                send("Відновлено стандартні правила")
            }
        }
    }

    private fun form(change: RuleForm.() -> RuleForm) {
        _state.update { it.copy(form = it.form.change(), formError = null) }
    }

    private fun save() {
        val f = _state.value.form
        val draft = RuleDraft(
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
        viewModelScope.launch {
            try {
                val rule = saveRule(draft)
                _state.update { it.copy(form = RuleForm(), formError = null) }
                send("${if (f.editingId == 0L) "Додано" else "Змінено"} правило «${rule.name}»")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // ValidationException → текст під формою; помилка БД → «Something went wrong»
                val message = errorHandler.handle(TAG, e, "збереження правила")
                _state.update { it.copy(formError = message) }
                _events.send(RulesEvent.ShowError(message))
            }
        }
    }

    /** Запуск дії з обробкою помилок: технічна помилка → «Something went wrong» + stacktrace у Logcat. */
    private fun launchSafely(what: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(RulesEvent.ShowError(errorHandler.handle(TAG, e, what)))
            }
        }
    }

    /** Фільтр під час введення порогу: цифри, один роздільник, мінус лише на початку, ≤ 10 символів. */
    private fun sanitizeNumber(raw: String): String {
        val sb = StringBuilder()
        var separator = false
        raw.forEachIndexed { i, ch ->
            when {
                ch.isDigit() -> sb.append(ch)
                ch == '-' && i == 0 -> sb.append(ch)
                (ch == '.' || ch == ',') && !separator -> {
                    separator = true
                    sb.append(ch)
                }
            }
        }
        return sb.toString().take(MAX_NUMBER_LENGTH)
    }

    private fun refreshLiveValues(r: VibrationReading) {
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
        const val MAX_TIME_DIGITS = 9
        const val MAX_NUMBER_LENGTH = 10
        const val TAG = "RULES"
    }
}
