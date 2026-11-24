package com.lab.vibrationanalyzer.domain.device

/** ЛР7. «Скільки вільного місця у внутрішній пам'яті?» — інтерфейс, щоб підмінити в тестах. */
interface IStorageMonitor {
    /** Вільні байти в розділі, де лежить файл БД. */
    fun freeBytes(): Long

    /** Розмір файлу БД (разом з WAL), байти. */
    fun databaseBytes(): Long
}
