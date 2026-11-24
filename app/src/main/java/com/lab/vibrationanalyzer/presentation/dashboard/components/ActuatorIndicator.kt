package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.common.components.StatusDot
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Індикатор актуатора: «Сирена: УВІМК / поріг вібрації». */
@Composable
fun ActuatorIndicator(label: String, on: Boolean, source: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StatusDot(if (on) StatusColors.Critical else StatusColors.Muted, size = 14.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text("$label: ${if (on) "УВІМК" else "вимк"}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            if (on && source != null) {
                Text(source, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActuatorIndicatorPreview() {
    VibrationAnalyzerTheme {
        Row {
            ActuatorIndicator("Сирена", on = true, source = "поріг вібрації")
            Spacer(Modifier.width(16.dp))
            ActuatorIndicator("Прожектор", on = false, source = null)
        }
    }
}
