package com.lab.vibrationanalyzer.domain.model


/** ЛР4. Стан каналу команд з хмари. */
enum class ChannelStatus(val title: String) {
    NOT_CONFIGURED("Firebase не налаштовано"),
    STOPPED("Вимкнено"),
    CONNECTING("Підключення…"),
    CONNECTED("Підключено, чекаємо команд"),
    RECONNECTING("Немає зв'язку, повторна спроба…")
}
