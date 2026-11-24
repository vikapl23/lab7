package com.lab.vibrationanalyzer.core.logging

/**
 * Статичний фасад над [AppLogger] (той самий підхід, що в бібліотеці Timber).
 *
 * Класи, яким незручно отримувати логер через конструктор (обгортки над Android API,
 * джерела даних, ViewModel), пишуть `AppLog.d(TAG, "...")`. Яку реалізацію використати,
 * вирішує Hilt: SmartVibrationApp.onCreate() викликає [install] з логером для поточного
 * build type. Поки нічого не встановлено (JVM-тести), логи нікуди не пишуться.
 */
object AppLog {
    @Volatile
    var logger: AppLogger = NoOpLogger
        private set

    fun install(logger: AppLogger) {
        this.logger = logger
    }

    fun d(tag: String, message: String) = logger.d(tag, message)
    fun i(tag: String, message: String) = logger.i(tag, message)
    fun w(tag: String, message: String, throwable: Throwable? = null) = logger.w(tag, message, throwable)
    fun e(tag: String, message: String, throwable: Throwable? = null) = logger.e(tag, message, throwable)
}
