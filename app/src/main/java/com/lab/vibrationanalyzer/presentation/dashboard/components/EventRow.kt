package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.presentation.common.components.Pill
import com.lab.vibrationanalyzer.presentation.common.components.StatusDot
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import com.lab.vibrationanalyzer.presentation.theme.colorOrNull

/** Один запис таблиці state_events: час, тип, текст і чи він уже у хмарі. */
@Composable
fun EventRow(event: StateEvent, modifier: Modifier = Modifier) {
    val type = EventType.parse(event.type)
    val color = type.colorOrNull() ?: MaterialTheme.colorScheme.onSurface
    Row(modifier, verticalAlignment = Alignment.Top) {
        StatusDot(type.colorOrNull() ?: StatusColors.Muted, Modifier.padding(top = 6.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("${formatTime(event.timestamp)}  ${type.title}", color = color, style = MaterialTheme.typography.labelLarge)
            Text(
                event.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        if (event.synced) Pill("☁ ✓", StatusColors.Normal) else Pill("⏳", StatusColors.Warning)
    }
}

@Preview(showBackground = true)
@Composable
private fun EventRowPreview() {
    VibrationAnalyzerTheme {
        Column { DashboardPreviewData.events.forEach { EventRow(it) } }
    }
}
