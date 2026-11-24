package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.repository.SettingsStorage
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Пороги в SharedPreferences (через [SettingsStorage]).
 *
 * Robustness: при читанні значення ще раз перевіряються. Якщо у сховищі щось некоректне
 * (пошкоджений файл, стара версія, ручне редагування) — беремо стандартні пороги,
 * а не запускаємо систему з поламаною логікою тривоги.
 */
class ThresholdsRepositoryImpl(private val storage: SettingsStorage) : ThresholdsRepository {

    private val _thresholds = MutableStateFlow(load())
    override val thresholds: StateFlow<AlarmThresholds> = _thresholds.asStateFlow()

    override suspend fun save(thresholds: AlarmThresholds) {
        require(thresholds.isValid()) { "invalid thresholds: $thresholds" }
        storage.putFloat(KEY_WARNING, thresholds.warningRms)
        storage.putFloat(KEY_CRITICAL, thresholds.criticalRms)
        storage.putInt(KEY_HYSTERESIS, thresholds.hysteresisPercent)
        storage.putInt(KEY_CONFIRM, thresholds.confirmDelayMs)
        storage.putInt(KEY_REPEAT, thresholds.alarmRepeatSec)
        _thresholds.value = thresholds
        AppLog.i(TAG, "пороги збережено: $thresholds")
    }

    override suspend fun reset() = save(AlarmThresholds.DEFAULT)

    private fun load(): AlarmThresholds {
        val d = AlarmThresholds.DEFAULT
        val loaded = AlarmThresholds(
            warningRms = storage.getFloat(KEY_WARNING, d.warningRms),
            criticalRms = storage.getFloat(KEY_CRITICAL, d.criticalRms),
            hysteresisPercent = storage.getInt(KEY_HYSTERESIS, d.hysteresisPercent),
            confirmDelayMs = storage.getInt(KEY_CONFIRM, d.confirmDelayMs),
            alarmRepeatSec = storage.getInt(KEY_REPEAT, d.alarmRepeatSec)
        )
        if (loaded.isValid()) return loaded
        AppLog.w(TAG, "у сховищі некоректні пороги $loaded → стандартні")
        return d
    }

    private companion object {
        const val TAG = "THRESHOLDS"
        const val KEY_WARNING = "threshold_warning_rms"
        const val KEY_CRITICAL = "threshold_critical_rms"
        const val KEY_HYSTERESIS = "threshold_hysteresis_pct"
        const val KEY_CONFIRM = "threshold_confirm_ms"
        const val KEY_REPEAT = "threshold_alarm_repeat_s"
    }
}
