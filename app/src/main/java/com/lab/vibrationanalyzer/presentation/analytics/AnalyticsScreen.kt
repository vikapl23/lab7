package com.lab.vibrationanalyzer.presentation.analytics

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.analytics.components.ChartCard
import com.lab.vibrationanalyzer.presentation.analytics.components.HourStatsCard
import com.lab.vibrationanalyzer.presentation.analytics.components.RecordingCard
import com.lab.vibrationanalyzer.presentation.analytics.components.TriggeredHistoryCard
import com.lab.vibrationanalyzer.presentation.analytics.preview.AnalyticsPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** ЛР5. Екран «Аналітика»: графік з БД, статистика, журнал спрацювань. */
@Composable
fun AnalyticsScreen(vm: AnalyticsViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is AnalyticsEvent.ShowMessage -> snackbar.showInfo(event.text)
                is AnalyticsEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }
    AnalyticsContent(state = state, onAction = vm::onAction, modifier = modifier)
}

// Чиста функція: State на вході, Action на виході. Жодної роботи з БД — лише малювання.
@Composable
fun AnalyticsContent(state: AnalyticsState, onAction: (AnalyticsAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader("Аналітика", subtitle = "Історія з локальної БД Room — працює без інтернету")
        ChartCard(state, onAction)
        RecordingCard(state, onAction)
        HourStatsCard(state.hourStats)
        TriggeredHistoryCard(state.triggeredHistory)
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun AnalyticsContentPreview() {
    VibrationAnalyzerTheme { AnalyticsContent(AnalyticsPreviewData.state.copy(points = emptyList()), onAction = {}) }
}
