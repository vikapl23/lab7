package com.lab.vibrationanalyzer.domain.model


/** ЛР7. Поточний стан пристрою — вузол devices/vibro-15/status (перезаписується кожною відправкою). */
data class DeviceStatusReport(
    val status: String,
    val rms: Float,
    val aiClass: String?,
    val actuatorOn: Boolean,
    val activeRules: List<String>,
    val pendingEvents: Int,
    val updatedAt: Long
)
