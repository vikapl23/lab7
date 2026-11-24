package com.lab.vibrationanalyzer.domain.model


/** Тип запису в журналі подій (таблиця state_events). */
enum class EventType(val title: String) {
    HEARTBEAT("Пульс системи"),
    STATUS("Зміна стану"),
    CRITICAL("КРИТИЧНИЙ СТАН"),
    RECOVERED("Повернення з критичного"),
    AI("Зміна класу ШІ"),
    RULE("Спрацювало правило"),
    ACTUATOR("Актуатор"),
    BLE("Команда на смарт-хаб"),
    SYSTEM("Система");

    companion object {
        fun parse(name: String): EventType = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
