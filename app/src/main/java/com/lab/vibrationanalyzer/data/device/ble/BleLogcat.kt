package com.lab.vibrationanalyzer.data.device.ble

import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.BleLogKind

import android.util.Log

/** Вивід журналу обміну в Logcat. Фільтр у Android Studio: tag:BLE_MOCK */
object BleLogcat {
    const val TAG = "BLE_MOCK"

    fun write(entry: BleLogEntry) {
        val line = "[${entry.kind}] ${entry.message}"
        when (entry.kind) {
            BleLogKind.ERR -> Log.w(TAG, line)
            else -> Log.d(TAG, line)
        }
    }
}
