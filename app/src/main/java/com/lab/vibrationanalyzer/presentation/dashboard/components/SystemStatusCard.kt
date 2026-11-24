package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.presentation.common.components.HeroStatusCard
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Віджет поточного стану: загальний статус + RMS + прогноз ШІ + активні правила. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemStatusCard(state: DashboardState, modifier: Modifier = Modifier) {
    val icon = when (state.status) {
        SystemStatus.NORMAL -> Icons.Outlined.CheckCircle
        SystemStatus.WARNING -> Icons.Outlined.WarningAmber
        SystemStatus.CRITICAL -> Icons.Outlined.Report
    }
    HeroStatusCard(
        title = "Стан системи: ${state.status.title}",
        subtitle = state.status.description,
        color = state.status.color(),
        icon = icon,
        modifier = modifier
    ) {
        HorizontalDivider(color = Color.White.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("%.2f".format(state.rms), style = AppTextStyles.metric, color = Color.White)
            Spacer(Modifier.width(6.dp))
            Column {
                Text("RMS, м/с²", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium)
                Text(
                    "за порогами: ${state.vibrationState?.title ?: "—"} " +
                        "(${state.thresholds.warningRms} / ${state.thresholds.criticalRms})",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        val ai = state.aiClass
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ШІ (TFLite): ", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            if (ai == null) {
                Text("накопичення даних / вимкнено", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            } else {
                Pill("${ai.emoji} ${ai.title} ${Math.round(state.aiConfidence * 100)}%", Color.White)
            }
        }
        if (state.activeRules.isNotEmpty()) {
            Text("Активні правила:", color = Color.White, style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.activeRules.forEach { name -> Pill("⚡ $name", Color.White) }
            }
        }
        if (state.criticalCount > 0) {
            Text(
                "Критичних подій за сеанс: ${state.criticalCount}",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview
@Composable
private fun SystemStatusCardNormalPreview() {
    VibrationAnalyzerTheme { SystemStatusCard(DashboardPreviewData.normal) }
}

@Preview
@Composable
private fun SystemStatusCardCriticalPreview() {
    VibrationAnalyzerTheme { SystemStatusCard(DashboardPreviewData.critical) }
}
