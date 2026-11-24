package com.lab.vibrationanalyzer.core.logging

/**
 * Абстракція логера. Конкретну реалізацію обирає build type:
 *  - debug   → [LogcatLogger]: усе йде в Logcat, помилки — з повним stacktrace;
 *  - release → [NoOpLogger]: у релізній збірці логів немає взагалі
 *    (див. app/src/debug/.../LoggingModule.kt і app/src/release/.../LoggingModule.kt).
 */
interface AppLogger {
    fun d(tag: String, message: String)
    fun i(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    /** Помилка. [throwable] друкується в Logcat у початковому вигляді, разом зі stacktrace. */
    fun e(tag: String, message: String, throwable: Throwable? = null)
}
