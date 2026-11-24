package com.lab.vibrationanalyzer.presentation.analytics.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsAction
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsState
import com.lab.vibrationanalyzer.presentation.analytics.ChartRange
import com.lab.vibrationanalyzer.presentation.analytics.preview.AnalyticsPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.ChoiceChips
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Графік RMS з БД (Vico LineChart) + перемикач діапазону. */
@Composable
fun ChartCard(state: AnalyticsState, onAction: (AnalyticsAction) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(
        title = "Графік вібрації",
        subtitle = "X — час виміру, Y — RMS (м/с²). Червона лінія — критичний поріг",
        icon = Icons.Outlined.Timeline,
        modifier = modifier
    ) {
        ChoiceChips(
            options = ChartRange.entries,
            selected = state.range,
            label = { it.title },
            onSelect = { onAction(AnalyticsAction.RangeChanged(it)) }
        )
        if (state.points.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                EmptyHint("У БД ще немає записів.\nВідкрийте «Монітор» і порухайте пристрій.")
            }
        } else {
            VibrationLineChart(points = state.points, threshold = state.threshold)
        }
        val triggered = state.points.count { it.triggered }
        EmptyHint("Точок на графіку: ${state.points.size}" + if (triggered > 0) " · з них під час тривоги: $triggered" else "")
    }
}

@Preview(showBackground = true)
@Composable
private fun ChartCardEmptyPreview() {
    // Vico у Preview малює лише з реальними даними, тому показуємо порожній стан
    VibrationAnalyzerTheme { ChartCard(AnalyticsPreviewData.empty, onAction = {}) }
}
