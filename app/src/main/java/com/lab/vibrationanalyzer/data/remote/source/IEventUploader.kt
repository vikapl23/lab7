package com.lab.vibrationanalyzer.data.remote.source

/**
 * ЛР7. Звіт про одну подію — так він виглядає у Firebase:
 * devices/vibro-15/events/evt_000042 = { "localId": 42, "type": "CRITICAL", "status": "CRITICAL", … }
 */
data class EventReport(
    val localId: Long,
    val deviceId: String,
    val timestamp: Long,
    val type: String,
    val status: String,
    val rms: Float,
    val aiClass: String?,
    val aiConfidence: Float?,
    val actuatorOn: Boolean,
    val message: String,
    /** true — подія чекала в черзі (була зроблена офлайн або сервер був недоступний). */
    val delayed: Boolean
) {
    /** Ключ у Firebase. Однаковий при повторній відправці → дублікатів не буде (ідемпотентність). */
    val key: String get() = "evt_%06d".format(localId)
}

/** ЛР7. Поточний стан пристрою — вузол devices/vibro-15/status (перезаписується кожною відправкою). */
data class DeviceStatusReport(
    val status: String,
    val rms: Float,
    val aiClass: String?,
    val actuatorOn: Boolean,
    val activeRules: List<String>,
    val pendingEvents: Int,
    val updatedAt: Long
)

/** ЛР7. Відправник звітів у хмару. Інтерфейс — щоб EventSyncManager тестувався без мережі. */
interface IEventUploader {
    val backendName: String
    val endpoint: String

    /** Відправити пачку подій і поточний стан одним запитом. При помилці кидає виняток. */
    suspend fun uploadBatch(events: List<EventReport>, status: DeviceStatusReport?)
}
