package com.lab.vibrationanalyzer.core.logging

import android.util.Log

/**
 * Логер для debug-збірки: android.util.Log.
 * `Log.e(tag, message, throwable)` друкує виняток повністю — клас, повідомлення і stacktrace
 * (разом із «Caused by»), тож у Logcat видно оригінальну технічну причину помилки,
 * навіть якщо користувач побачив лише «Something went wrong».
 */
class LogcatLogger : AppLogger {
    override fun d(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun i(tag: String, message: String) {
        Log.i(tag, message)
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
    }
}
