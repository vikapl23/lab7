package com.lab.vibrationanalyzer.domain.system

import com.lab.vibrationanalyzer.domain.device.IStorageMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** ЛР7. Стан пам'яті пристрою для Dashboard. */
data class StorageInfo(
    val freeMb: Long = -1,
    val databaseKb: Long = 0,
    val low: Boolean = false,
    val cleanups: Int = 0
)

/**
 * ЛР7. Сторожовий таймер пам'яті: раз на [periodMs] перевіряє вільне місце.
 * Якщо його менше [lowMb] МБ — профілактично чистить старі дані ([cleanup]), не чекаючи,
 * поки SQLite кине SQLiteFullException. Це перша лінія захисту; друга — у StateEventRepository.
 */
class StorageWatchdog(
    private val monitor: IStorageMonitor,
    private val scope: CoroutineScope,
    private val cleanup: suspend () -> Int,
    private val lowMb: Long = 50,
    private val periodMs: Long = 60_000,
    private val logcat: (String) -> Unit = {}
) {
    private val _state = MutableStateFlow(StorageInfo())
    val state: StateFlow<StorageInfo> = _state.asStateFlow()

    fun start() {
        scope.launch {
            while (isActive) {
                check()
                delay(periodMs)
            }
        }
    }

    suspend fun check() {
        val freeMb = monitor.freeBytes() / (1024 * 1024)
        val low = freeMb < lowMb
        var cleanups = _state.value.cleanups
        if (low) {
            val deleted = runCatching { cleanup() }.getOrDefault(0)
            cleanups++
            logcat("мало пам'яті ($freeMb МБ) → профілактичне прибирання, видалено $deleted рядків")
        }
        _state.value = StorageInfo(freeMb, monitor.databaseBytes() / 1024, low, cleanups)
    }
}
