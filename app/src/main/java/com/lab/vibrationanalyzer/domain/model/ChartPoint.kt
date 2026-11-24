package com.lab.vibrationanalyzer.domain.model


/** Одна точка лінійного графіка: X — час, Y — значення сенсора. */
data class ChartPoint(
    val timestampMs: Long,
    val value: Float,
    val triggered: Boolean
)
