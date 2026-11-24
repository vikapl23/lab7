package com.lab.vibrationanalyzer.testutil

import com.lab.vibrationanalyzer.core.logging.AppLogger

/** Логер для тестів: запам'ятовує, що і з яким винятком записано. */
class RecordingLogger : AppLogger {
    data class Entry(val level: Char, val tag: String, val message: String, val throwable: Throwable?)

    val entries = mutableListOf<Entry>()
    val errors: List<Entry> get() = entries.filter { it.level == 'E' }

    override fun d(tag: String, message: String) { entries += Entry('D', tag, message, null) }
    override fun i(tag: String, message: String) { entries += Entry('I', tag, message, null) }
    override fun w(tag: String, message: String, throwable: Throwable?) { entries += Entry('W', tag, message, throwable) }
    override fun e(tag: String, message: String, throwable: Throwable?) { entries += Entry('E', tag, message, throwable) }
}
