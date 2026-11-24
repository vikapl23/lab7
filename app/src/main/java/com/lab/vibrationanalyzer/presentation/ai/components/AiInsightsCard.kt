package com.lab.vibrationanalyzer.presentation.ai.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.engine.DemoPattern
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.presentation.ai.AiAction
import com.lab.vibrationanalyzer.presentation.ai.AiState
import com.lab.vibrationanalyzer.presentation.ai.preview.AiPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/**
 * ЛР6. Блок «AI Insights»: прогноз моделі TensorFlow Lite у реальному часі.
 * Чиста функція: State на вході, дії на виході.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiInsightsCard(
    state: AiState,
    demoPattern: DemoPattern,
    onAction: (AiAction) -> Unit,
    onPatternChange: (DemoPattern) -> Unit,
    modifier: Modifier = Modifier
) {
    val insight = state.insight
    SectionCard(
        title = "AI Insights",
        subtitle = "On-device · TensorFlow Lite · без інтернету",
        icon = Icons.Outlined.Psychology,
        accent = StatusColors.Ai,
        modifier = modifier,
        trailing = {
            Switch(
                checked = state.enabled,
                enabled = state.modelLoaded,
                onCheckedChange = { onAction(AiAction.EnabledToggled(it)) }
            )
        }
    ) {
        when {
            state.error != null -> Text(state.error, color = StatusColors.Critical, style = MaterialTheme.typography.bodyMedium)
            !state.enabled -> EmptyHint("ШІ-аналіз вимкнено: працюють лише порогові правила ЛР4/ЛР5")
            insight == null -> {
                Text("Накопичення вікна даних: ${state.bufferedFrames}/${state.windowFrames} кадрів…")
                LinearProgressIndicator(
                    progress = { state.bufferedFrames / state.windowFrames.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = StatusColors.Ai
                )
            }
            else -> {
                Text(
                    "${insight.top.emoji} ${insight.headline}",
                    style = MaterialTheme.typography.titleLarge,
                    color = insight.top.color()
                )
                EmptyHint(insight.top.description)
                VibrationClass.entries.forEach { c ->
                    ProbabilityRow(c, insight.probabilities[c] ?: 0f, highlighted = c == insight.top)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (insight.anomaly) Pill("🚨 Аномалія → сирена і прожектор", StatusColors.Critical, filled = true)
                    if (insight.highActivity) Pill("⚡ Прискорений запис у БД", StatusColors.Warning, filled = true)
                    if (!insight.anomaly && !insight.highActivity) Pill("✓ Звичайний режим", StatusColors.Normal, filled = true)
                }
                Text(
                    "Прогноз №${insight.count} · inference %.2f мс (сер. %.2f) · ${state.thread}".format(
                        insight.inferenceMs, state.avgInferenceMs
                    ),
                    style = AppTextStyles.code,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.modelLoaded) {
            Text(state.modelDescription, style = AppTextStyles.code, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Демо-патерн (додається до сенсора емулятора)", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = DemoPattern.entries,
            selected = demoPattern,
            label = { it.title },
            onSelect = onPatternChange
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AiInsightsCardTamperPreview() {
    VibrationAnalyzerTheme { AiInsightsCard(AiPreviewData.tamper, DemoPattern.TAMPER, onAction = {}, onPatternChange = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AiInsightsCardBufferingPreview() {
    VibrationAnalyzerTheme { AiInsightsCard(AiPreviewData.buffering, DemoPattern.NONE, onAction = {}, onPatternChange = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AiInsightsCardErrorPreview() {
    VibrationAnalyzerTheme { AiInsightsCard(AiPreviewData.error, DemoPattern.NONE, onAction = {}, onPatternChange = {}) }
}
