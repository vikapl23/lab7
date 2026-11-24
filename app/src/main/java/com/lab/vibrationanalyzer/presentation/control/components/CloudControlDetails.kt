package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.MetricTile
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Деталі каналу Cloud-to-Device: режим, гілка control у Firebase, лічильники. */
@Composable
fun CloudControlDetails(state: ControlState, onAction: (ControlAction) -> Unit, modifier: Modifier = Modifier) {
    val remote = state.remote
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        remote.lastError?.let { Text("Помилка: $it", color = StatusColors.Critical, style = MaterialTheme.typography.bodySmall) }
        ChoiceChips(
            options = state.availableModes,
            selected = remote.mode,
            label = { it.short },
            onSelect = { onAction(ControlAction.ChannelModeChanged(it)) },
            enabled = state.channelEnabled
        )
        EmptyHint(remote.mode.title)
        if (ChannelMode.FIREBASE_SDK !in state.availableModes) {
            EmptyHint("Режим SDK (ValueEventListener) з'явиться, коли покласти google-services.json у папку app.")
        }
        CodeBlock(remote.endpoint)

        val c = remote.command
        Text("Гілка control у Firebase", style = MaterialTheme.typography.labelLarge)
        CodeBlock(
            "led_status = ${c.ledStatus}\nalarm = ${c.alarm}\nauto_enabled = ${c.autoEnabled}\nthreshold = ${c.threshold ?: "—"}",
            color = if (c.ledStatus || c.alarm) StatusColors.Info else MaterialTheme.colorScheme.onSurface
        )
        EmptyHint("Остання команда: " + (remote.lastCommandAtMs?.let(::formatTime) ?: "—"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Команд", "${remote.commandsReceived}", Modifier.weight(1f), color = StatusColors.Info)
            MetricTile("HTTP", "${remote.httpRequests}", Modifier.weight(1f))
            MetricTile("Відповідей", "${remote.feedbackSent}", Modifier.weight(1f), color = StatusColors.Normal)
        }
        EmptyHint(
            "Зворотний зв'язок: ${remote.feedbackEndpoint}" + when (remote.lastFeedbackOk) {
                true -> " ✓"
                false -> " ✗"
                null -> ""
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudControlDetailsPreview() {
    VibrationAnalyzerTheme { CloudControlDetails(ControlPreviewData.alarm, onAction = {}) }
}
