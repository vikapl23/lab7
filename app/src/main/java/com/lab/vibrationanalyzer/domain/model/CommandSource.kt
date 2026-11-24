package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Хто ввімкнув актуатор. */
enum class CommandSource(val title: String) {
    MANUAL("ручне керування"),
    CLOUD("команда з хмари"),
    AUTO("поріг вібрації"),
    AI("ШІ: спроба злому"),   // ЛР6: модель TensorFlow Lite
    RULE("smart-правило")     // ЛР7: правило користувача
}
