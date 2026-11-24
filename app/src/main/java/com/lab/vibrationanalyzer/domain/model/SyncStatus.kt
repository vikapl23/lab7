package com.lab.vibrationanalyzer.domain.model


/** ЛР3. Стан хмарної синхронізації. Від нього залежить колір індикатора. */
enum class SyncStatus(val title: String) {
    IDLE("Очікування першої відправки"),
    SENDING("Відправка…"),
    SYNCED("Синхронізовано"),
    PENDING("Pending: немає інтернету"),
    ERROR("Помилка запиту")
}
