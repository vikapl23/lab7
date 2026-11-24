package com.lab.vibrationanalyzer.presentation.main

/**
 * Вкладки додатка. Dashboard (ЛР7) — перша, «Налаштування» (ЛР7) — остання,
 * між ними — модулі попередніх лабораторних. Іконки — у components/AppTabIcon.kt (UI-шар).
 */
enum class AppTab(val title: String) {
    DASHBOARD("Dashboard"),
    MONITOR("Монітор"),
    RULES("Правила"),
    CONTROL("Керування"),
    HUB("Смарт-хаб"),
    CLOUD("Хмара"),
    ANALYTICS("Аналітика"),
    SETTINGS("Налаштування")
}
