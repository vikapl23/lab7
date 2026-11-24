package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.cloud.CloudState
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.InfoRow
import com.lab.vibrationanalyzer.presentation.common.components.MetricTile
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Лічильники відправок + кнопка «Надіслати чергу зараз». */
@Composable
fun CloudStatsCard(state: CloudState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val sync = state.sync
    SectionCard(title = "Статистика", icon = Icons.Outlined.Insights, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Надіслано", "${sync.sentCount}", Modifier.weight(1f), color = StatusColors.Normal)
            MetricTile("Помилок", "${sync.failedCount}", Modifier.weight(1f), color = StatusColors.Critical)
            MetricTile("Pending", "${sync.pendingCount}", Modifier.weight(1f), color = StatusColors.Warning)
        }
        InfoRow("Остання вдала відправка", sync.lastSentAtMs?.let(::formatTime) ?: "—")
        sync.lastError?.let { Text("Остання помилка: $it", color = StatusColors.Critical, style = MaterialTheme.typography.bodySmall) }
        CodeBlock("POST ${sync.endpoint}")
        if (sync.pendingCount > 0) {
            OutlinedButton(onClick = onRetry) { Text("Надіслати чергу зараз") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudStatsCardPreview() {
    VibrationAnalyzerTheme { CloudStatsCard(CloudPreviewData.offline, onRetry = {}) }
}
