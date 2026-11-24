package com.lab.vibrationanalyzer.domain.device.ble

import com.lab.vibrationanalyzer.core.error.BusinessException

/**
 * Очікувана помилка BLE-обміну («Немає з'єднання», «Хаб відхилив команду»…).
 * Це бізнес-помилка: текст зрозумілий оператору і показується в Snackbar як є.
 */
class BleException(message: String) : BusinessException(message)
