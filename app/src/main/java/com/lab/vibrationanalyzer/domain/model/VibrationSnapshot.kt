package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.VibrationState
import kotlin.math.sqrt

/** Результат аналізу одного відліку акселерометра. */
data class VibrationSnapshot(
    val x: Float,                 // сире прискорення по осі X, м/с²
    val y: Float,                 // сире прискорення по осі Y, м/с²
    val z: Float,                 // сире прискорення по осі Z, м/с²
    val magnitude: Float,         // модуль повного вектора |a|, м/с²
    val dynamic: Float,           // модуль динамічного прискорення (без гравітації), м/с²
    val rms: Float,               // RMS динамічного прискорення у ковзному вікні, м/с²
    val peak: Float,              // максимальне динамічне прискорення у вікні, м/с²
    val state: VibrationState,
    val wearPercent: Float,       // умовний накопичений знос, %
    val history: List<Float>      // останні значення dynamic для графіка
)

/** Перетворення результату аналізу на модель репозиторію. */
fun VibrationSnapshot.toReading(
    timestampMs: Long = System.currentTimeMillis(),
    sensorTimeMs: Long = timestampMs,
    // ЛР7: сирі значення до фільтра шуму (за замовчуванням — ті самі, що бачив аналізатор)
    rawX: Float = x,
    rawY: Float = y,
    rawZ: Float = z
) = VibrationReading(
    rms = rms,
    peak = peak,
    state = state,
    wearPercent = wearPercent,
    timestampMs = timestampMs,
    x = rawX,
    y = rawY,
    z = rawZ,
    sensorTimeMs = sensorTimeMs,
    fx = x,
    fy = y,
    fz = z,
    magnitude = magnitude
)
