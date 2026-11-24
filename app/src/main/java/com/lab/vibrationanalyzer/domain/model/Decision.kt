package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Усе, на основі чого DecisionEngine приймає рішення. */
data class DecisionInput(
    val rms: Float,
    val nowMs: Long,
    val autoEnabled: Boolean = true,
    val manualTorch: ManualMode = ManualMode.AUTO,
    val manualAlarm: ManualMode = ManualMode.AUTO,
    val cloudTorch: Boolean = false,   // control/led_status у Firebase
    val cloudAlarm: Boolean = false,   // control/alarm у Firebase
    val aiAnomaly: Boolean = false,    // ЛР6: модель стабільно бачить «Спробу злому»
    val ruleTorch: Boolean = false,    // ЛР7: активне правило з дією «прожектор»
    val ruleAlarm: Boolean = false     // ЛР7: активне правило з дією «вібрація»
)

/** Рішення: бажаний стан актуаторів і разові дії (вібрувати зараз / зупинити вібрацію). */
data class Decision(
    val thresholdExceeded: Boolean,
    val aiAnomaly: Boolean = false,
    val torchOn: Boolean,
    val torchSource: CommandSource?,
    val alarmActive: Boolean,
    val alarmSource: CommandSource?,
    val vibrateNow: Boolean,
    val stopVibration: Boolean,
    val reason: String
)
