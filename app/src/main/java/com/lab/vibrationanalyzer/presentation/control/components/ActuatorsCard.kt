package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.lampColor

/** Віртуальні виконавчі пристрої: лампа-прожектор і сирена. */
@Composable
fun ActuatorsCard(state: ControlState, modifier: Modifier = Modifier) {
    val decision = state.decision
    val torchColor = lampColor(state.torchOn, decision?.torchSource)
    val alarmOn = decision?.alarmActive == true
    val alarmColor = lampColor(alarmOn, decision?.alarmSource)
    SectionCard(title = "Виконавчі пристрої", icon = Icons.Outlined.Lightbulb, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VirtualLamp(torchColor, state.torchOn, Modifier.size(96.dp))
                Text("Прожектор", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (state.torchOn) "УВІМК · ${decision?.torchSource?.title ?: ""}" else "вимкнено",
                    style = MaterialTheme.typography.bodySmall, color = torchColor
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VirtualLamp(alarmColor, alarmOn, Modifier.size(96.dp), label = "🔊")
                Text("Сирена (вібро)", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (alarmOn) "ТРИВОГА · ${decision?.alarmSource?.title ?: ""}" else "вимкнено",
                    style = MaterialTheme.typography.bodySmall, color = alarmColor
                )
            }
        }
        EmptyHint(
            "Спалах: " + (if (state.hasFlash) "є — керуємо через CameraManager" else "немає — віртуальний режим") +
                "\nВібромотор: ${if (state.hasVibrator) "є" else "немає"} · вібросигналів: ${state.vibrationCount}" +
                "\nКолір лампи: червоний — поріг, синій — хмара, жовтий — вручну, фіолетовий — ШІ, бірюзовий — правило"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ActuatorsCardPreview() {
    VibrationAnalyzerTheme { ActuatorsCard(ControlPreviewData.alarm) }
}
