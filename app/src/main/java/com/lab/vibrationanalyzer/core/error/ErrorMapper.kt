package com.lab.vibrationanalyzer.core.error

import java.io.IOException

/**
 * Перетворює виняток на [AppError] і на текст для Snackbar.
 *
 * Правило з вимог: технічні помилки (JSON не розпарсився, мережа, БД…) показуємо як
 * «Something went wrong», а бізнес-помилки ([BusinessException]) — дослівно.
 * Класи Android перевіряються за назвою, тому маппер працює і в JVM-тестах.
 */
object ErrorMapper {

    const val GENERIC_MESSAGE = "Something went wrong"

    fun classify(t: Throwable): AppError {
        val name = t.javaClass.name
        return when {
            t is BusinessException -> AppError.Business(t)
            isParsing(t) -> AppError.Parsing(t)
            t is IOException -> AppError.Network(t)
            name.startsWith("android.database.") || name.startsWith("androidx.room.") ||
                name.startsWith("android.database.sqlite.") -> AppError.Database(t)
            t is SecurityException || name.startsWith("android.hardware.") -> AppError.Device(t)
            else -> AppError.Unknown(t)
        }
    }

    /** Що показати користувачу. */
    fun userMessage(error: AppError): String = when (error) {
        is AppError.Business -> error.cause.message?.takeIf { it.isNotBlank() } ?: GENERIC_MESSAGE
        else -> GENERIC_MESSAGE
    }

    fun userMessage(t: Throwable): String = userMessage(classify(t))

    private fun isParsing(t: Throwable): Boolean {
        var c: Throwable? = t
        while (c != null) {
            val n = c.javaClass.name
            if (n.startsWith("com.google.gson.") || n == "org.json.JSONException" ||
                c is NumberFormatException
            ) return true
            c = c.cause.takeIf { it !== c }
        }
        return false
    }
}
