package com.lab.vibrationanalyzer.presentation.settings.preview

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.presentation.settings.SettingsState

/** Тестові стани для @Preview екрана «Налаштування». */
internal object SettingsPreviewData {
    val saved = AlarmThresholds(warningRms = 0.4f, criticalRms = 1.8f)

    val clean = SettingsState(inputs = SettingsState.defaultInputs(saved), saved = saved)

    val withErrors = clean.copy(
        inputs = clean.inputs + mapOf(ThresholdField.WARNING_RMS to "2", ThresholdField.CRITICAL_RMS to "1.5", ThresholdField.HYSTERESIS to ""),
        errors = mapOf(
            ThresholdField.CRITICAL_RMS to "Критичний поріг має бути більшим за поріг «Увага» щонайменше на 0.1",
            ThresholdField.HYSTERESIS to "Введіть число"
        )
    )

    val dirty = clean.copy(inputs = clean.inputs + (ThresholdField.CRITICAL_RMS to "2.2"))
}
