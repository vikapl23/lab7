package com.lab.vibrationanalyzer.domain.model


/** ЛР7. Стан синхронізації журналу подій — показується на Dashboard. */
data class OutboxState(
    val backendName: String = "",
    val endpoint: String = "",
    val online: Boolean = false,
    val pending: Int = 0,              // скільки подій у БД ще не відправлено
    val syncing: Boolean = false,
    val sentTotal: Int = 0,
    val lastSyncAtMs: Long? = null,
    val lastBatchSize: Int = 0,
    val lastError: String? = null,
    val failedAttempts: Int = 0,
    val nextRetryInMs: Long? = null
)
