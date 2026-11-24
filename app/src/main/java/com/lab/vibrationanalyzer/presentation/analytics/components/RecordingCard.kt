package com.lab.vibrationanalyzer.presentation.analytics.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.engine.RecordingMode
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsAction
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsState
import com.lab.vibrationanalyzer.presentation.analytics.preview.AnalyticsPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.InfoRow
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Запис у БД: увімк/пауза, режим, вплив ШІ, лічильники, очищення. */
@Composable
fun RecordingCard(state: AnalyticsState, onAction: (AnalyticsAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = if (state.recordingEnabled) "Запис у БД увімкнено" else "Запис на паузі",
        icon = if (state.recordingEnabled) Icons.Outlined.FiberManualRecord else Icons.Outlined.PauseCircle,
        accent = if (state.recordingEnabled) StatusColors.Normal else StatusColors.Muted,
        modifier = modifier,
        trailing = { Switch(checked = state.recordingEnabled, onCheckedChange = { onAction(AnalyticsAction.RecordingToggled(it)) }) }
    ) {
        Text("Коли записувати", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = RecordingMode.entries,
            selected = state.mode,
            label = { it.title },
            onSelect = { onAction(AnalyticsAction.ModeChanged(it)) }
        )
        EmptyHint(
            when (state.mode) {
                RecordingMode.ON_CHANGE ->
                    "Запис, коли RMS змінився щонайменше на 0,05 м/с² (не частіше 5 разів/с), а в спокої — раз на 5 с."
                RecordingMode.TIMER -> "Запис рівно раз на 1 с, незалежно від значення."
            }
        )
        // ЛР6: модель ШІ керує частотою запису
        val boostColor = if (state.aiBoosted) StatusColors.Ai else null
        InfoRow("ШІ (TFLite)", state.aiClass ?: "вимкнено", valueColor = boostColor)
        InfoRow("Інтервал запису", "${state.writeIntervalMs} мс" + if (state.aiBoosted) " ⚡ прискорено ШІ" else "", valueColor = boostColor)
        HorizontalDivider()
        InfoRow("Поточне значення", state.liveValue?.let { "%.3f м/с²".format(it) } ?: "—")
        InfoRow(
            "Актуатор (ЛР4)",
            if (state.actuatorActive) "УВІМКНЕНО" else "вимкнено",
            valueColor = if (state.actuatorActive) StatusColors.Critical else null
        )
        InfoRow("Записано за сеанс", state.savedThisSession.toString())
        InfoRow("Останній запис", state.lastSavedAtMs?.let(::formatTime) ?: "—")
        InfoRow("Усього рядків у таблиці", state.totalRecords.toString())
        OutlinedButton(onClick = { onAction(AnalyticsAction.ClearClick) }) {
            Text("Очистити БД", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordingCardPreview() {
    VibrationAnalyzerTheme { RecordingCard(AnalyticsPreviewData.state, onAction = {}) }
}
