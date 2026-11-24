package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Графічні індикатори: стрілочний RMS і рівень нахилу. */
@Composable
fun GaugesCard(s: VibrationSnapshot, thresholds: AlarmThresholds, modifier: Modifier = Modifier) {
    SectionCard(title = "Індикатори", icon = Icons.Outlined.Speed, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RmsGauge(s.rms, thresholds, Modifier.size(150.dp))
                Text("RMS вібрації", style = MaterialTheme.typography.labelLarge)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TiltBubble(s.x, s.y, s.state.color(), Modifier.size(120.dp))
                Text("Положення", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GaugesCardPreview() {
    VibrationAnalyzerTheme { GaugesCard(MonitorPreviewData.snapshot, AlarmThresholds.DEFAULT) }
}
