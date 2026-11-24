package com.lab.vibrationanalyzer.domain.model

/**
 * ЛР7. Загальний стан смарт-системи — те, що показує великий віджет на Dashboard
 * і що йде у хмару як «звіт про стан».
 *
 * Бізнес-правило (варіант 15, аналізатор вібрації / антизлам):
 *  - CRITICAL: RMS ≥ 1.5 м/с² (поріг ЛР1/ЛР4) АБО модель ШІ стабільно бачить «Спробу злому»;
 *  - WARNING:  RMS ≥ 0.3 м/с² (підвищена вібрація) АБО ШІ бачить «Робочу вібрацію»;
 *  - NORMAL:   усе інше.
 */
enum class SystemStatus(val title: String, val emoji: String, val description: String) {
    NORMAL("Норма", "🟢", "Вібрація в межах норми, тривог немає"),
    WARNING("Увага", "🟠", "Підвищена вібрація або працює обладнання — запис у БД прискорено"),
    CRITICAL("Критичний", "🔴", "Сирена, прожектор і команда на смарт-хаб активовані")
}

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
