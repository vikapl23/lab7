package com.lab.vibrationanalyzer.core.error

/** Класифікація помилки: від неї залежить, що побачить користувач. */
sealed interface AppError {
    val cause: Throwable

    /** Бізнес-помилка — повідомлення показується дослівно. */
    data class Business(override val cause: BusinessException) : AppError

    /** Мережа: немає з'єднання, таймаут, HTTP 4xx/5xx. */
    data class Network(override val cause: Throwable) : AppError

    /** Не вдалося розібрати JSON / дані неочікуваного формату. */
    data class Parsing(override val cause: Throwable) : AppError

    /** Помилка локальної бази даних (SQLite / Room). */
    data class Database(override val cause: Throwable) : AppError

    /** Апаратна частина або дозволи Android (камера, вібромотор, сенсор). */
    data class Device(override val cause: Throwable) : AppError

    /** Будь-що інше. */
    data class Unknown(override val cause: Throwable) : AppError

    val isTechnical: Boolean get() = this !is Business
}
