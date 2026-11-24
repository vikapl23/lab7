package com.lab.vibrationanalyzer.domain.model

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
