package com.lab.vibrationanalyzer.presentation.monitor.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.monitor.preview.MonitorPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Дані акселерометра по осях + |a|, RMS і пік. */
@Composable
fun AxesCard(s: VibrationSnapshot, modifier: Modifier = Modifier) {
    SectionCard(title = "Акселерометр, м/с²", icon = Icons.Outlined.Straighten, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            AxisValue("X", s.x)
            AxisValue("Y", s.y)
            AxisValue("Z", s.z)
        }
        CodeBlock("|a| = %.2f   RMS = %.2f   пік = %.2f".format(s.magnitude, s.rms, s.peak))
    }
}

@Preview(showBackground = true)
@Composable
private fun AxesCardPreview() {
    VibrationAnalyzerTheme { AxesCard(MonitorPreviewData.snapshot) }
}
