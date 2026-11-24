package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.ChannelStatus
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.StatusRow
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Дистанційне керування Cloud-to-Device. */
@Composable
fun CloudControlCard(state: ControlState, onAction: (ControlAction) -> Unit, modifier: Modifier = Modifier) {
    val remote = state.remote
    val configured = remote.status != ChannelStatus.NOT_CONFIGURED
    SectionCard(
        title = "Дистанційне керування",
        subtitle = "Cloud-to-Device через Firebase",
        icon = Icons.Outlined.SettingsRemote,
        accent = StatusColors.Info,
        modifier = modifier,
        trailing = if (configured) {
            { Switch(checked = state.channelEnabled, onCheckedChange = { onAction(ControlAction.ChannelToggled(it)) }) }
        } else null
    ) {
        StatusRow(remote.status.color(), remote.status.title)
        if (configured) {
            CloudControlDetails(state, onAction)
        } else {
            EmptyHint(
                "Вкажіть адресу Firebase Realtime Database у local.properties (cloud.url), як у ЛР3, " +
                    "або покладіть google-services.json у папку app. Тестовий REST API не вміє надсилати команди."
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudControlCardPreview() {
    VibrationAnalyzerTheme { CloudControlCard(ControlPreviewData.idle, onAction = {}) }
}

@Preview(showBackground = true)
@Composable
private fun CloudControlCardNotConfiguredPreview() {
    VibrationAnalyzerTheme {
        CloudControlCard(
            ControlPreviewData.idle.copy(remote = ControlPreviewData.idle.remote.copy(status = ChannelStatus.NOT_CONFIGURED)),
            onAction = {}
        )
    }
}
