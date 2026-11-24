package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.presentation.cloud.CloudState
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.HeroStatusCard
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.cloudColor

/** Великий індикатор: зелений — останній запит успішний, червоний — помилка/Pending. */
@Composable
fun CloudStatusCard(state: CloudState, modifier: Modifier = Modifier) {
    val sync = state.sync
    val icon = when (sync.indicatorOk) {
        true -> Icons.Outlined.CloudDone
        false -> Icons.Outlined.CloudOff
        null -> Icons.Outlined.CloudUpload
    }
    HeroStatusCard(
        title = sync.status.title,
        subtitle = sync.backendName,
        color = cloudColor(sync.indicatorOk),
        icon = icon,
        modifier = modifier
    ) {
        Text(
            "Мережа: ${if (state.isOnline) "є" else "немає"} · пристрій ${state.deviceId}",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall
        )
        if (sync.status == SyncStatus.SENDING) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color.White, trackColor = Color.White.copy(alpha = 0.3f))
        }
    }
}

@Preview
@Composable
private fun CloudStatusCardPreview() {
    VibrationAnalyzerTheme { CloudStatusCard(CloudPreviewData.synced) }
}

@Preview
@Composable
private fun CloudStatusCardOfflinePreview() {
    VibrationAnalyzerTheme { CloudStatusCard(CloudPreviewData.offline) }
}
