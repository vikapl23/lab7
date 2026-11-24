package com.lab.vibrationanalyzer.presentation.control.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.ControlLogEntry
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.control.preview.ControlPreviewData
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Журнал команд і помилок каналу керування. */
@Composable
fun ControlLogCard(log: List<ControlLogEntry>, modifier: Modifier = Modifier) {
    SectionCard(title = "Журнал керування", icon = Icons.Outlined.History, modifier = modifier) {
        if (log.isEmpty()) EmptyHint("Поки порожньо")
        log.forEachIndexed { i, e ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 2.dp))
            Text(
                "${formatTime(e.timeMs)}  ${e.text}",
                color = if (e.isError) StatusColors.Critical else MaterialTheme.colorScheme.onSurface,
                style = AppTextStyles.code
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ControlLogCardPreview() {
    VibrationAnalyzerTheme { ControlLogCard(ControlPreviewData.idle.remote.log) }
}
