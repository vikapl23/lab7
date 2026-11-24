package com.lab.vibrationanalyzer.presentation.dashboard.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardState
import com.lab.vibrationanalyzer.presentation.dashboard.preview.DashboardPreviewData
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Останні 5 записів таблиці state_events (оновлюються самі: Flow з Room). */
@Composable
fun LastEventsCard(state: DashboardState, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Останні записи БД",
        subtitle = "Усього подій: ${state.totalEvents} · ☁ ✓ — уже у Firebase, ⏳ — у черзі",
        icon = Icons.Outlined.Storage,
        accent = StatusColors.Ai,
        modifier = modifier
    ) {
        if (state.lastEvents.isEmpty()) EmptyHint("Поки що подій немає")
        state.lastEvents.forEach { EventRow(it) }
    }
}

@Preview(showBackground = true)
@Composable
private fun LastEventsCardPreview() {
    VibrationAnalyzerTheme { LastEventsCard(DashboardPreviewData.normal) }
}
