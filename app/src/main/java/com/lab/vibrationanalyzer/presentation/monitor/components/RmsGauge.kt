package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Мінімальний максимум шкали, м/с². Якщо критичний поріг вищий — шкала розширюється. */
private const val GAUGE_MIN_MAX = 3f

/** Максимум шкали RMS: щоб критична зона завжди була видима. */
fun gaugeMax(thresholds: AlarmThresholds): Float = max(GAUGE_MIN_MAX, thresholds.criticalRms * 1.5f)

/**
 * Стрілочний індикатор RMS на Canvas. Кольорові зони — пороги користувача (ЛР7),
 * а не константи: змінили поріг у «Налаштуваннях» → змінилась шкала.
 */
@Composable
fun RmsGauge(rms: Float, thresholds: AlarmThresholds, modifier: Modifier = Modifier) {
    val needleColor = MaterialTheme.colorScheme.onSurface
    val maxValue = gaugeMax(thresholds)
    Canvas(modifier) {
        val startAngle = 150f
        val sweepTotal = 240f
        val strokeWidth = 16.dp.toPx()
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

        fun sweepFor(value: Float) = sweepTotal * (value / maxValue).coerceIn(0f, 1f)

        val zones = listOf(
            Triple(0f, thresholds.warningRms, StatusColors.Normal),
            Triple(thresholds.warningRms, thresholds.criticalRms, StatusColors.Warning),
            Triple(thresholds.criticalRms, maxValue, StatusColors.Critical)
        )
        for ((from, to, color) in zones) {
            drawArc(
                color = color,
                startAngle = startAngle + sweepFor(from),
                sweepAngle = sweepFor(to) - sweepFor(from),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
        }

        val angleRad = Math.toRadians((startAngle + sweepFor(rms)).toDouble())
        val radius = arcSize.width / 2 - strokeWidth
        val end = Offset(
            center.x + (radius * cos(angleRad)).toFloat(),
            center.y + (radius * sin(angleRad)).toFloat()
        )
        drawLine(needleColor, center, end, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(needleColor, radius = 6.dp.toPx(), center = center)
    }
}

@Preview(showBackground = true)
@Composable
private fun RmsGaugePreview() {
    VibrationAnalyzerTheme { RmsGauge(1.1f, AlarmThresholds.DEFAULT, Modifier.size(150.dp)) }
}
