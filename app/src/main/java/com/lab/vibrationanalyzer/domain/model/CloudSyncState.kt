package com.lab.vibrationanalyzer.domain.model

/** Усе, що репозиторій знає про синхронізацію. */
data class CloudSyncState(
    val backendName: String = "",
    val endpoint: String = "",
    val status: SyncStatus = SyncStatus.IDLE,
    val lastRequestOk: Boolean? = null,  // результат ОСТАННЬОГО справжнього запиту
    val sentCount: Int = 0,
    val failedCount: Int = 0,
    val pendingCount: Int = 0,
    val lastSentAtMs: Long? = null,
    val lastError: String? = null,
    val log: List<CloudRecord> = emptyList()   // найновіші зверху
) {
    /**
     * Колір індикатора «Хмарна синхронізація»:
     * true — зелений (останній запит успішний), false — червоний (помилка або Pending),
     * null — сірий (ще жодного запиту). Під час відправки колір не змінюється,
     * щоб індикатор не блимав кожні 5 секунд.
     */
    val indicatorOk: Boolean?
        get() = when (status) {
            SyncStatus.PENDING, SyncStatus.ERROR -> false
            SyncStatus.SYNCED -> true
            SyncStatus.IDLE, SyncStatus.SENDING -> lastRequestOk
        }
}

