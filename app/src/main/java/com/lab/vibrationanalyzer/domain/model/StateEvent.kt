package com.lab.vibrationanalyzer.domain.model

/**
 * Доменна модель однієї події журналу (без анотацій Room).
 *
 * Рядок таблиці `state_events` описує окремий клас data.local.entity.StateEventEntity,
 * а перетворення між ними — у data.local.mapper. Так зміна схеми БД не зачіпає domain і UI.
 */
data class StateEvent(
    val id: Long = 0,
    val timestamp: Long,
    val type: String,
    val status: String,
    val rms: Float,
    val aiClass: String? = null,
    val aiConfidence: Float? = null,
    val actuatorOn: Boolean = false,
    val message: String,
    val synced: Boolean = false,
    val syncAttempts: Int = 0
)
