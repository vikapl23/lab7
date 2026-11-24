package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.data.local.entity.StateEvent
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

/** ЛР7. Черга подій на відправку (Outbox). Інтерфейс — щоб EventSyncManager тестувався з фейком. */
interface IEventOutbox {
    fun observeUnsyncedCount(): Flow<Int>
    suspend fun unsynced(limit: Int): List<StateEvent>
    suspend fun markSynced(ids: List<Long>)
    suspend fun markFailed(ids: List<Long>)
}

/** ЛР7. Куди пишуть події (інтерфейс для тестів оркестратора). */
fun interface IEventLog {
    /** Повертає id запису в БД, -1 якщо подію тимчасово збережено в пам'яті, або null при помилці. */
    suspend fun log(event: StateEvent): Long?
}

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

/**
 * ЛР7. Репозиторій журналу подій — єдиний, хто працює зі StateEventDao.
 *
 * Відповідь на питання захисту «Що станеться, якщо в пам'яті смартфона закінчиться місце для БД?»:
 *
 *  1. Профілактика — ротація: у таблиці не більше [maxRows] рядків; найстаріші ВЖЕ ВІДПРАВЛЕНІ
 *     в хмару події видаляються (несинхронізовані — ніколи, бо це втрата даних).
 *  2. Якщо insert кинув SQLiteFullException (диск повний), запускається аварійне прибирання:
 *     видаляємо відправлені події, потім найменш цінні — «пульс», потім викликаємо [extraCleanup]
 *     (у додатку — найстаріші записи графіка sensor_records з ЛР5) і повторюємо запис.
 *  3. Якщо й після цього запис не вдався — деградація замість падіння: подія кладеться
 *     в обмежений буфер у RAM ([memoryLimit] подій), Dashboard показує попередження,
 *     а при першому вдалому записі буфер «зливається» в БД у правильному порядку.
 *  4. Додаток НЕ падає: будь-яка помилка БД перехоплюється і показується як стан [storage].
 *
 * [isDiskFull] передається ззовні: у додатку це `it is SQLiteFullException`, а JVM-тест
 * підставляє власний виняток — Android-класи в тестах не потрібні.
 */
class StateEventRepository(
    private val dao: StateEventDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val maxRows: Int = 10_000,
    private val memoryLimit: Int = 200,
    private val trimEvery: Int = 100,
    private val isDiskFull: (Throwable) -> Boolean = { false },
    private val extraCleanup: suspend () -> Int = { 0 },
    private val logcat: (String) -> Unit = {}
) : IEventOutbox, IEventLog {

    private val _storage = MutableStateFlow(StorageHealth())
    val storage: StateFlow<StorageHealth> = _storage.asStateFlow()

    /** Аварійний буфер у RAM (найстаріші попереду). */
    private val memory = ArrayDeque<StateEvent>()
    private val mutex = Mutex()
    private var insertsSinceTrim = 0

    override suspend fun log(event: StateEvent): Long? = withContext(ioDispatcher) {
        mutex.withLock {
            try {
                flushMemoryLocked()
                val id = dao.insert(event)
                afterSuccessfulInsert()
                id
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onInsertFailed(event, e)
            }
        }
    }

    private suspend fun onInsertFailed(event: StateEvent, e: Exception): Long? {
        val message = e.message ?: e.javaClass.simpleName
        if (!isDiskFull(e)) {
            // Інша помилка БД (пошкоджений файл, блокування) — не губимо подію, тримаємо в RAM
            logcat("помилка запису події: $message → RAM")
            keepInMemory(event, message)
            return -1L
        }
        logcat("ДИСК ПОВНИЙ ($message) → аварійне прибирання")
        val deleted = emergencyCleanupLocked()
        return try {
            flushMemoryLocked()
            val id = dao.insert(event)
            _storage.update {
                it.copy(mode = StorageMode.CLEANED, lastCleanupDeleted = deleted, inMemory = memory.size, lastError = message)
            }
            logcat("після прибирання (видалено $deleted) подію записано, id=$id")
            id
        } catch (e2: CancellationException) {
            throw e2
        } catch (e2: Exception) {
            keepInMemory(event, e2.message ?: message)
            -1L
        }
    }

    private fun keepInMemory(event: StateEvent, error: String) {
        if (memory.size >= memoryLimit) memory.removeFirst()   // найстарішу подію з RAM відкидаємо
        memory.addLast(event)
        _storage.update { it.copy(mode = StorageMode.MEMORY_FALLBACK, inMemory = memory.size, lastError = error) }
    }

    /** Переносимо події з RAM у БД (по одній, щоб у разі нової помилки не загубити решту). */
    private suspend fun flushMemoryLocked() {
        while (memory.isNotEmpty()) {
            dao.insert(memory.first())
            memory.removeFirst()
        }
        if (_storage.value.inMemory != 0) _storage.update { it.copy(inMemory = 0) }
    }

    private suspend fun afterSuccessfulInsert() {
        if (_storage.value.mode == StorageMode.MEMORY_FALLBACK) {
            _storage.update { it.copy(mode = StorageMode.OK, inMemory = 0) }
            logcat("сховище відновилось, буфер RAM перенесено в БД")
        }
        if (++insertsSinceTrim >= trimEvery) {
            insertsSinceTrim = 0
            trimLocked()
        }
    }

    /** Ротація: не більше maxRows рядків, видаляємо лише вже відправлені події. */
    private suspend fun trimLocked() {
        val excess = dao.count() - maxRows
        if (excess > 0) {
            val deleted = dao.deleteOldestSynced(excess)
            logcat("ротація журналу: видалено $deleted старих синхронізованих подій")
        }
    }

    /** Аварійне прибирання. Кожен крок у runCatching: при повному диску може не вдатися і DELETE. */
    private suspend fun emergencyCleanupLocked(): Int {
        var deleted = 0
        deleted += runCatching { dao.deleteOldestSynced(EMERGENCY_BATCH) }.getOrDefault(0)
        deleted += runCatching { dao.deleteOldestOfType(EventType.HEARTBEAT.name, EMERGENCY_BATCH) }.getOrDefault(0)
        deleted += runCatching { extraCleanup() }.getOrDefault(0)
        _storage.update { it.copy(lastCleanupDeleted = deleted) }
        return deleted
    }

    /** Ручне/профілактичне прибирання (викликає сторожовий таймер, коли вільного місця мало). */
    suspend fun cleanup(): Int = withContext(ioDispatcher) { mutex.withLock { emergencyCleanupLocked() } }

    fun observeLast(limit: Int): Flow<List<StateEvent>> = dao.observeLast(limit).flowOn(ioDispatcher)

    fun observeCount(): Flow<Int> = dao.observeCount().flowOn(ioDispatcher)

    // ---------- IEventOutbox ----------

    override fun observeUnsyncedCount(): Flow<Int> = dao.observeUnsyncedCount().flowOn(ioDispatcher)

    override suspend fun unsynced(limit: Int): List<StateEvent> =
        withContext(ioDispatcher) { dao.getUnsynced(limit) }

    override suspend fun markSynced(ids: List<Long>) {
        if (ids.isEmpty()) return
        withContext(ioDispatcher) { dao.markSynced(ids) }
    }

    override suspend fun markFailed(ids: List<Long>) {
        if (ids.isEmpty()) return
        withContext(ioDispatcher) { runCatching { dao.incrementAttempts(ids) } }
    }

    suspend fun clear(): Int = withContext(ioDispatcher) { dao.deleteAll() }

    private companion object {
        const val EMERGENCY_BATCH = 500
    }
}
