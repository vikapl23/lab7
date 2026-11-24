package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.StorageMode
import com.lab.vibrationanalyzer.presentation.common.components.InfoRow
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.SwitchRow
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardAction
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Надійність: фільтр шуму, автозахист, стан пам'яті. */
@Composable
fun ReliabilityCard(state: DashboardState, onAction: (DashboardAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(title = "Надійність", icon = Icons.Outlined.Shield, accent = StatusColors.Normal, modifier = modifier) {
        SwitchRow(
            title = "Фільтр шуму",
            subtitle = "Проти хибних спрацювань від поодиноких викидів",
            checked = state.noiseFilter,
            onCheckedChange = { onAction(DashboardAction.NoiseFilterToggled(it)) }
        )
        SwitchRow(
            title = "Автозахист",
            subtitle = "Критичний стан → RELAY:OFF + ALARM:ON на хаб",
            checked = state.bleAutoProtect,
            onCheckedChange = { onAction(DashboardAction.AutoProtectToggled(it)) }
        )
        val info = state.storageInfo
        InfoRow("Вільна пам'ять", if (info.freeMb >= 0) "${info.freeMb} МБ" else "—")
        InfoRow("Файл БД", "${info.databaseKb} КБ")
        val s = state.storage
        val warn = s.mode != StorageMode.OK || info.low
        InfoRow(
            "Сховище",
            s.mode.title +
                (if (s.inMemory > 0) " · у RAM ${s.inMemory}" else "") +
                (if (info.low) " · МАЛО МІСЦЯ" else ""),
            valueColor = if (warn) StatusColors.Critical else null
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReliabilityCardPreview() {
    VibrationAnalyzerTheme { ReliabilityCard(DashboardPreviewData.critical, onAction = {}) }
}
