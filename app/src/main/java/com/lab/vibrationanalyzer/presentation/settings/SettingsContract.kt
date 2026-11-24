package com.lab.vibrationanalyzer.presentation.settings

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.ThresholdField

// ЛР7. State екрана «Налаштування»: пороги тривоги (текстові поля) і перемикачі системи.
data class SettingsState(
    /** Текст у полях — саме те, що ввів користувач (ще не перевірене). */
    val inputs: Map<ThresholdField, String> = defaultInputs(AlarmThresholds.DEFAULT),
    /** Помилки під полями. Показуються лише для полів, які користувач уже змінював. */
    val errors: Map<ThresholdField, String> = emptyMap(),
    /** Пороги, що діють зараз (збережені). */
    val saved: AlarmThresholds = AlarmThresholds.DEFAULT,
    val isSaving: Boolean = false,
    val noiseFilter: Boolean = true,
    val bleAutoProtect: Boolean = true,
    val bleAutoConnect: Boolean = true
) {
    /** Чи відрізняється форма від збережених значень. */
    val isDirty: Boolean
        get() = ThresholdField.entries.any { inputs[it].orEmpty().trim() != saved.valueOf(it) }

    /** Кнопка «Зберегти» активна, лише коли є зміни і немає помилок. */
    val canSave: Boolean get() = isDirty && errors.isEmpty() && !isSaving

    val isDefault: Boolean get() = saved == AlarmThresholds.DEFAULT

    companion object {
        fun defaultInputs(t: AlarmThresholds): Map<ThresholdField, String> =
            ThresholdField.entries.associateWith { t.valueOf(it) }
    }
}

sealed interface SettingsAction {
    data class InputChanged(val field: ThresholdField, val text: String) : SettingsAction
    data object SaveClick : SettingsAction
    data object DiscardClick : SettingsAction
    data object ResetDefaultsClick : SettingsAction
    data class NoiseFilterToggled(val enabled: Boolean) : SettingsAction
    data class AutoProtectToggled(val enabled: Boolean) : SettingsAction
    data class AutoConnectToggled(val enabled: Boolean) : SettingsAction
}

sealed interface SettingsEvent {
    data class ShowMessage(val text: String) : SettingsEvent
    data class ShowError(val text: String) : SettingsEvent
}
