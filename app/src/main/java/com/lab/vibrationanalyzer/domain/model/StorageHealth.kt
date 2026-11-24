package com.lab.vibrationanalyzer.domain.model


/** Режим роботи сховища подій. */
enum class StorageMode(val title: String) {
    OK("Норма"),
    CLEANED("Пам'ять звільнено аварійним прибиранням"),
    MEMORY_FALLBACK("Пам'ять переповнена: події тимчасово в RAM")
}

/** Стан сховища — показується на Dashboard. */
data class StorageHealth(
    val mode: StorageMode = StorageMode.OK,
    val inMemory: Int = 0,               // скільки подій чекає в RAM, бо БД не приймає запис
    val lastCleanupDeleted: Int = 0,
    val lastError: String? = null
)
