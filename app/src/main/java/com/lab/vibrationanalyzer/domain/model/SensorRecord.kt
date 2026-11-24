package com.lab.vibrationanalyzer.domain.model

/** Доменна модель одного виміру для графіка «Аналітика» (ЛР5), без анотацій Room. */
data class SensorRecord(
    val id: Long = 0,
    val timestamp: Long,          // мс
    val sensorValue: Float,       // RMS, м/с²
    val actionTriggered: Boolean  // чи працював актуатор
)
