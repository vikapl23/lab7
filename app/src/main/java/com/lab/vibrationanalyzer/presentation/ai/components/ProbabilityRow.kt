package com.lab.vibrationanalyzer.presentation.ai.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Рядок «клас — смужка ймовірності — відсоток». */
@Composable
fun ProbabilityRow(c: VibrationClass, p: Float, highlighted: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${c.emoji} ${c.title}",
            modifier = Modifier.width(160.dp),
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium
        )
        LinearProgressIndicator(
            progress = { p.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f),
            color = c.color(),
            strokeCap = StrokeCap.Round
        )
        Text(
            "%3d%%".format(Math.round(p * 100)),
            modifier = Modifier.width(48.dp).padding(start = 6.dp),
            style = AppTextStyles.code
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProbabilityRowPreview() {
    VibrationAnalyzerTheme {
        Column {
            ProbabilityRow(VibrationClass.CALM, 0.1f, highlighted = false)
            ProbabilityRow(VibrationClass.TAMPER, 0.85f, highlighted = true)
        }
    }
}
