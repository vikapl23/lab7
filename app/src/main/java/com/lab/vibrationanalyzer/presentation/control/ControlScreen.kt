package com.lab.vibrationanalyzer.presentation.control

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.control.components.ActuatorsCard
import com.lab.vibrationanalyzer.presentation.control.components.CloudControlCard
import com.lab.vibrationanalyzer.presentation.control.components.ControlLogCard
import com.lab.vibrationanalyzer.presentation.control.components.DecisionCard
import com.lab.vibrationanalyzer.presentation.control.components.ManualControlCard
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * ЛР4. Екран «Керування».
 * Event цього ViewModel (тривога, команди з хмари) слухає MainScreen — вони мають бути видні
 * на будь-якій вкладці, а не лише тут.
 */
@Composable
fun ControlScreen(vm: ControlViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    ControlContent(state = state, onAction = vm::onAction, modifier = modifier)
}

// Чиста функція: State на вході, Action на виході.
@Composable
fun ControlContent(state: ControlState, onAction: (ControlAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader("Керування актуаторами", subtitle = "Поріг, ШІ, правила, хмара і ручний режим")
        ActuatorsCard(state)
        DecisionCard(state, onAction)
        ManualControlCard(state, onAction)
        CloudControlCard(state, onAction)
        ControlLogCard(state.remote.log)
    }
}

@Preview(showBackground = true, heightDp = 2000)
@Composable
private fun ControlContentPreview() {
    VibrationAnalyzerTheme { ControlContent(ControlPreviewData.alarm, onAction = {}) }
}
