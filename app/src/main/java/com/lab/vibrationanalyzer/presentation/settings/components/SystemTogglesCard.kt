package com.lab.vibrationanalyzer.presentation.settings.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.SwitchRow
import com.lab.vibrationanalyzer.presentation.settings.SettingsAction
import com.lab.vibrationanalyzer.presentation.settings.SettingsState
import com.lab.vibrationanalyzer.presentation.settings.preview.SettingsPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Перемикачі системи, які зберігаються між запусками (SharedPreferences). */
@Composable
fun SystemTogglesCard(state: SettingsState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(title = "Поведінка системи", icon = Icons.Outlined.SettingsSuggest, modifier = modifier) {
        SwitchRow(
            title = "Фільтр шуму",
            subtitle = "Медіанний фільтр прибирає поодинокі викиди сенсора",
            checked = state.noiseFilter,
            onCheckedChange = { onAction(SettingsAction.NoiseFilterToggled(it)) }
        )
        SwitchRow(
            title = "Автозахист через хаб",
            subtitle = "Критичний стан → RELAY:OFF + ALARM:ON",
            checked = state.bleAutoProtect,
            onCheckedChange = { onAction(SettingsAction.AutoProtectToggled(it)) }
        )
        SwitchRow(
            title = "Автопідключення до хаба",
            subtitle = "Після втрати зв'язку пробувати знову",
            checked = state.bleAutoConnect,
            onCheckedChange = { onAction(SettingsAction.AutoConnectToggled(it)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SystemTogglesCardPreview() {
    VibrationAnalyzerTheme { SystemTogglesCard(SettingsPreviewData.clean, onAction = {}) }
}
