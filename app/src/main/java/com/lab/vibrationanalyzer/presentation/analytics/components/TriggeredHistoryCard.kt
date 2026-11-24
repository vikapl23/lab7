package com.lab.vibrationanalyzer.presentation.analytics.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.ChartPoint
import com.lab.vibrationanalyzer.presentation.analytics.preview.AnalyticsPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.StatusDot
import com.lab.vibrationanalyzer.presentation.common.format.formatDateTime
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Історія спрацювань системи (записи з actionTriggered = true). */
@Composable
fun TriggeredHistoryCard(history: List<ChartPoint>, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Історія спрацювань",
        icon = Icons.Outlined.NotificationsActive,
        accent = StatusColors.Critical,
        modifier = modifier
    ) {
        if (history.isEmpty()) {
            EmptyHint("Спрацювань ще не було. Щоб перевірити: «Монітор» → імітація зносу 80–100 %.")
        }
        history.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(StatusColors.Critical)
                Spacer(Modifier.width(8.dp))
                Text(formatDateTime(p.timestampMs), style = AppTextStyles.code)
                Spacer(Modifier.weight(1f))
                Text("%.2f м/с²".format(p.value), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TriggeredHistoryCardPreview() {
    VibrationAnalyzerTheme { TriggeredHistoryCard(AnalyticsPreviewData.state.triggeredHistory) }
}
