package com.lab.vibrationanalyzer.presentation.analytics.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.presentation.analytics.preview.AnalyticsPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.MetricTile
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Статистика за останню годину (SQL: COUNT, AVG, MAX). */
@Composable
fun HourStatsCard(stats: RecordStats, modifier: Modifier = Modifier) {
    SectionCard(title = "Остання година", subtitle = "SQL: COUNT, AVG, MAX", icon = Icons.Outlined.QueryStats, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Записів", "${stats.count}", Modifier.weight(1f))
            MetricTile("Тривога", "${stats.triggeredCount ?: 0}", Modifier.weight(1f), color = StatusColors.Critical)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Середній RMS", stats.average?.let { "%.2f".format(it) } ?: "—", Modifier.weight(1f), unit = "м/с²")
            MetricTile("Макс. RMS", stats.maximum?.let { "%.2f".format(it) } ?: "—", Modifier.weight(1f), unit = "м/с²",
                color = StatusColors.Warning)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HourStatsCardPreview() {
    VibrationAnalyzerTheme { HourStatsCard(AnalyticsPreviewData.state.hourStats) }
}
