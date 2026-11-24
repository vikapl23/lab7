package com.lab.vibrationanalyzer.domain.model


/** Ручний режим одного актуатора на панелі «Manual Control». */
enum class ManualMode(val title: String) {
    AUTO("Авто"),
    ON("Увімк"),
    OFF("Вимк")
}
