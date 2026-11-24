package com.lab.vibrationanalyzer.presentation.monitor

import com.lab.vibrationanalyzer.domain.model.AlarmThresholds

import com.lab.vibrationanalyzer.domain.engine.DemoPattern
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.domain.model.SyncStatus

// State — усе, що видно на екрані «Монітор». Тільки val, значення за замовчуванням.
data class MonitorState(
    val sensorAvailable: Boolean = true,
    val isRunning: Boolean = false,
    val snapshot: VibrationSnapshot? = null,
    val simulationEnabled: Boolean = false,
    val simulatedWear: Float = 0.3f,  // рівень імітованого зносу 0..1
    // ЛР3: індикатор «Хмарна синхронізація» (зелений/червоний)
    val cloudStatus: SyncStatus = SyncStatus.IDLE,
    val cloudOk: Boolean? = null,
    // ЛР6: демонстраційний патерн для перевірки моделі в емуляторі
    val demoPattern: DemoPattern = DemoPattern.NONE,
    // ЛР7: фільтр шуму і сирі значення (до фільтра) для порівняння
    val noiseFilterEnabled: Boolean = true,
    val noiseFilterDescription: String = "",
    val rawX: Float = 0f,
    val rawY: Float = 0f,
    val rawZ: Float = 0f,
    val spikesInjected: Int = 0,
    // ЛР7: пороги користувача — для шкали RMS і підписів
    val thresholds: AlarmThresholds = AlarmThresholds.DEFAULT
)

// Action — усі дії користувача (і життєвого циклу) на цьому екрані.
sealed interface MonitorAction {
    data object Start : MonitorAction                       // onResume
    data object Stop : MonitorAction                        // onPause
    data class SimulationToggled(val enabled: Boolean) : MonitorAction
    data class WearLevelChanged(val level: Float) : MonitorAction
    data object ResetWearClick : MonitorAction
    data class DemoPatternChanged(val pattern: DemoPattern) : MonitorAction   // ЛР6
    data class NoiseFilterToggled(val enabled: Boolean) : MonitorAction       // ЛР7
    data object InjectSpikeClick : MonitorAction                              // ЛР7: імпульсна завада
}

// Event — разові повідомлення від ViewModel до екрана.
sealed interface MonitorEvent {
    data class ShowMessage(val text: String) : MonitorEvent
    data class ShowError(val text: String) : MonitorEvent
}
