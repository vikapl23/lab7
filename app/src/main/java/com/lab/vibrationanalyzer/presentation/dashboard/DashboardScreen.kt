package com.lab.vibrationanalyzer.presentation.dashboard

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.dashboard.components.ConnectionsCard
import com.lab.vibrationanalyzer.presentation.dashboard.components.LastEventsCard
import com.lab.vibrationanalyzer.presentation.dashboard.components.QuickControlsCard
import com.lab.vibrationanalyzer.presentation.dashboard.components.ReliabilityCard
import com.lab.vibrationanalyzer.presentation.dashboard.components.SystemStatusCard
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * ЛР7. Головний екран (Dashboard): уся система на одному екрані в реальному часі.
 * Кнопки сирени і прожектора викликають ControlViewModel, тому ручна команда звідси
 * має пріоритет «РУЧНЕ», як і на вкладці «Керування».
 */
@Composable
fun DashboardScreen(
    vm: DashboardViewModel,
    controlVm: ControlViewModel,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val control by controlVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is DashboardEvent.ShowMessage -> snackbar.showInfo(event.text)
                is DashboardEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }

    DashboardContent(state, control, vm::onAction, controlVm::onAction, modifier)
}

// Чиста функція: State на вході, Action на виході.
@Composable
fun DashboardContent(
    state: DashboardState,
    control: ControlState,
    onAction: (DashboardAction) -> Unit,
    onControl: (ControlAction) -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenColumn(modifier) {
        ScreenHeader("Smart Vibration System", subtitle = "Варіант 15 · аналізатор вібрації та антизлам")
        SystemStatusCard(state)
        QuickControlsCard(state, control, onAction, onControl)
        ConnectionsCard(state, onAction)
        LastEventsCard(state)
        ReliabilityCard(state, onAction)
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun DashboardNormalPreview() {
    VibrationAnalyzerTheme {
        DashboardContent(DashboardPreviewData.normal, ControlPreviewData.idle, onAction = {}, onControl = {})
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun DashboardCriticalPreview() {
    VibrationAnalyzerTheme(darkTheme = true) {
        DashboardContent(DashboardPreviewData.critical, ControlPreviewData.alarm, onAction = {}, onControl = {})
    }
}
