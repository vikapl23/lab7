package com.lab.vibrationanalyzer.domain.model


/** ЛР7. Стан пам'яті пристрою для Dashboard. */
data class StorageInfo(
    val freeMb: Long = -1,
    val databaseKb: Long = 0,
    val low: Boolean = false,
    val cleanups: Int = 0
)
