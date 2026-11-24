package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.data.local.dao.StateEventDao
import com.lab.vibrationanalyzer.domain.model.EventType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** ЛР7. Куди пишуть події (інтерфейс для тестів оркестратора). */
fun interface EventLog {
    /** Повертає id запису в БД, -1 якщо подію тимчасово збережено в пам'яті, або null при помилці. */
    suspend fun log(event: StateEvent): Long?
}
