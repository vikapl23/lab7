package com.lab.vibrationanalyzer.presentation.common.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.cloudColor

/** ЛР3. Індикатор «Хмарна синхронізація» (зелений/червоний/сірий). */
@Composable
fun CloudSyncBadge(status: SyncStatus, ok: Boolean?, modifier: Modifier = Modifier) {
    Pill("☁ Хмара: ${status.title}", cloudColor(ok), modifier)
}

@Preview
@Composable
private fun CloudSyncBadgePreview() {
    VibrationAnalyzerTheme {
        Column {
            CloudSyncBadge(SyncStatus.SYNCED, ok = true)
            CloudSyncBadge(SyncStatus.PENDING, ok = false)
        }
    }
}
