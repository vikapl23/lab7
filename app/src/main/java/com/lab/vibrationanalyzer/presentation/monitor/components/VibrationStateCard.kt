package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.presentation.common.components.HeroStatusCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Великий кольоровий блок «Стан: Норма / Підвищена / Критична». */
@Composable
fun VibrationStateCard(snapshot: VibrationSnapshot, thresholds: AlarmThresholds, modifier: Modifier = Modifier) {
    val icon = when (snapshot.state) {
        VibrationState.NORMAL -> Icons.Outlined.CheckCircle
        VibrationState.ELEVATED -> Icons.Outlined.WarningAmber
        VibrationState.CRITICAL -> Icons.Outlined.Report
    }
    HeroStatusCard(
        title = "Стан: ${snapshot.state.title}",
        subtitle = snapshot.state.description,
        color = snapshot.state.color(),
        icon = icon,
        modifier = modifier
    ) {
        Text(
            "RMS %.2f м/с² · пороги: увага ≥ %s, критично ≥ %s".format(
                snapshot.rms,
                AlarmThresholds.formatDecimal(thresholds.warningRms),
                AlarmThresholds.formatDecimal(thresholds.criticalRms)
            ),
            color = Color.White,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Preview
@Composable
private fun VibrationStateCardPreview() {
    VibrationAnalyzerTheme { VibrationStateCard(MonitorPreviewData.snapshot, AlarmThresholds.DEFAULT) }
}
