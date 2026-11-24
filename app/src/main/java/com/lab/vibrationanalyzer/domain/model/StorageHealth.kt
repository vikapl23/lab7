package com.lab.vibrationanalyzer.domain.model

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

/** Режим роботи сховища подій. */
enum class StorageMode(val title: String) {
    OK("Норма"),
    CLEANED("Пам'ять звільнено аварійним прибиранням"),
    MEMORY_FALLBACK("Пам'ять переповнена: події тимчасово в RAM")
}

/** Стан сховища — показується на Dashboard. */
data class StorageHealth(
    val mode: StorageMode = StorageMode.OK,
    val inMemory: Int = 0,               // скільки подій чекає в RAM, бо БД не приймає запис
    val lastCleanupDeleted: Int = 0,
    val lastError: String? = null
)
