package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Віртуальна лампа на Canvas: коло зі «світінням», коли увімкнено. */
@Composable
fun VirtualLamp(color: Color, on: Boolean, modifier: Modifier = Modifier, label: String = "💡") {
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            if (on) {
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent), center, r), radius = r)
            }
            drawCircle(color, radius = r * 0.55f)
            drawCircle(outline, radius = r * 0.55f, style = Stroke(2.dp.toPx()))
        }
        Text(label, style = MaterialTheme.typography.headlineSmall)
    }
}

@Preview(showBackground = true)
@Composable
private fun VirtualLampPreview() {
    VibrationAnalyzerTheme { VirtualLamp(StatusColors.Critical, on = true, modifier = Modifier.size(96.dp)) }
}
