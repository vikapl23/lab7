package com.lab.vibrationanalyzer.presentation.common.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Моноширинний текст на сірому фоні: JSON, адреси, правила DecisionEngine. */
@Composable
fun CodeBlock(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(
        text,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.small)
            .padding(10.dp),
        style = AppTextStyles.code,
        color = color
    )
}

@Preview(showBackground = true)
@Composable
private fun CodeBlockPreview() {
    VibrationAnalyzerTheme { CodeBlock("{\n  \"value\": 0.42,\n  \"state\": \"NORMAL\"\n}") }
}
