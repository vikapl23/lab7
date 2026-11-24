package com.lab.vibrationanalyzer.presentation.rules.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.rules.RulesState
import com.lab.vibrationanalyzer.presentation.rules.preview.RulesPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import androidx.compose.material3.MaterialTheme
import java.util.Locale

/** Поточні значення показників — підказка, який поріг обрати. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveValuesCard(state: RulesState, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Поточні значення",
        subtitle = "Після фільтра шуму — підказка для вибору порогу",
        icon = Icons.Outlined.Sensors,
        modifier = modifier
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RuleMetric.entries.forEach { m ->
                val v = state.liveValues[m]
                Pill(
                    "${m.title}: ${v?.let { String.format(Locale.US, "%.2f", it) } ?: "—"} ${m.unit}",
                    MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LiveValuesCardPreview() {
    VibrationAnalyzerTheme { LiveValuesCard(RulesPreviewData.state) }
}
