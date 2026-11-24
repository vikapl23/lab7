package com.lab.vibrationanalyzer.presentation.common.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Рядок статусу: точка + текст того ж кольору (+ необов'язкове пояснення під ним). */
@Composable
fun StatusRow(
    color: Color,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    Row(modifier, verticalAlignment = Alignment.Top) {
        StatusDot(color, Modifier.padding(top = 5.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatusRowPreview() {
    VibrationAnalyzerTheme {
        Column {
            StatusRow(StatusColors.Normal, "Інтернет: є")
            StatusRow(StatusColors.Critical, "Інтернет: немає", detail = "Дані накопичуються в БД")
        }
    }
}
