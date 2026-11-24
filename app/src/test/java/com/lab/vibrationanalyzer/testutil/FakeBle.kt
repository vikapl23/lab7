package com.lab.vibrationanalyzer.testutil

import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.BleLogEntry
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.IBleScanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** Сканер, що «знаходить» [devices] з паузою [stepMs] між ними. */
class FakeBleScanner(private val devices: List<BleDevice>, private val stepMs: Long = 100) : IBleScanner {
    var scans = 0
    override fun scan(): Flow<BleDevice> = flow {
        scans++
        devices.forEach { delay(stepMs); emit(it) }
    }
}

/** З'єднання без радіо: результат connect/send задається тестом. */
class FakeBleConnector : IBleConnector {
    override val connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    override val notifications = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val logs = MutableSharedFlow<BleLogEntry>(extraBufferCapacity = 16)
    override var interference: Boolean = false

    var connectResult: Result<Unit> = Result.success(Unit)
    var sendResult: Result<Unit> = Result.success(Unit)
    val sent = mutableListOf<String>()
    var disconnects = 0
    var connectThrows: Throwable? = null

    override suspend fun connect(device: BleDevice): Result<Unit> {
        connectThrows?.let { throw it }
        if (connectResult.isSuccess) connectionState.value = BleConnectionState.CONNECTED
        return connectResult
    }

    override fun disconnect() {
        disconnects++
        connectionState.value = BleConnectionState.DISCONNECTED
    }

    override suspend fun sendData(data: String): Result<Unit> {
        sent += data
        return sendResult
    }
}
