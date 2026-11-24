package com.lab.vibrationanalyzer.domain.device

/**
 * Створює класифікатор ШІ (TFLite) на вимогу. Фабрика, а не сам класифікатор, бо завантаження
 * моделі може впасти (немає файлу, пошкоджена модель) — ViewModel перехоплює помилку
 * і показує «ШІ недоступний», а не падає разом із графом залежностей Hilt.
 */
fun interface VibrationClassifierFactory {
    fun create(): IVibrationClassifier
}
