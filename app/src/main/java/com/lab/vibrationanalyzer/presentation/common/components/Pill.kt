package com.lab.vibrationanalyzer.presentation.common.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Невелика кольорова «пігулка»-мітка (статус, активне правило, клас ШІ). */
@Composable
fun Pill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Box(
        modifier
            .background(if (filled) color else color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            color = if (filled) Color.White else color,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Preview
@Composable
private fun PillPreview() {
    VibrationAnalyzerTheme {
        Row {
            Pill("⚡ АКТИВНЕ", StatusColors.Rule, filled = true)
            Pill("Синхронізовано", StatusColors.Normal)
        }
    }
}
