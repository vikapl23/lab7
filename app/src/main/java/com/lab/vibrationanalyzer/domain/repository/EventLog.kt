package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.StateEvent

/** ЛР7. Куди пишуть події (інтерфейс для тестів оркестратора). */
fun interface EventLog {
    /** Повертає id запису в БД, -1 якщо подію тимчасово збережено в пам'яті, або null при помилці. */
    suspend fun log(event: StateEvent): Long?
}
