package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Значення однієї осі акселерометра: «X / +0.42». */
@Composable
fun AxisValue(label: String, value: Float, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text("%+.2f".format(value), style = AppTextStyles.metricSmall)
    }
}

@Preview(showBackground = true)
@Composable
private fun AxisValuePreview() {
    VibrationAnalyzerTheme { AxisValue("X", 0.42f) }
}
