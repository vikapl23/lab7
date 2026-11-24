package com.lab.vibrationanalyzer.presentation.hub.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.common.components.MetricTile
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.components.SwitchRow
import com.lab.vibrationanalyzer.presentation.hub.HubAction
import com.lab.vibrationanalyzer.presentation.hub.HubState
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Керування хабом: реле, PING, телеметрія, перешкоди, довільна команда. */
@Composable
fun HubControlCard(state: HubState, onAction: (HubAction) -> Unit, modifier: Modifier = Modifier) {
    val status = state.hubStatus
    SectionCard(title = "Керування хабом", icon = Icons.Outlined.Hub, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Реле", if (status?.relayOn == true) "ON" else "OFF", Modifier.weight(1f),
                color = if (status?.relayOn == true) StatusColors.Normal else StatusColors.Critical)
            MetricTile("Батарея", status?.batteryPercent?.toString() ?: "—", Modifier.weight(1f), unit = "%")
            MetricTile("Прийнято", status?.packetsReceived?.toString() ?: "—", Modifier.weight(1f))
        }
        SwitchRow("Реле двигуна", checked = status?.relayOn == true, enabled = state.canSend,
            onCheckedChange = { onAction(HubAction.RelayToggled(it)) })
        SwitchRow("Телеметрія щосекунди", checked = state.autoTelemetry,
            onCheckedChange = { onAction(HubAction.AutoTelemetryToggled(it)) })
        SwitchRow("Автозахист", subtitle = "Вимкнути двигун при критичній вібрації", checked = state.autoProtect,
            onCheckedChange = { onAction(HubAction.AutoProtectToggled(it)) })
        SwitchRow("Імітація перешкод", subtitle = "Частина пакетів губиться — перевірка повторів", checked = state.interference,
            onCheckedChange = { onAction(HubAction.InterferenceToggled(it)) })
        Text(
            "Пакетів доставлено: ${state.packetsDelivered} · не доставлено: ${state.packetsFailed}",
            style = MaterialTheme.typography.bodySmall
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.commandText,
                onValueChange = { onAction(HubAction.CommandTextChanged(it)) },
                label = { Text("Команда") },
                placeholder = { Text("STATUS?") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onAction(HubAction.SendCommandClick) }),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { onAction(HubAction.SendCommandClick) },
                enabled = state.canSend && state.commandText.isNotBlank()
            ) { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Надіслати") }
        }
        OutlinedButton(onClick = { onAction(HubAction.PingClick) }, enabled = state.canSend) { Text("PING") }
    }
}

@Preview(showBackground = true)
@Composable
private fun HubControlCardPreview() {
    VibrationAnalyzerTheme { HubControlCard(HubPreviewData.connected, onAction = {}) }
}
