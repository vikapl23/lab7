package com.lab.vibrationanalyzer.presentation.control

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds

import com.lab.vibrationanalyzer.domain.model.Decision
import com.lab.vibrationanalyzer.domain.model.ManualMode
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.model.RemoteControlState

// State — усе, що видно на екрані «Керування» (ЛР4). Тільки val, значення за замовчуванням.
data class ControlState(
    // Дані сенсора з ЛР1
    val rms: Float = 0f,
    val vibrationState: VibrationState? = null,
    // DecisionEngine
    val autoEnabled: Boolean = true,          // перемикач на екрані
    val threshold: Float = VibrationState.CRITICAL_THRESHOLD,
    val releaseThreshold: Float = VibrationState.CRITICAL_THRESHOLD * 0.8f,
    val thresholdFromCloud: Boolean = false,  // поріг задано в Firebase (control/threshold)
    val hysteresisPercent: Int = AlarmThresholds.DEFAULT_HYSTERESIS_PERCENT,   // ЛР7: з «Налаштувань»
    val alarmRepeatSec: Int = AlarmThresholds.DEFAULT_ALARM_REPEAT_SEC,
    val decision: Decision? = null,
    // ЛР6: прогноз моделі TFLite (клас + чи це аномалія)
    val aiClass: String? = null,
    val aiAnomaly: Boolean = false,
    // ЛР7: smart-правила користувача
    val ruleAlarm: Boolean = false,
    val ruleTorch: Boolean = false,
    val activeRules: List<String> = emptyList(),
    // Manual Control
    val manualTorch: ManualMode = ManualMode.AUTO,
    val manualAlarm: ManualMode = ManualMode.AUTO,
    // Актуатори (зворотний зв'язок від апаратури)
    val torchOn: Boolean = false,
    val hasFlash: Boolean = false,
    val hasVibrator: Boolean = false,
    val vibrationCount: Int = 0,
    // Cloud-to-Device
    val channelEnabled: Boolean = true,
    val availableModes: List<ChannelMode> = emptyList(),   // SDK — лише з google-services.json
    val remote: RemoteControlState = RemoteControlState()
)

// Action — дії користувача на екрані «Керування».
sealed interface ControlAction {
    data class AutoToggled(val enabled: Boolean) : ControlAction
    data class ManualTorchChanged(val mode: ManualMode) : ControlAction
    data class ManualAlarmChanged(val mode: ManualMode) : ControlAction
    data object TestVibrationClick : ControlAction
    data class ChannelToggled(val enabled: Boolean) : ControlAction
    data class ChannelModeChanged(val mode: ChannelMode) : ControlAction
}

// Event — разові повідомлення. Показуються як Snackbar на будь-якій вкладці.
sealed interface ControlEvent {
    data class ShowMessage(val text: String) : ControlEvent
    data class ShowError(val text: String) : ControlEvent
}
