package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Ручний режим одного актуатора на панелі «Manual Control». */
enum class ManualMode(val title: String) {
    AUTO("Авто"),
    ON("Увімк"),
    OFF("Вимк")
}
