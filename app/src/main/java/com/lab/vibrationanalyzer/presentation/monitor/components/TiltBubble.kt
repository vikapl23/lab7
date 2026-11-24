package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** «Рівень з бульбашкою»: показує нахил пристрою за проекціями гравітації на осі X/Y. */
@Composable
fun TiltBubble(x: Float, y: Float, color: Color, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val radius = size.minDimension / 2
        drawCircle(lineColor, radius = radius, style = Stroke(2.dp.toPx()))
        drawCircle(lineColor, radius = radius / 2, style = Stroke(1.dp.toPx()))
        drawLine(lineColor, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y))
        drawLine(lineColor, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius))

        // 9.81 м/с² по осі відповідає нахилу на 90°; у центрі — пристрій лежить горизонтально
        val g = 9.81f
        val bubbleRadius = 12.dp.toPx()
        val maxOffset = radius - bubbleRadius
        val bx = center.x - (x / g).coerceIn(-1f, 1f) * maxOffset
        val by = center.y + (y / g).coerceIn(-1f, 1f) * maxOffset
        drawCircle(color, radius = bubbleRadius, center = Offset(bx, by))
    }
}

@Preview(showBackground = true)
@Composable
private fun TiltBubblePreview() {
    VibrationAnalyzerTheme { TiltBubble(2f, -3f, StatusColors.Normal, Modifier.size(120.dp)) }
}
