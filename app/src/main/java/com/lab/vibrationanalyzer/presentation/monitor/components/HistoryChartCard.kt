package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Графік динамічного прискорення (останні відліки) з лініями порогів користувача. */
@Composable
fun HistoryChartCard(s: VibrationSnapshot, thresholds: AlarmThresholds, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val maxValue = gaugeMax(thresholds)
    SectionCard(title = "Динамічне прискорення", subtitle = "Останні відліки сенсора", icon = Icons.Outlined.ShowChart, modifier = modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            fun yFor(v: Float) = size.height * (1f - (v / maxValue).coerceIn(0f, 1f))

            drawLine(
                StatusColors.Warning, Offset(0f, yFor(thresholds.warningRms)),
                Offset(size.width, yFor(thresholds.warningRms)), strokeWidth = 2f
            )
            drawLine(
                StatusColors.Critical, Offset(0f, yFor(thresholds.criticalRms)),
                Offset(size.width, yFor(thresholds.criticalRms)), strokeWidth = 2f
            )

            val points = s.history
            if (points.size >= 2) {
                val step = size.width / (points.size - 1)
                val path = Path().apply {
                    moveTo(0f, yFor(points[0]))
                    for (i in 1 until points.size) lineTo(i * step, yFor(points[i]))
                }
                drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx()))
            }
        }
        EmptyHint(
            "Пороги: ${AlarmThresholds.formatDecimal(thresholds.warningRms)} м/с² (увага), " +
                "${AlarmThresholds.formatDecimal(thresholds.criticalRms)} м/с² (критично)"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryChartCardPreview() {
    VibrationAnalyzerTheme { HistoryChartCard(MonitorPreviewData.snapshot, AlarmThresholds.DEFAULT) }
}
