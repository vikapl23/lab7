package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.color

/** Накопичений умовний знос + кнопка «скинути після ремонту». */
@Composable
fun WearCard(s: VibrationSnapshot, onReset: () -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Накопичений знос: %.1f %%".format(s.wearPercent),
        subtitle = "Умовна оцінка за історією вібрації",
        icon = Icons.Outlined.Build,
        accent = StatusColors.Warning,
        modifier = modifier
    ) {
        LinearProgressIndicator(
            progress = { s.wearPercent / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = s.state.color(),
            strokeCap = StrokeCap.Round
        )
        OutlinedButton(onClick = onReset) { Text("Скинути (після ремонту)") }
    }
}

@Preview(showBackground = true)
@Composable
private fun WearCardPreview() {
    VibrationAnalyzerTheme { WearCard(MonitorPreviewData.snapshot, onReset = {}) }
}
