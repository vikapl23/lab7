package com.lab.vibrationanalyzer.presentation.cloud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.cloud.components.CloudSettingsCard
import com.lab.vibrationanalyzer.presentation.cloud.components.CloudStatsCard
import com.lab.vibrationanalyzer.presentation.cloud.components.CloudStatusCard
import com.lab.vibrationanalyzer.presentation.cloud.components.LastJsonCard
import com.lab.vibrationanalyzer.presentation.cloud.components.MockApiHintCard
import com.lab.vibrationanalyzer.presentation.cloud.components.SyncLogCard
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** ЛР3. Екран «Хмара». Event («Немає інтернету…») слухає MainScreen, щоб він був видний на будь-якій вкладці. */
@Composable
fun CloudScreen(vm: CloudViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    CloudContent(state = state, onAction = vm::onAction, modifier = modifier)
}

// Чиста функція: State на вході, Action на виході.
@Composable
fun CloudContent(state: CloudState, onAction: (CloudAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader("Хмарна синхронізація", subtitle = "Телеметрія сенсора → Firebase")
        CloudStatusCard(state)
        if (state.usingMockApi) MockApiHintCard()
        CloudStatsCard(state, onRetry = { onAction(CloudAction.RetryClick) })
        CloudSettingsCard(state, onAction)
        state.lastJson?.let { LastJsonCard(it) }
        SyncLogCard(state.sync.log)
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun CloudContentPreview() {
    VibrationAnalyzerTheme { CloudContent(CloudPreviewData.synced, onAction = {}) }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun CloudContentOfflinePreview() {
    VibrationAnalyzerTheme(darkTheme = true) { CloudContent(CloudPreviewData.offline, onAction = {}) }
}
