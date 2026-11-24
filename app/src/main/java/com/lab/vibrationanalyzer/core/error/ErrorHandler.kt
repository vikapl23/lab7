package com.lab.vibrationanalyzer.core.error

import com.lab.vibrationanalyzer.core.logging.AppLogger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Єдине місце обробки помилок у ViewModel:
 *  1. пише виняток у Logcat повністю (із stacktrace) через [AppLogger];
 *  2. повертає текст для Snackbar: бізнес-помилка — дослівно, технічна — «Something went wrong».
 */
@Singleton
class ErrorHandler @Inject constructor(private val logger: AppLogger) {

    fun handle(tag: String, throwable: Throwable, whatFailed: String = "operation failed"): String {
        val error = ErrorMapper.classify(throwable)
        if (error.isTechnical) {
            logger.e(tag, "$whatFailed [${error.javaClass.simpleName}]", throwable)
        } else {
            logger.w(tag, "$whatFailed: ${throwable.message}", throwable)
        }
        return ErrorMapper.userMessage(error)
    }
}
