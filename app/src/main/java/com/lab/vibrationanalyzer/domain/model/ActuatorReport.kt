package com.lab.vibrationanalyzer.domain.model


/**
 * ЛР4. Зворотний зв'язок (Device-to-Cloud): що реально зробили актуатори.
 * Записується PUT-запитом у devices/<deviceId>/actuators, і в консолі Firebase
 * видно, що команду виконано. Gson перетворює клас на JSON, наприклад:
 *
 * { "torch": true, "torchSource": "CLOUD", "torchHardware": false,
 *   "alarm": false, "alarmSource": "NONE", "rms": 0.12, "threshold": 1.5,
 *   "timestamp": 1762020000000 }
 */
data class ActuatorReport(
    val torch: Boolean,
    val torchSource: String,
    val torchHardware: Boolean,   // true — справжній спалах, false — віртуальний (емулятор)
    val alarm: Boolean,
    val alarmSource: String,
    val rms: Float,
    val threshold: Float,
    val timestamp: Long
)
