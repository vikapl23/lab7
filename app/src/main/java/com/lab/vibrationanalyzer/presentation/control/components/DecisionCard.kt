package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.domain.engine.DecisionEngine
import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.InfoRow
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.SwitchRow
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * DecisionEngine: правила, поточне значення і поріг.
 * ЛР7: поріг тут лише показується — змінюється він на вкладці «Налаштування» (з перевіркою введення)
 * або з хмари (control/threshold).
 */
@Composable
fun DecisionCard(state: ControlState, onAction: (ControlAction) -> Unit, modifier: Modifier = Modifier) {
    val decision = state.decision
    val exceeded = decision?.thresholdExceeded == true
    SectionCard(
        title = "DecisionEngine",
        subtitle = "Локальне автоматичне керування",
        icon = Icons.Outlined.AccountTree,
        accent = if (exceeded) StatusColors.Critical else MaterialTheme.colorScheme.primary,
        containerColor = if (exceeded) StatusColors.Critical.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        CodeBlock(
            "IF RMS ≥ %.2f м/с² THEN сирена + прожектор\n".format(state.threshold) +
                "   вимкнення при RMS < %.2f (гістерезис %d %%)\n".format(state.releaseThreshold, state.hysteresisPercent) +
                "IF ШІ == «Спроба злому» THEN сирена + прожектор",
            color = if (state.aiAnomaly) StatusColors.Ai else MaterialTheme.colorScheme.onSurface
        )
        InfoRow("ШІ зараз", state.aiClass ?: "вимкнено / накопичує дані", valueColor = if (state.aiAnomaly) StatusColors.Ai else null)
        InfoRow(
            "Зараз",
            "RMS %.2f м/с² · «%s»".format(state.rms, state.vibrationState?.title ?: "—"),
            valueColor = if (exceeded) StatusColors.Critical else null
        )
        decision?.let { EmptyHint(it.reason) }
        SwitchRow(
            title = "Автоматичне керування",
            checked = state.autoEnabled,
            onCheckedChange = { onAction(ControlAction.AutoToggled(it)) }
        )
        if (!state.remote.command.autoEnabled && state.channelEnabled) {
            Text("Автоматику вимкнено з хмари (control/auto_enabled = false)", color = StatusColors.Info, style = MaterialTheme.typography.bodySmall)
        }
        InfoRow("Поріг тривоги", "${AlarmThresholds.formatDecimal(state.threshold)} м/с²")
        InfoRow("Повтор сирени", "кожні ${state.alarmRepeatSec} с")
        EmptyHint(
            if (state.thresholdFromCloud) "Поріг задано з хмари (control/threshold)"
            else "Пороги змінюються на вкладці «Налаштування»"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DecisionCardPreview() {
    VibrationAnalyzerTheme { DecisionCard(ControlPreviewData.alarm, onAction = {}) }
}
