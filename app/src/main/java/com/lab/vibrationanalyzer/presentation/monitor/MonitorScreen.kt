package com.lab.vibrationanalyzer.presentation.monitor

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.ai.AiAction
import com.lab.vibrationanalyzer.presentation.ai.AiState
import com.lab.vibrationanalyzer.presentation.ai.AiViewModel
import com.lab.vibrationanalyzer.presentation.ai.components.AiInsightsCard
import com.lab.vibrationanalyzer.presentation.ai.preview.AiPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.CloudSyncBadge
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.monitor.components.AxesCard
import com.lab.vibrationanalyzer.presentation.monitor.components.GaugesCard
import com.lab.vibrationanalyzer.presentation.monitor.components.HistoryChartCard
import com.lab.vibrationanalyzer.presentation.monitor.components.NoiseFilterCard
import com.lab.vibrationanalyzer.presentation.monitor.components.SimulationCard
import com.lab.vibrationanalyzer.presentation.monitor.components.VibrationStateCard
import com.lab.vibrationanalyzer.presentation.monitor.components.WearCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

@Composable
fun MonitorScreen(
    vm: MonitorViewModel,
    aiVm: AiViewModel,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val aiState by aiVm.state.collectAsStateWithLifecycle()   // ЛР6: AI Insights

    // Разові Event → спливаюче повідомлення
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is MonitorEvent.ShowMessage -> snackbar.showInfo(event.text)
                is MonitorEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }

    MonitorContent(state, aiState, vm::onAction, aiVm::onAction, modifier)
}

// Чиста функція: State на вході, Action на виході. Жодної логіки — лише малювання.
@Composable
fun MonitorContent(
    state: MonitorState,
    aiState: AiState,
    onAction: (MonitorAction) -> Unit,
    onAiAction: (AiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    ScreenColumn(modifier) {
        ScreenHeader("Монітор вібрації", subtitle = "Акселерометр у реальному часі")
        CloudSyncBadge(status = state.cloudStatus, ok = state.cloudOk)   // ЛР3
        when {
            !state.sensorAvailable -> Text("Акселерометр недоступний на цьому пристрої", color = StatusColors.Critical)
            snapshot == null -> EmptyHint("Очікування даних від сенсора…")
            else -> {
                VibrationStateCard(snapshot, state.thresholds)
                AiInsightsCard(
                    state = aiState,
                    demoPattern = state.demoPattern,
                    onAction = onAiAction,
                    onPatternChange = { onAction(MonitorAction.DemoPatternChanged(it)) }
                )
                NoiseFilterCard(
                    state = state,
                    snapshot = snapshot,
                    onToggle = { onAction(MonitorAction.NoiseFilterToggled(it)) },
                    onSpike = { onAction(MonitorAction.InjectSpikeClick) }
                )
                AxesCard(snapshot)
                GaugesCard(snapshot, state.thresholds)
                HistoryChartCard(snapshot, state.thresholds)
                WearCard(snapshot, onReset = { onAction(MonitorAction.ResetWearClick) })
                SimulationCard(
                    enabled = state.simulationEnabled,
                    level = state.simulatedWear,
                    onEnabledChange = { onAction(MonitorAction.SimulationToggled(it)) },
                    onLevelChange = { onAction(MonitorAction.WearLevelChanged(it)) }
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 2200)
@Composable
private fun MonitorContentPreview() {
    VibrationAnalyzerTheme {
        MonitorContent(MonitorPreviewData.simulation, AiPreviewData.tamper, onAction = {}, onAiAction = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun MonitorNoSensorPreview() {
    VibrationAnalyzerTheme {
        MonitorContent(MonitorPreviewData.noSensor, AiPreviewData.buffering, onAction = {}, onAiAction = {})
    }
}
