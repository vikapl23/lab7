package com.lab.vibrationanalyzer.domain.device

import kotlinx.coroutines.flow.StateFlow

/**
 * ЛР3. «Чи є інтернет?» — у вигляді StateFlow, щоб на зміну можна було реагувати.
 * ЛР7: винесено в окремий файл без Android-імпортів — так інтерфейс бачать JVM-тести
 * (CloudRepository, EventSyncManager), а реалізація NetworkMonitor лишається Android-класом.
 */
interface INetworkMonitor {
    val isOnline: StateFlow<Boolean>
}
