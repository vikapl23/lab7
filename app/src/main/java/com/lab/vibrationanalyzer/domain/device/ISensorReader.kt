package com.lab.vibrationanalyzer.domain.device

import kotlinx.coroutines.flow.Flow

/** Один відлік акселерометра: прискорення по осях (м/с²) і час події (нс). */
data class AccelSample(val x: Float, val y: Float, val z: Float, val timestampNs: Long)

/**
 * ЛР7. Інтерфейс джерела даних сенсора. MonitorViewModel отримує його через конструктор
 * (Manual DI), тому в тестах замість справжнього SensorManager можна підставити фейковий потік.
 */
interface ISensorReader {
    /** true, якщо на пристрої (емуляторі) є акселерометр. */
    val isAvailable: Boolean

    /** Холодний потік відліків: слухач сенсора зареєстрований, поки потік збирають. */
    fun readings(): Flow<AccelSample>
}
