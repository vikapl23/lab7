package com.lab.vibrationanalyzer.core.error

/**
 * Помилка бізнес-логіки: її повідомлення написане для людини і показується в Snackbar як є
 * (наприклад «Критичний поріг має бути більшим за поріг уваги»).
 *
 * Усі ІНШІ винятки (мережа, JSON, база даних, Android API) вважаються технічними:
 * користувач бачить лише «Something went wrong», а подробиці йдуть у Logcat.
 */
open class BusinessException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Некоректні дані, введені користувачем. */
class ValidationException(message: String) : BusinessException(message)
