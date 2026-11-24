package com.lab.vibrationanalyzer.presentation.analytics

import com.lab.vibrationanalyzer.domain.engine.RecordingMode
import com.lab.vibrationanalyzer.domain.model.ChartPoint
import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Що показує графік. */
enum class ChartRange(val title: String) {
    LAST_N("Останні ${AnalyticsViewModel.CHART_POINTS}"),   // кожен запис окремою точкою, у реальному часі
    LAST_HOUR("Остання година")                          // уся година, стиснута до 60 точок
}

// State — усе, що видно на екрані «Аналітика» (ЛР5). Тільки val, значення за замовчуванням.
data class AnalyticsState(
    // Запис у БД
    val recordingEnabled: Boolean = true,
    val mode: RecordingMode = RecordingMode.ON_CHANGE,
    val liveValue: Float? = null,          // останнє значення з сенсора (ще не обов'язково в БД)
    val actuatorActive: Boolean = false,   // стан актуаторів ЛР4 → поле actionTriggered
    val savedThisSession: Int = 0,
    val lastSavedAtMs: Long? = null,
    // Дані з БД
    val range: ChartRange = ChartRange.LAST_N,
    val points: List<ChartPoint> = emptyList(),
    val totalRecords: Int = 0,
    val hourStats: RecordStats = RecordStats.EMPTY,
    val triggeredHistory: List<ChartPoint> = emptyList(),
    // ЛР6: модель ШІ прискорила запис (робоча вібрація / злом)
    val aiBoosted: Boolean = false,
    val aiClass: String? = null,
    val writeIntervalMs: Long = 200L,     // поточний мінімальний інтервал запису
    // Лінія порогу на графіку — критичний поріг (ЛР7: з налаштувань користувача)
    val threshold: Float = VibrationState.CRITICAL_THRESHOLD
)

// Action — дії користувача на екрані «Аналітика».
sealed interface AnalyticsAction {
    data class RecordingToggled(val enabled: Boolean) : AnalyticsAction
    data class ModeChanged(val mode: RecordingMode) : AnalyticsAction
    data class RangeChanged(val range: ChartRange) : AnalyticsAction
    data object ClearClick : AnalyticsAction
}

// Event — разові повідомлення.
sealed interface AnalyticsEvent {
    data class ShowMessage(val text: String) : AnalyticsEvent
    data class ShowError(val text: String) : AnalyticsEvent
}
