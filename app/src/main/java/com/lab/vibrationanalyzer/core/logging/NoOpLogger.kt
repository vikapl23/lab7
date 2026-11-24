package com.lab.vibrationanalyzer.core.logging

/** Логер, що нічого не робить: release-збірка і JVM-тести. */
object NoOpLogger : AppLogger {
    override fun d(tag: String, message: String) = Unit
    override fun i(tag: String, message: String) = Unit
    override fun w(tag: String, message: String, throwable: Throwable?) = Unit
    override fun e(tag: String, message: String, throwable: Throwable?) = Unit
}
