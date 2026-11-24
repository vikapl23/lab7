package com.lab.vibrationanalyzer.domain.model

/**
 * ЛР4. Команда з хмари (Cloud-to-Device). Відповідає гілці Firebase
 * devices/<deviceId>/control, яку студент змінює вручну в консолі:
 *
 *   control
 *   ├── led_status   : true / false  — увімкнути «прожектор» (ліхтарик + лампа на екрані)
 *   ├── alarm        : true / false  — увімкнути «сирену» (вібровідгук)
 *   ├── auto_enabled : true / false  — дозволити автоматичне керування за порогом
 *   └── threshold    : 1.5           — (необов'язково) новий поріг RMS, м/с²
 *
 * Відсутні ключі мають значення за замовчуванням, тому порожня гілка — це «команд немає».
 */
data class ControlCommand(
    val ledStatus: Boolean = false,
    val alarm: Boolean = false,
    val autoEnabled: Boolean = true,
    val threshold: Float? = null
)

/** Короткий опис команди для журналу. */
fun ControlCommand.describe(): String =
    "led_status=$ledStatus, alarm=$alarm, auto_enabled=$autoEnabled" +
        (threshold?.let { ", threshold=$it" } ?: "")
