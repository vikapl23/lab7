package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Модель даних, з якою працюють ViewModel: короткий підсумок одного відліку. */
data class VibrationReading(
    val rms: Float,           // м/с²
    val peak: Float,          // м/с²
    val state: VibrationState,
    val wearPercent: Float,   // %
    val timestampMs: Long,
    // ЛР3: сирі координати акселерометра, щоб у хмарі було видно положення пристрою
    val x: Float = 0f,        // м/с²
    val y: Float = 0f,        // м/с²
    val z: Float = 0f,        // м/с²
    // ЛР6: час події сенсора (SensorEvent.timestamp, переведений у мс) — для кадрів моделі
    val sensorTimeMs: Long = timestampMs,
    // ЛР7: значення ПІСЛЯ фільтра шуму — саме їх перевіряють smart-правила («якщо X > 10»).
    // x, y, z вище лишаються СИРИМИ: модель ШІ навчена на сирих даних і має свою передобробку.
    val fx: Float = x,
    val fy: Float = y,
    val fz: Float = z,
    val magnitude: Float = 0f // |a| відфільтрованого вектора, м/с²
)

