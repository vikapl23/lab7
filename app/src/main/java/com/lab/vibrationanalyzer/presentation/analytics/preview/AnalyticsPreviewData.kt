package com.lab.vibrationanalyzer.presentation.analytics.preview

import com.lab.vibrationanalyzer.domain.model.ChartPoint
import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsState

/** Тестові стани для @Preview екрана «Аналітика». */
internal object AnalyticsPreviewData {
    private const val NOW = 1_732_450_000_000L

    val points = (0 until 40).map { i ->
        val v = 0.3f + (i % 10) * 0.12f
        ChartPoint(NOW - (40 - i) * 1_000L, v, triggered = v >= 1.5f)
    }

    val state = AnalyticsState(
        liveValue = 0.42f,
        savedThisSession = 312,
        lastSavedAtMs = NOW,
        points = points,
        totalRecords = 5_431,
        hourStats = RecordStats(count = 1_204, average = 0.51f, maximum = 2.4f, triggeredCount = 37),
        triggeredHistory = points.filter { it.triggered },
        aiClass = "Робоча вібрація 88%",
        aiBoosted = true,
        writeIntervalMs = 100
    )

    val empty = AnalyticsState(recordingEnabled = false)
}
