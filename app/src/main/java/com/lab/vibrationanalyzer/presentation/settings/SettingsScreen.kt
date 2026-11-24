package com.lab.vibrationanalyzer.presentation.settings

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
import com.lab.vibrationanalyzer.presentation.settings.components.SystemTogglesCard
import com.lab.vibrationanalyzer.presentation.settings.components.ThresholdsCard
import com.lab.vibrationanalyzer.presentation.settings.preview.SettingsPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** ЛР7. Екран «Налаштування»: користувач сам задає пороги тривоги з перевіркою введення. */
@Composable
fun SettingsScreen(vm: SettingsViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> snackbar.showInfo(event.text)
                is SettingsEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }
    SettingsContent(state, vm::onAction, modifier)
}

@Composable
fun SettingsContent(state: SettingsState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader("Налаштування", subtitle = "Змінюйте лише те, що має сенс змінювати: некоректні значення не збережуться")
        ThresholdsCard(state, onAction)
        SystemTogglesCard(state, onAction)
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun SettingsContentPreview() {
    VibrationAnalyzerTheme { SettingsContent(SettingsPreviewData.dirty, onAction = {}) }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun SettingsContentErrorsPreview() {
    VibrationAnalyzerTheme(darkTheme = true) { SettingsContent(SettingsPreviewData.withErrors, onAction = {}) }
}
