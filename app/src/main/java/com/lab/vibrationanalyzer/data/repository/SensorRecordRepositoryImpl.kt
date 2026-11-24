package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.domain.model.RecordStats
import com.lab.vibrationanalyzer.data.local.entity.SensorRecordEntity
import com.lab.vibrationanalyzer.data.local.mapper.toDomain
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import com.lab.vibrationanalyzer.domain.repository.SensorRecordRepository
import kotlinx.coroutines.flow.map
import com.lab.vibrationanalyzer.data.local.dao.SensorRecordDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * ЛР5. Репозиторій локальної історії — єдиний, хто звертається до DAO.
 *
 * ViewModel не знає ні про Room, ні про SQL: вона кличе save()/observeLast().
 * Якщо колись замінимо Room на щось інше, зміниться лише цей клас.
 *
 * Потоки виконання:
 *  - Запис/видалення — `withContext(ioDispatcher)`: робота з файлом БД іде на
 *    пулі потоків Dispatchers.IO, головний (UI) потік не блокується.
 *    Room і сам кидає IllegalStateException «Cannot access database on the main thread»,
 *    якщо спробувати звернутися до БД з UI-потоку синхронно.
 *  - Читання — Flow з `flowOn(ioDispatcher)`: запит виконується у фоні,
 *    а результат приходить туди, де його збирають (viewModelScope → Main).
 *
 * [ioDispatcher] передається в конструктор, щоб у тестах підставити тестовий диспетчер.
 */
class SensorRecordRepositoryImpl(
    private val dao: SensorRecordDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SensorRecordRepository {

    /** Зберегти один вимір. Повертає id нового рядка. */
    override suspend fun save(value: Float, actionTriggered: Boolean, timestampMs: Long): Long =
        withContext(ioDispatcher) {
            dao.insert(
                SensorRecordEntity(
                    timestamp = timestampMs,
                    sensorValue = value,
                    actionTriggered = actionTriggered
                )
            )
        }

    /** Останні [limit] записів (для графіка), від старих до нових. Оновлюється після кожного запису. */
    override fun observeLast(limit: Int): Flow<List<SensorRecord>> =
        dao.observeLast(limit).map { list -> list.map { it.toDomain() } }.flowOn(ioDispatcher)

    /** Записи, новіші за [sinceMs] (графік «за останню годину»). */
    override fun observeSince(sinceMs: Long): Flow<List<SensorRecord>> =
        dao.observeSince(sinceMs).map { list -> list.map { it.toDomain() } }.flowOn(ioDispatcher)

    /** Останні [limit] спрацювань актуатора — журнал системи безпеки. */
    override fun observeTriggered(limit: Int): Flow<List<SensorRecord>> =
        dao.observeTriggered(limit).map { list -> list.map { it.toDomain() } }.flowOn(ioDispatcher)

    override fun observeStats(sinceMs: Long): Flow<RecordStats> =
        dao.observeStats(sinceMs).flowOn(ioDispatcher)

    override fun observeCount(): Flow<Int> = dao.observeCount().flowOn(ioDispatcher)

    /** Видалити записи, старші за [retentionMs]. Повертає кількість видалених рядків. */
    override suspend fun deleteOlderThan(retentionMs: Long, nowMs: Long): Int =
        withContext(ioDispatcher) { dao.deleteOlderThan(nowMs - retentionMs) }

    /** ЛР7: видалити [n] найстаріших записів (аварійне звільнення пам'яті). */
    override suspend fun deleteOldest(n: Int): Int = withContext(ioDispatcher) { dao.deleteOldest(n) }

    override suspend fun clear(): Int = withContext(ioDispatcher) { dao.deleteAll() }
}
